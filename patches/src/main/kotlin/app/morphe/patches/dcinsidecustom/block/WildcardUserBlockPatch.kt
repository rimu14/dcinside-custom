package app.morphe.patches.dcinsidecustom.block

import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.getReference
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patches.dcinsidecustom.block.fingerprints.BlockFilterFingerprint
import app.morphe.patches.dcinsidecustom.block.fingerprints.BlockStateFingerprint
import app.morphe.patches.dcinsidecustom.block.fingerprints.BlockValuesFilterFingerprint
import app.morphe.patches.dcinsidecustom.block.fingerprints.isContainsObjectCall
import app.morphe.patches.dcinsidecustom.block.fingerprints.isWordContainsCall
import app.morphe.patches.dcinsidecustom.settings.customSettingsPatch
import app.morphe.patches.dcinsidecustom.shared.Constants.COMPATIBILITY_DC_INSIDE
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.Instruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val MATCHER_METHOD_REFERENCE =
    "Lapp/morphe/extension/dcinsidecustom/block/WildcardMatcher;->matchesAny(Ljava/lang/Iterable;Ljava/lang/String;)Z"
private const val WORD_MATCH_METHOD_REFERENCE =
    "Lapp/morphe/extension/dcinsidecustom/block/WildcardMatcher;->containsOrWildcardMatch(Ljava/lang/String;Ljava/lang/String;)Z"

@Suppress("unused")
val wildcardBlockPatch = patch(
    name = "Enable wildcard block",
    description = "Adds wildcard blocking for post titles and nicknames.",
) {
    compatibleWith(COMPATIBILITY_DC_INSIDE)
    extendWith("extensions/dcinside-custom.mpe")
    dependsOn(customSettingsPatch)

    execute {
        fun getContainsCallIndexes(method: MutableMethod, minimumCount: Int): List<Int> {
            val containsIndexes = ArrayList<Int>(minimumCount)
            method.instructions.forEachIndexed { index, instruction ->
                val reference = instruction.getReference<MethodReference>() ?: return@forEachIndexed
                if (reference.isContainsObjectCall()) {
                    containsIndexes.add(index)
                }
            }

            if (containsIndexes.size < minimumCount) {
                throw PatchException(
                    "Expected at least $minimumCount contains(Ljava/lang/Object;) calls in " +
                        "${method.definingClass}->${method.name}, found ${containsIndexes.size}.",
                )
            }

            return containsIndexes
        }

        fun replaceContainsCall(method: MutableMethod, instructionIndex: Int) {
            when (val instruction = method.getInstruction<Instruction>(instructionIndex)) {
                is FiveRegisterInstruction -> {
                    if (instruction.registerCount != 2) {
                        throw PatchException(
                            "Unexpected register count (${instruction.registerCount}) for contains call in " +
                                "${method.definingClass}->${method.name}.",
                        )
                    }

                    method.replaceInstruction(
                        instructionIndex,
                        "invoke-static {v${instruction.registerC}, v${instruction.registerD}}, $MATCHER_METHOD_REFERENCE",
                    )
                }

                is RegisterRangeInstruction -> {
                    if (instruction.registerCount != 2) {
                        throw PatchException(
                            "Unexpected register count (${instruction.registerCount}) for contains/range call in " +
                                "${method.definingClass}->${method.name}.",
                        )
                    }

                    val startRegister = instruction.startRegister
                    method.replaceInstruction(
                        instructionIndex,
                        "invoke-static/range {v$startRegister .. v${startRegister + 1}}, $MATCHER_METHOD_REFERENCE",
                    )
                }

                else -> {
                    throw PatchException(
                        "Unsupported contains invocation format in " +
                            "${method.definingClass}->${method.name}: ${instruction.opcode}.",
                    )
                }
            }
        }

        fun patchWordContainsCall(method: MutableMethod, minimumCount: Int) {
            var wordContainsCount = 0
            var wordContainsIndex = -1
            var wordContainsParameterCount = -1

            method.instructions.forEachIndexed { index, instruction ->
                val reference = instruction.getReference<MethodReference>() ?: return@forEachIndexed
                if (!reference.isWordContainsCall()) {
                    return@forEachIndexed
                }

                wordContainsCount++
                if (wordContainsIndex == -1) {
                    wordContainsIndex = index
                    wordContainsParameterCount = reference.parameterTypes.size
                }
            }

            if (wordContainsCount < minimumCount || wordContainsIndex == -1) {
                throw PatchException(
                    "Expected at least $minimumCount Kotlin word-contains calls in " +
                        "${method.definingClass}->${method.name}, found $wordContainsCount.",
                )
            }

            val instructionIndex = wordContainsIndex
            val expectedRegisterCount = wordContainsParameterCount
            when (val instruction = method.getInstruction<Instruction>(instructionIndex)) {
                is FiveRegisterInstruction -> {
                    if (instruction.registerCount != expectedRegisterCount) {
                        throw PatchException(
                            "Unexpected register count (${instruction.registerCount}) for word-contains call in " +
                                "${method.definingClass}->${method.name}.",
                        )
                    }

                    method.replaceInstruction(
                        instructionIndex,
                        "invoke-static {v${instruction.registerC}, v${instruction.registerD}}, $WORD_MATCH_METHOD_REFERENCE",
                    )
                }

                is RegisterRangeInstruction -> {
                    if (instruction.registerCount != expectedRegisterCount) {
                        throw PatchException(
                            "Unexpected register count (${instruction.registerCount}) for word-contains/range call in " +
                                "${method.definingClass}->${method.name}.",
                        )
                    }

                    val startRegister = instruction.startRegister
                    method.replaceInstruction(
                        instructionIndex,
                        "invoke-static/range {v$startRegister .. v${startRegister + 1}}, $WORD_MATCH_METHOD_REFERENCE",
                    )
                }

                else -> {
                    throw PatchException(
                        "Unsupported word-contains invocation format in " +
                            "${method.definingClass}->${method.name}: ${instruction.opcode}.",
                    )
                }
            }
        }

        val blockFilterContains = getContainsCallIndexes(BlockFilterFingerprint.method, minimumCount = 2)
        replaceContainsCall(BlockFilterFingerprint.method, blockFilterContains.first())
        patchWordContainsCall(BlockFilterFingerprint.method, minimumCount = 1)

        val blockStateContains = getContainsCallIndexes(BlockStateFingerprint.method, minimumCount = 3)
        replaceContainsCall(BlockStateFingerprint.method, blockStateContains.first())

        val blockValuesContains = getContainsCallIndexes(BlockValuesFilterFingerprint.method, minimumCount = 2)
        replaceContainsCall(BlockValuesFilterFingerprint.method, blockValuesContains.first())
        patchWordContainsCall(BlockValuesFilterFingerprint.method, minimumCount = 1)
    }
}
