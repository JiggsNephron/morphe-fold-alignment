package dev.jiggs.fold

import app.morphe.patcher.patch.*
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.*
import com.android.tools.smali.dexlib2.iface.reference.*

private const val helper = "Ldev/jiggs/fold/Alignment;"
private const val scale = "Lapp/morphe/extension/youtube/patches/FullscreenVideoScalePatch;"
private const val shared = "Lapp/morphe/extension/shared/"
private fun Instruction.member() = when (val ref = (this as? ReferenceInstruction)?.reference) {
    is MethodReference -> ref.name
    is FieldReference -> ref.name
    else -> null
}

val foldAlignment = patch(
    name = "Fold camera alignment",
    description = "Adds automatic cutout avoidance to Center. Requires the official Fullscreen video scale patch."
) {
    compatibleWith(Compatibility(name = "YouTube", packageName = "com.google.android.youtube",
        apkFileType = ApkFileType.APK_REQUIRED))
    extendWith("fold-alignment.mpe")
    finalize {
        // Wait for the official source to merge its extension. Never ship a second copy.
        val methods = mutableClassDefBy(scale).methods
        val alignment = classDefBy(scale.dropLast(1) + "\$VideoVerticalAlignment;")
        check(alignment.fields.none { it.name == "AUTOMATIC" }) { "Native automatic alignment detected. Remove the add-on." }
        check(classDefBy(shared + "Utils;").methods.any {
            it.name == "getContext" && it.parameterTypes.isEmpty() && it.returnType == "Landroid/content/Context;"
        })
        val gate = methods.single { it.name == "ownsFullscreenTransform" }
        check(methods.any { it.name == "applyScale" && it.parameterTypes.isEmpty() && it.returnType == "V" })
        check(classDefBy(shared + "Utils;").methods.any {
            it.name == "getActivity" && it.parameterTypes.isEmpty() && it.returnType == "Landroid/app/Activity;"
        })
        methods.single { it.name == "detachPreDraw" }.addInstructions(0, "invoke-static {}, $helper->stop()V")
        val map = methods.single { it.name == "mapContentToDisplay" }
        val settings = mutableClassDefBy(shared + "settings/preference/AbstractPreferenceFragment;")
            .methods.single { it.name == "initialize" && it.parameterTypes.isEmpty() }
        val g = gate.implementation!!.instructions.toList()
        val center = g.indices.single { g[it].member() == "CENTER" }
        val reg = (g[center] as OneRegisterInstruction).registerA
        check(g[center + 1].opcode == Opcode.IF_EQ && reg <= 15)
        val m = map.implementation!!.instructions.toList()
        val i = m.indices.single { m[it].member() == "getAlignmentSpace" }
        val mode = m.indices.single { m[it].member() == "ordinal" }
        check(mode + 2 < i && m[mode + 1].opcode == Opcode.MOVE_RESULT)
        val modeReg = (m[mode + 1] as OneRegisterInstruction).registerA
        val args = m[i] as RegisterRangeInstruction
        val method = (args as ReferenceInstruction).reference as MethodReference
        check(method.parameterTypes.joinToString("") == "Landroid/view/View;Landroid/graphics/Rect;FIFF")
        val v = args.startRegister
        check(args.registerCount == 6 && v + 5 <= 15 && m[i + 2].opcode == Opcode.MUL_FLOAT)
        val product = m[i + 2] as ThreeRegisterInstruction
        val dy = product.registerA
        check(m[i + 1].opcode == Opcode.MOVE_RESULT && (m[i + 1] as OneRegisterInstruction).registerA == product.registerC)
        check(dy <= 15 && dy !in v..v+5 && product.registerC <= 15 && modeReg <= 15)
        val s = settings.implementation!!.instructions.toList()
        val sort = s.indices.single { s[it].member() == "sortPreferenceGroups" }
        val group = (s[sort] as FiveRegisterInstruction).registerC
        gate.addInstructions(center + 1, """
            invoke-static {v$reg}, $helper->center(Ljava/lang/Object;)Ljava/lang/Object;
            move-result-object v$reg
        """)
        map.addInstructions(i + 3, """
            invoke-static {v$v, v${v+1}, v${v+4}, v${product.registerC}, v$dy}, $helper->adjust(Landroid/view/View;Landroid/graphics/Rect;FFF)F
            move-result v$dy
        """)
        map.addInstructions(mode + 2, "invoke-static {v$modeReg}, $helper->scaleMode(I)V")
        settings.addInstructions(sort, "invoke-static {v$group}, $helper->settings(Landroid/preference/PreferenceGroup;)V")
    }
}
