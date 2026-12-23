package app.morphe.patches.dcinsidecustom.title

import app.morphe.patcher.patch.patch
import app.morphe.patches.dcinsidecustom.settings.customSettingsPatch
import app.morphe.patches.dcinsidecustom.shared.Constants.COMPATIBILITY_DC_INSIDE
import app.morphe.patches.dcinsidecustom.title.fingerprints.ListToolbarSetTitleFingerprint

private const val GALLERY_LIST_TITLE_HIDER_METHOD_REFERENCE =
    "Lapp/morphe/extension/dcinsidecustom/title/GalleryListTitleHider;->apply(Landroid/widget/TextView;)V"

@Suppress("unused")
val hideGalleryListTitlePatch = patch(
    name = "Hide gallery list title",
    description = "Hides the gallery name shown at the top of the gallery post list screen.",
) {
    compatibleWith(COMPATIBILITY_DC_INSIDE)
    dependsOn(customSettingsPatch)

    execute {
        ListToolbarSetTitleFingerprint.method
            .injectTitleHiderAtReturns(GALLERY_LIST_TITLE_HIDER_METHOD_REFERENCE)
    }
}
