package app.morphe.patches.dcinsidecustom.ui

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.getReference
import app.morphe.patches.dcinsidecustom.main.fingerprints.MainFragmentOnViewCreatedFingerprint
import app.morphe.patches.dcinsidecustom.settings.customSettingsPatch
import app.morphe.patches.dcinsidecustom.shared.Constants.COMPATIBILITY_DC_INSIDE
import app.morphe.patches.dcinsidecustom.split.fingerprints.PostContainerOnCreateFingerprint
import app.morphe.patches.dcinsidecustom.split.fingerprints.PostContainerOnResumeFingerprint
import app.morphe.patches.dcinsidecustom.title.fingerprints.ListToolbarOnAttachedToWindowFingerprint
import app.morphe.patches.dcinsidecustom.title.fingerprints.ListToolbarSetTitleFingerprint
import app.morphe.patches.dcinsidecustom.title.fingerprints.ReadToolbarSetTitleFingerprint
import app.morphe.patches.dcinsidecustom.title.injectTitleHiderAtReturns
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val SPLIT_EMPTY_LOGO_HIDER_METHOD_REFERENCE =
    "Lapp/morphe/extension/dcinsidecustom/split/SplitEmptyLogoHider;->apply(Landroid/app/Activity;)V"
private const val GALLERY_LIST_TITLE_HIDER_METHOD_REFERENCE =
    "Lapp/morphe/extension/dcinsidecustom/title/GalleryListTitleHider;->apply(Landroid/widget/TextView;)V"
private const val READ_TOP_TITLE_HIDER_METHOD_REFERENCE =
    "Lapp/morphe/extension/dcinsidecustom/title/ReadTopTitleHider;->apply(Landroid/widget/TextView;)V"
private const val AUTO_REFRESH_RELOCATOR_METHOD_REFERENCE =
    "Lapp/morphe/extension/dcinsidecustom/toolbar/AutoRefreshRelocator;->apply(Landroid/view/View;)V"
private const val MAIN_LOGO_HIDER_METHOD_REFERENCE =
    "Lapp/morphe/extension/dcinsidecustom/main/MainLogoHider;->apply(Landroid/view/View;)V"

@Suppress("unused")
val hideDcInsideUiPatch = patch(
    name = "Hide DCInside UI",
    description = "Hides DCInside splash/main branding and titles, and moves the auto-refresh button next to the menu button.",
) {
    compatibleWith(COMPATIBILITY_DC_INSIDE)
    dependsOn(customSettingsPatch)

    execute {
        // Split mode empty placeholder logo.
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

        PostContainerOnResumeFingerprint.method.addInstructions(
            0,
            "invoke-static/range {p0 .. p0}, $SPLIT_EMPTY_LOGO_HIDER_METHOD_REFERENCE",
        )

        // Gallery list title and post read top title.
        ListToolbarSetTitleFingerprint.method
            .injectTitleHiderAtReturns(GALLERY_LIST_TITLE_HIDER_METHOD_REFERENCE)
        ReadToolbarSetTitleFingerprint.method
            .injectTitleHiderAtReturns(READ_TOP_TITLE_HIDER_METHOD_REFERENCE)

        // Relocate the gallery post list auto-refresh/pause button next to the menu button.
        ListToolbarOnAttachedToWindowFingerprint.method.addInstructions(
            0,
            "invoke-static {p0}, $AUTO_REFRESH_RELOCATOR_METHOD_REFERENCE",
        )

        // Hide the DCInside logo at the top of the main screen (fragment_main_basic/split).
        MainFragmentOnViewCreatedFingerprint.method.addInstructions(
            0,
            "invoke-static {p1}, $MAIN_LOGO_HIDER_METHOD_REFERENCE",
        )
    }
}
