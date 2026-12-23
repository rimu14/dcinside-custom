package app.morphe.patches.dcinsidecustom.block

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.getReference
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patches.dcinsidecustom.block.fingerprints.BlockFilterFingerprint
import app.morphe.patches.dcinsidecustom.block.fingerprints.CommentListFilterFingerprint
import app.morphe.patches.dcinsidecustom.block.fingerprints.CommentNotificationFilterFingerprint
import app.morphe.patches.dcinsidecustom.shared.Constants.COMPATIBILITY_DC_INSIDE
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.Instruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val BLOCK_CHECK_BYPASS_METHOD_REFERENCE =
    "Lapp/morphe/extension/dcinsidecustom/block/WildcardMatcher;->isBlockedForCommentNotification(Ljava/lang/Object;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Z"

@Suppress("unused")
val disableCommentListBlockPatch = patch(
    name = "Disable comment list block",
    description = "Disables block filtering in comment lists and comment notifications.",
) {
    compatibleWith(COMPATIBILITY_DC_INSIDE)
    extendWith("extensions/dcinside-custom.mpe")

    execute {
        val blockFilterMethod = BlockFilterFingerprint.method
        val blockFilterSignature = BlockFilterSignature(
            definingClass = blockFilterMethod.definingClass,
            name = blockFilterMethod.name,
            parameterTypes = blockFilterMethod.parameterTypes.map { it.toString() },
            returnType = blockFilterMethod.returnType,
        )

        fun getBlockCheckCallIndexes(method: MutableMethod, minimumCount: Int): List<Int> {
            val blockCheckIndexes = ArrayList<Int>(minimumCount)

            method.instructions.forEachIndexed { index, instruction ->
                val reference = instruction.getReference<MethodReference>() ?: return@forEachIndexed
                if (
                    (instruction.opcode == Opcode.INVOKE_STATIC || instruction.opcode == Opcode.INVOKE_STATIC_RANGE) &&
                    blockFilterSignature.matches(reference)
                ) {
                    blockCheckIndexes.add(index)
                }
            }

            if (blockCheckIndexes.size < minimumCount) {
                throw PatchException(
                    "Expected at least $minimumCount block check calls in " +
                        "${method.definingClass}->${method.name}, found ${blockCheckIndexes.size}.",
                )
            }

            return blockCheckIndexes
        }

        fun replaceBlockCheckCall(method: MutableMethod, instructionIndex: Int) {
            when (val instruction = method.getInstruction<Instruction>(instructionIndex)) {
                is FiveRegisterInstruction -> {
                    if (instruction.registerCount != 5) {
                        throw PatchException(
                            "Unexpected register count (${instruction.registerCount}) for block check call in " +
                                "${method.definingClass}->${method.name}.",
                        )
                    }

                    method.replaceInstruction(
                        instructionIndex,
                        "invoke-static {v${instruction.registerC}, v${instruction.registerD}, " +
                            "v${instruction.registerE}, v${instruction.registerF}, v${instruction.registerG}}, " +
                            "$BLOCK_CHECK_BYPASS_METHOD_REFERENCE",
                    )
                }

                is RegisterRangeInstruction -> {
                    val argumentStart = when (instruction.registerCount) {
                        5 -> instruction.startRegister
                        // Legacy 5.2.7 range call had a leading receiver slot.
                        6 -> instruction.startRegister + 1
                        else -> throw PatchException(
                            "Unexpected register count (${instruction.registerCount}) for block check/range call in " +
                                "${method.definingClass}->${method.name}.",
                        )
                    }

                    method.replaceInstruction(
                        instructionIndex,
                        "invoke-static/range {v$argumentStart .. v${argumentStart + 4}}, $BLOCK_CHECK_BYPASS_METHOD_REFERENCE",
                    )
                }

                else -> {
                    throw PatchException(
                        "Unsupported block check invocation format in " +
                            "${method.definingClass}->${method.name}: ${instruction.opcode}.",
                    )
                }
            }
        }

        fun patchBlockChecks(method: MutableMethod, minimumCount: Int) {
            getBlockCheckCallIndexes(method, minimumCount).forEach { instructionIndex ->
                replaceBlockCheckCall(method, instructionIndex)
            }
        }

        CommentListFilterFingerprint.method.addInstructions(
            0,
            """
                const/4 p1, 0x0
                return p1
            """.trimIndent(),
        )

        patchBlockChecks(CommentNotificationFilterFingerprint.method, minimumCount = 2)
    }
}

private data class BlockFilterSignature(
    val definingClass: String,
    val name: String,
    val parameterTypes: List<String>,
    val returnType: String,
) {
    fun matches(reference: MethodReference): Boolean =
        reference.definingClass == definingClass &&
            reference.name == name &&
            reference.returnType == returnType &&
            reference.parameterTypes.map { it.toString() } == parameterTypes
}
