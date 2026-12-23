package app.morphe.patches.dcinsidecustom.title.fingerprints

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.util.getReference
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val TOOLBAR_CLASS = "Landroidx/appcompat/widget/Toolbar;"
private const val CHAR_SEQUENCE = "Ljava/lang/CharSequence;"
private const val TITLE_VIEW_CLASS = "Landroid/widget/TextView;"

private fun ClassDef.hasMethod(
    name: String,
    returnType: String,
    parameters: List<String>,
): Boolean = methods.any { method ->
    method.name == name &&
        method.returnType == returnType &&
        method.parameterTypes.map { it.toString() } == parameters
}

private fun Method.invokesSuperToolbarSetTitle(): Boolean {
    val instructions = implementation?.instructions ?: return false
    return instructions.any { instruction ->
        if (instruction.opcode != Opcode.INVOKE_SUPER) {
            return@any false
        }

        val reference = instruction.getReference<MethodReference>() ?: return@any false
        reference.definingClass == TOOLBAR_CLASS &&
            reference.name == "setTitle" &&
            reference.returnType == "V" &&
            reference.parameterTypes.map { it.toString() } == listOf(CHAR_SEQUENCE)
    }
}

// 5.3.42: Lcom/dcinside/app/view/DcListToolbar; extends AppCompat Toolbar and owns the
// title TextView inflated from view_toolbar_overlay.xml (toolbar_title) for the gallery
// post list screen. getTitleText/setTitleCompoundRight are unique public markers, so the
// fingerprint does not depend on R8-renamed class names or resource IDs.
private fun ClassDef.isGalleryListToolbar(): Boolean =
    superclass == TOOLBAR_CLASS &&
        hasMethod("getTitleText", CHAR_SEQUENCE, emptyList()) &&
        hasMethod("setTitleCompoundRight", "V", listOf("Landroid/graphics/drawable/Drawable;"))

// 5.3.42: Lcom/dcinside/app/view/DcToolbar; extends AppCompat Toolbar and owns the
// title TextView inflated from view_toolbar_overlay.xml (toolbar_title) for post read.
// getTitleView/setInfoTitle are unique public markers.
private fun ClassDef.isPostReadToolbar(): Boolean =
    superclass == TOOLBAR_CLASS &&
        hasMethod("getTitleView", TITLE_VIEW_CLASS, emptyList()) &&
        hasMethod("setInfoTitle", "V", listOf(CHAR_SEQUENCE))

private fun Method.invokesSuperToolbarOnAttachedToWindow(): Boolean {
    val instructions = implementation?.instructions ?: return false
    return instructions.any { instruction ->
        if (instruction.opcode != Opcode.INVOKE_SUPER) {
            return@any false
        }

        val reference = instruction.getReference<MethodReference>() ?: return@any false
        reference.definingClass == TOOLBAR_CLASS &&
            reference.name == "onAttachedToWindow" &&
            reference.returnType == "V" &&
            reference.parameterTypes.isEmpty()
    }
}

// Hooks DcListToolbar.setTitle(CharSequence).
internal object ListToolbarSetTitleFingerprint : Fingerprint(
    name = "setTitle",
    parameters = listOf(CHAR_SEQUENCE),
    returnType = "V",
    custom = { method, classDef ->
        classDef.isGalleryListToolbar() && method.invokesSuperToolbarSetTitle()
    },
)

// Hooks DcListToolbar.onAttachedToWindow(). Used to register the auto-refresh icon
// relocator with the toolbar once it is attached.
internal object ListToolbarOnAttachedToWindowFingerprint : Fingerprint(
    name = "onAttachedToWindow",
    parameters = emptyList(),
    returnType = "V",
    custom = { method, classDef ->
        classDef.isGalleryListToolbar() && method.invokesSuperToolbarOnAttachedToWindow()
    },
)

// Hooks DcToolbar.setTitle(CharSequence).
internal object ReadToolbarSetTitleFingerprint : Fingerprint(
    name = "setTitle",
    parameters = listOf(CHAR_SEQUENCE),
    returnType = "V",
    custom = { method, classDef ->
        classDef.isPostReadToolbar() && method.invokesSuperToolbarSetTitle()
    },
)
