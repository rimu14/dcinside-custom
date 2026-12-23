package app.morphe.patches.dcinsidecustom.main.fingerprints

import app.morphe.patcher.Fingerprint
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val RECYCLER_VIEW_CLASS = "Landroidx/recyclerview/widget/RecyclerView;"
private const val APP_BAR_LAYOUT_CLASS = "Lcom/google/android/material/appbar/AppBarLayout;"
private const val STATE_ANNOUNCE_VIEW_CLASS = "Lcom/dcinside/app/view/StateAnnounceView;"
private const val DC_TOOLBAR_CLASS = "Lcom/dcinside/app/view/DcToolbar;"

// 5.3.42: Lcom/dcinside/app/main/MainFragment (R8 name Lwe6) keeps the two list
// RecyclerViews, the main AppBarLayout, and the StateAnnounceView as fields. Its
// onViewCreated(View, Bundle) wires the DcToolbar, RecyclerViews, and StateAnnounceView.
// This identifies the fragment without relying on R8-renamed class names or resource IDs.
private fun ClassDef.isMainFragment(): Boolean =
    fields.any { it.type == RECYCLER_VIEW_CLASS } &&
        fields.any { it.type == APP_BAR_LAYOUT_CLASS } &&
        fields.any { it.type == STATE_ANNOUNCE_VIEW_CLASS }

private fun Method.invokesMethodOn(definingClass: String): Boolean {
    val instructions = implementation?.instructions ?: return false
    return instructions.any { instruction ->
        val reference = (instruction as? ReferenceInstruction)?.reference as? MethodReference
        reference?.definingClass == definingClass
    }
}

internal object MainFragmentOnViewCreatedFingerprint : Fingerprint(
    name = "onViewCreated",
    parameters = listOf("Landroid/view/View;", "Landroid/os/Bundle;"),
    returnType = "V",
    custom = { method, classDef ->
        classDef.isMainFragment() &&
            method.invokesMethodOn(DC_TOOLBAR_CLASS) &&
            method.invokesMethodOn(RECYCLER_VIEW_CLASS) &&
            method.invokesMethodOn(STATE_ANNOUNCE_VIEW_CLASS)
    },
)
