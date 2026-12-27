# PowerShell 7.4+, JDK 21, Kotlin 2.4.21 in the Gradle cache.
param(
    [string]$Sdk = $env:ANDROID_HOME,
    [string]$DesktopJar = "$PSScriptRoot/morphe-desktop-2.8.0-all.jar"
)
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $true
$cli = (Resolve-Path -LiteralPath $DesktopJar).Path
$sdk = (Resolve-Path -LiteralPath $Sdk).Path
$work = "$PSScriptRoot/build"
$android = "$sdk/platforms/android-37.0/android.jar"
$tools = "$sdk/build-tools/36.0.0"
$cache = "$env:USERPROFILE/.gradle/caches/modules-2/files-2.1"
$compiler = @('kotlin-compiler-embeddable','kotlin-stdlib','kotlin-script-runtime') | ForEach-Object {
 (Get-ChildItem "$cache/org.jetbrains.kotlin/$_/2.4.21/*/$_-2.4.21.jar").FullName
}
$annotations = (Get-ChildItem "$cache/org.jetbrains/annotations/26.0.2/*/annotations-26.0.2.jar").FullName
$cp = ($compiler + @($annotations,$cli)) -join ';'
$b = "$work/$([guid]::NewGuid())"
Push-Location $PSScriptRoot
try {
foreach ($folder in 'patch','ext','res','stubs') { New-Item -Type Directory -Force "$b/$folder" | Out-Null }
java -cp $cp org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect '-Xmetadata-version=2.2.0' -jvm-target 17 -classpath $cli -d "$b/patch" FoldPatch.kt
javac --release 17 -cp $android -d "$b/stubs" Utils.java FullscreenVideoScalePatch.java
javac --release 17 -cp "$android;$b/stubs" -d "$b/ext" Alignment.java CutoutAlignment.java FullscreenCutouts.java
jar cf "$b/extension.jar" -C "$b/ext" .
jar cf "$b/patch.jar" -C "$b/patch" .
function Convert-ToDex($source,$out,$lib) {
 java -cp "$tools/lib/d8.jar" com.android.tools.r8.D8 --min-api 26 --lib $android --classpath $lib --output "$b/$out.zip" "$b/$source.jar"
}
Convert-ToDex extension runtime "$b/stubs"
Convert-ToDex patch bundle $cli
Push-Location "$b/res"
jar xf "$b/runtime.zip" classes.dex
Move-Item classes.dex fold-alignment.mpe -Force
jar xf "$b/bundle.zip" classes.dex
Pop-Location
jar cfm "$work/Fold-Alignment-1.0.1.mpp" MANIFEST.MF -C "$b/patch" . -C "$b/res" . LICENSE NOTICE
} finally {
    Pop-Location
}
