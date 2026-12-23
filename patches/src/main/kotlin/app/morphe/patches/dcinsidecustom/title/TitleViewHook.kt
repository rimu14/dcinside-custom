package app.morphe.patches.dcinsidecustom.title

import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val VIEW_CLASS = "Landroid/view/View;"

/**
 * Injects a call to [hiderMethodReference] with the toolbar title TextView at every return.
 *
 * The app's setTitle implementations reuse their `this` (p0) register as scratch space, so p0 no
 * longer holds the toolbar when the method returns. The title TextView is still in the register
 * passed to the final `View.setVisibility(int)` call, so use that register instead.
 */
internal fun MutableMethod.injectTitleHiderAtReturns(hiderMethodReference: String) {
    val originalInstructions = instructions.toList()
    val titleViewRegister = originalInstructions.firstNotNullOfOrNull { instruction ->
        if (instruction.opcode != Opcode.INVOKE_VIRTUAL &&
            instruction.opcode != Opcode.INVOKE_VIRTUAL_RANGE
        ) {
            return@firstNotNullOfOrNull null
        }

        val reference = (instruction as? ReferenceInstruction)?.reference as? MethodReference
            ?: return@firstNotNullOfOrNull null
        if (reference.definingClass != VIEW_CLASS ||
            reference.name != "setVisibility" ||
            reference.returnType != "V" ||
            reference.parameterTypes.map { it.toString() } != listOf("I")
        ) {
            return@firstNotNullOfOrNull null
        }

        when (instruction) {
            is FiveRegisterInstruction -> instruction.registerC
            is RegisterRangeInstruction -> instruction.startRegister
            else -> null
        }
    } ?: throw PatchException(
        "Could not find title View.setVisibility call in $definingClass->$name.",
    )

    val returnIndexes = originalInstructions.mapIndexedNotNull { index, instruction ->
        if (instruction.opcode == Opcode.RETURN_VOID) index else null
    }
    if (returnIndexes.isEmpty()) {
        throw PatchException("Could not find return-void in $definingClass->$name.")
    }

    // Replace each return-void at its location so existing branch targets still run the hook,
    // then add a return-void after it. Process from the end so earlier indexes stay valid.
    returnIndexes.asReversed().forEach { index ->
        replaceInstruction(index, "invoke-static {v$titleViewRegister}, $hiderMethodReference")
        addInstruction(index + 1, "return-void")
    }
}
