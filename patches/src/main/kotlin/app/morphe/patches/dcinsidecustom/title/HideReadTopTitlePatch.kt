package app.morphe.patches.dcinsidecustom.title

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.morphe.patches.dcinsidecustom.settings.customSettingsPatch
import app.morphe.patches.dcinsidecustom.shared.Constants.COMPATIBILITY_DC_INSIDE
import app.morphe.patches.dcinsidecustom.title.fingerprints.ReadToolbarSetTitleFingerprint
import com.android.tools.smali.dexlib2.Opcode

private const val READ_TOP_TITLE_HIDER_METHOD_REFERENCE =
    "Lapp/morphe/extension/dcinsidecustom/title/ReadTopTitleHider;->apply(Landroid/view/View;)V"

@Suppress("unused")
val hideReadTopTitlePatch = patch(
    name = "Hide post top large title",
    description = "Hides the larger top title shown above the post content.",
) {
    compatibleWith(COMPATIBILITY_DC_INSIDE)
    extendWith("extensions/dcinside-custom.mpe")
    dependsOn(customSettingsPatch)

    execute {
        val setTitleMethod = ReadToolbarSetTitleFingerprint.method
        val returnIndexes = setTitleMethod.instructions.mapIndexedNotNull { index, instruction ->
            if (instruction.opcode == Opcode.RETURN_VOID) index else null
        }

        if (returnIndexes.isEmpty()) {
            throw PatchException(
                "Could not find return-void in ${setTitleMethod.definingClass}->${setTitleMethod.name}.",
            )
        }

        // Insert from the end so earlier indexes stay valid if a future build adds more returns.
        returnIndexes.asReversed().forEach { index ->
            setTitleMethod.addInstructions(
                index,
                "invoke-static {p0}, $READ_TOP_TITLE_HIDER_METHOD_REFERENCE",
            )
        }
    }
}
