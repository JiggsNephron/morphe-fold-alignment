# Fold Alignment Add-on

**Experimental release for Morphe Manager testing.** This independent YouTube add-on works alongside the official **Fullscreen video scale** patch. It moves centered fullscreen video vertically to clear the camera while preserving the original scale and aspect ratio.

## Add the remote source

[Add to Morphe Manager](https://morphe.software/add-source?github=JiggsNephron/morphe-fold-alignment)

1. Keep **Morphe Patches** enabled. If you imported the local Fold Alignment Add-on, disable the local copy first.
2. In **Sources → + → Remote**, paste `https://github.com/JiggsNephron/morphe-fold-alignment` and tap **Add**. Check for **Fold Alignment Add-on** version **1.0.1** with one YouTube patch.
3. Enable **Expert mode** in Manager settings. Patch a supported original YouTube APK. In the official tab, keep your usual patches including **Fullscreen video scale**. In the add-on tab, select **Fold camera alignment**.
4. Review the selections and patch. To update an existing installation, keep the same package and signing key. If Android reports a signature conflict, stop and check the signing key before proceeding.

## Try it

In YouTube, open **Morphe → Video → Picture**. Choose **Default** scale and **Center** alignment. Turn on **Fullscreen camera avoidance** and leave **Optional 16:9 offset** at **0**. Top and Bottom still work manually.

Play a native 16:9 video in fullscreen landscape. Compare the same scene with the switch on and off. Rotate 180° during playback. Try a native 2.40:1 video and the cover display too. Black bars encoded into the video count as part of the picture.

Android-reported cutout bounds take priority. When Android supplies no bounds, the Galaxy Z Fold8 Ultra (SM-F976) uses measured camera coordinates at 2504 × 2256 on the unfolded default display. Other screens stay centered at zero. If needed, enter the shift in pixels for a 16:9 video. A negative value reverses direction. Nonzero calibration overrides the measured fallback and adjusts for other aspect ratios.

## Compatibility and updates

Morphe Desktop 2.8.0 validated the official 2.8.0 patches and this add-on together on YouTube 21.35.448 in both source orders. Version 1.0.0 was tested through Morphe Manager on a Galaxy Z Fold8 Ultra. Version 1.0.1 still needs device testing. The release bundle is unsigned. See the [release notes](https://github.com/JiggsNephron/morphe-fold-alignment/releases/tag/v1.0.1) for its SHA-256 digest.

Manager can check both remote sources for updates. Check both selections when repatching. This add-on depends on internal methods in the official patches. If an update breaks compatibility, disable the add-on and repatch with the official source. The two add-on preferences use separate local storage and are excluded from Morphe settings exports.

This project is intended to be temporary. If the official patches include Automatic alignment from [PR #7165](https://github.com/MorpheApp/morphe-patches/pull/7165), remove this add-on before repatching.

## Build from source

Use PowerShell 7.4+, JDK 21 on PATH, Android SDK platform 37.0 and build tools 36.0.0. The script expects the default Gradle cache to contain Kotlin compiler-embeddable, stdlib and script-runtime 2.4.21 and JetBrains annotations 26.0.2. Supply the Morphe Desktop 2.8.0 all-in-one JAR. Run from the repository root.

```powershell
./build.ps1 -Sdk $env:ANDROID_HOME -DesktopJar ./morphe-desktop-2.8.0-all.jar
```

The bundle is written to `build/Fold-Alignment-1.0.1.mpp`. Utils.java and FullscreenVideoScalePatch.java provide compile-only signatures. The runtime extension has its own namespace.

## Credits and license

Version 1.0.1 adapts [LisoUseInAIKyrios’s alignment fixes](https://github.com/MorpheApp/morphe-patches/pull/7165/commits/ceafb7fca3240f7b42a92e352356874c19a07310) and tests to this add-on. Manual calibration is ignored in split screen and picture-in-picture. Android window insets determine the reported camera bounds.

CutoutAlignment and FullscreenCutouts are adapted from [PR #7165](https://github.com/MorpheApp/morphe-patches/pull/7165). Thanks to [Cistoran](https://github.com/Cistoran) for the Galaxy Z Fold8 Ultra measurements in [PR #2332](https://github.com/MorpheApp/morphe-patches/pull/2332). See [LICENSE](LICENSE) and [NOTICE](NOTICE).
