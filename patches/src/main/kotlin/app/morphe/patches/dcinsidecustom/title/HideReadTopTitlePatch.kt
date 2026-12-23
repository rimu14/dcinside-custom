package app.morphe.patches.dcinsidecustom.title

import app.morphe.patcher.patch.patch
import app.morphe.patches.dcinsidecustom.settings.customSettingsPatch
import app.morphe.patches.dcinsidecustom.shared.Constants.COMPATIBILITY_DC_INSIDE
import app.morphe.patches.dcinsidecustom.title.fingerprints.ReadToolbarSetTitleFingerprint

private const val READ_TOP_TITLE_HIDER_METHOD_REFERENCE =
    "Lapp/morphe/extension/dcinsidecustom/title/ReadTopTitleHider;->apply(Landroid/widget/TextView;)V"

@Suppress("unused")
val hideReadTopTitlePatch = patch(
    name = "Hide post top large title",
    description = "Hides the larger top title shown above the post content.",
) {
    compatibleWith(COMPATIBILITY_DC_INSIDE)
    dependsOn(customSettingsPatch)

    execute {
        ReadToolbarSetTitleFingerprint.method
            .injectTitleHiderAtReturns(READ_TOP_TITLE_HIDER_METHOD_REFERENCE)
    }
}
