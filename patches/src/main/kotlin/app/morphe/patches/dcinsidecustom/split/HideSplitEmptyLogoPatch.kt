package app.morphe.patches.dcinsidecustom.split

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.getReference
import app.morphe.patches.dcinsidecustom.settings.customSettingsPatch
import app.morphe.patches.dcinsidecustom.shared.Constants.COMPATIBILITY_DC_INSIDE
import app.morphe.patches.dcinsidecustom.split.fingerprints.PostContainerOnCreateFingerprint
import app.morphe.patches.dcinsidecustom.split.fingerprints.PostContainerOnResumeFingerprint
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val SPLIT_EMPTY_LOGO_HIDER_METHOD_REFERENCE =
    "Lapp/morphe/extension/dcinsidecustom/split/SplitEmptyLogoHider;->apply(Landroid/app/Activity;)V"

@Suppress("unused")
val hideSplitEmptyLogoPatch = patch(
    name = "Hide split empty logo",
    description = "Hides the DCInside logo shown when no post is selected in split mode.",
) {
    compatibleWith(COMPATIBILITY_DC_INSIDE)
    extendWith("extensions/dcinside-custom.mpe")
    dependsOn(customSettingsPatch)

    execute {
        val onCreateMethod = PostContainerOnCreateFingerprint.method
        val setContentViewIndex = onCreateMethod.instructions.indexOfFirst { instruction ->
            val reference = instruction.getReference<MethodReference>() ?: return@indexOfFirst false
            reference.name == "setContentView" &&
                reference.returnType == "V" &&
                reference.parameterTypes.map { it.toString() } == listOf("Landroid/view/View;")
        }

        if (setContentViewIndex < 0) {
            throw PatchException(
                "Could not find setContentView(View) call in " +
                    "${onCreateMethod.definingClass}->${onCreateMethod.name}.",
            )
        }

        onCreateMethod.addInstructions(
            setContentViewIndex + 1,
            "invoke-static/range {p0 .. p0}, $SPLIT_EMPTY_LOGO_HIDER_METHOD_REFERENCE",
        )

        val onResumeMethod = PostContainerOnResumeFingerprint.method
        onResumeMethod.addInstructions(
            0,
            "invoke-static/range {p0 .. p0}, $SPLIT_EMPTY_LOGO_HIDER_METHOD_REFERENCE",
        )
    }
}
