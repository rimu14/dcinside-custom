package app.morphe.patches.dcinsidecustom.block

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.getReference
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patches.dcinsidecustom.block.fingerprints.CommentListFilterFingerprint
import app.morphe.patches.dcinsidecustom.block.fingerprints.CommentNotificationFilterFingerprint
import app.morphe.patches.dcinsidecustom.block.fingerprints.isBlockCheckCall
import app.morphe.patches.dcinsidecustom.block.fingerprints.isStaticInvoke
import app.morphe.patches.dcinsidecustom.settings.customSettingsPatch
import app.morphe.patches.dcinsidecustom.shared.Constants.COMPATIBILITY_DC_INSIDE
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.Instruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val COMMENT_LIST_BLOCK_ENABLED_METHOD_REFERENCE =
    "Lapp/morphe/extension/dcinsidecustom/settings/CustomSettings;->isDisableCommentListBlockEnabled()Z"
private const val FILTER_NOTIFICATION_BLOCKED_METHOD_REFERENCE =
    "Lapp/morphe/extension/dcinsidecustom/block/WildcardMatcher;->filterCommentNotificationBlocked(Z)Z"

@Suppress("unused")
val disableCommentListBlockPatch = patch(
    name = "Disable comment list block",
    description = "Disables block filtering in comment lists and comment notifications.",
) {
    compatibleWith(COMPATIBILITY_DC_INSIDE)
    extendWith("extensions/dcinside-custom.mpe")
    dependsOn(customSettingsPatch)

    execute {
        val commentListMethod = CommentListFilterFingerprint.method
        commentListMethod.addInstructionsWithLabels(
            0,
            """
                invoke-static {}, $COMMENT_LIST_BLOCK_ENABLED_METHOD_REFERENCE
                move-result v0
                if-eqz v0, :continue
                const/4 v0, 0x0
                return v0
                :continue
                nop
            """.trimIndent(),
        )

        val notificationMethod = CommentNotificationFilterFingerprint.method
        val blockCheckIndexes = notificationMethod.instructions
            .withIndex()
            .filter { (_, instruction) ->
                instruction.isStaticInvoke() &&
                    instruction.getReference<MethodReference>()?.isBlockCheckCall() == true
            }
            .map { (index, _) -> index }
            .toList()

        if (blockCheckIndexes.size < 2) {
            throw PatchException(
                "Expected at least 2 block check calls in " +
                    "${notificationMethod.definingClass}->${notificationMethod.name}, " +
                    "found ${blockCheckIndexes.size}.",
            )
        }

        blockCheckIndexes.asReversed().forEach { callIndex ->
            val moveResultIndex = callIndex + 1
            val moveResult = notificationMethod.getInstruction<Instruction>(moveResultIndex)
            if (moveResult.opcode != Opcode.MOVE_RESULT) {
                throw PatchException(
                    "Expected move-result after block check call at index $callIndex in " +
                        "${notificationMethod.definingClass}->${notificationMethod.name}, " +
                        "found ${moveResult.opcode}.",
                )
            }

            val resultRegister = (moveResult as OneRegisterInstruction).registerA
            val invokeInstruction = if (resultRegister < 16) {
                "invoke-static {v$resultRegister}, $FILTER_NOTIFICATION_BLOCKED_METHOD_REFERENCE"
            } else {
                "invoke-static/range {v$resultRegister .. v$resultRegister}, " +
                    FILTER_NOTIFICATION_BLOCKED_METHOD_REFERENCE
            }

            notificationMethod.addInstructions(
                moveResultIndex + 1,
                """
                    $invokeInstruction
                    move-result v$resultRegister
                """.trimIndent(),
            )
        }
    }
}
