package app.morphe.patches.dcinsidecustom.ui

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.listDecodableFiles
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
import org.w3c.dom.Attr
import org.w3c.dom.Element

private const val SPLASH_THEME_NAME = "DCSplashTheme"
private const val SPLASH_ICON_ATTRIBUTE = "windowSplashScreenAnimatedIcon"
private const val SPLASH_ICON_ATTRIBUTE_LEGACY_NAME = "0x7f040781"
private const val TRANSPARENT_COLOR = "@android:color/transparent"
private val SPLASH_THEME_STYLE_PATHS = listOf(
    "res/values/styles.xml",
    "res/values-night/styles.xml",
    "res/values-v31/styles.xml",
    "res/values-night-v31/styles.xml",
)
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
        // Remove the startup splash DCInside emblem by replacing the DCSplashTheme
        // windowSplashScreenAnimatedIcon resource in every configuration with transparent.
        // Theme.SplashScreen.Common also sets windowBackground to
        // compat_splash_screen_no_icon_background, which reads the theme's
        // windowSplashScreenAnimatedIcon attribute, so overriding the style item covers both
        // the platform splash screen and the compatibility splash background.
        val stylePaths = listDecodableFiles("res/values*/styles.xml").ifEmpty {
            SPLASH_THEME_STYLE_PATHS
        }
        for (path in stylePaths) {
            document(path).use { document ->
                val styles = document.getElementsByTagName("style")
                for (styleIndex in 0 until styles.length) {
                    val style = styles.item(styleIndex) as? Element ?: continue
                    val styleName = style.getAttribute("name")
                    if (styleName != SPLASH_THEME_NAME &&
                        !styleName.endsWith("/$SPLASH_THEME_NAME")
                    ) {
                        continue
                    }

                    val items = style.childNodes
                    for (itemIndex in 0 until items.length) {
                        val item = items.item(itemIndex) as? Element ?: continue
                        if (item.tagName == "item" && isSplashIconAttribute(item.getAttribute("name"))) {
                            item.textContent = TRANSPARENT_COLOR
                        }
                    }

                    val attributes = style.attributes
                    for (attributeIndex in 0 until attributes.length) {
                        val attribute = attributes.item(attributeIndex) as? Attr ?: continue
                        if (isSplashIconAttribute(attribute.name)) {
                            style.setAttribute(attribute.name, TRANSPARENT_COLOR)
                        }
                    }
                }
            }
        }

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

private fun isSplashIconAttribute(name: String?): Boolean {
    if (name.isNullOrEmpty()) {
        return false
    }
    return name == SPLASH_ICON_ATTRIBUTE ||
        name.endsWith(":$SPLASH_ICON_ATTRIBUTE") ||
        name == SPLASH_ICON_ATTRIBUTE_LEGACY_NAME
}
