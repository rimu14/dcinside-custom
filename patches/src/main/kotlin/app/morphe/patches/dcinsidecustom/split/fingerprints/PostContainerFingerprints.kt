package app.morphe.patches.dcinsidecustom.split.fingerprints

import app.morphe.patcher.Fingerprint
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction

// 5.3.42: res/layout/activity_post_container_split.xml (0x7f0e004b) is the only layout
// that contains the split empty placeholder (post_container_no_read / drawable no_read).
private const val SPLIT_LAYOUT_ID = 0x7f0e004b

private fun Method.referencesLiteral(value: Int): Boolean {
    val instructions = implementation?.instructions ?: return false
    return instructions.any { instruction ->
        instruction is NarrowLiteralInstruction && instruction.narrowLiteral == value
    }
}

private fun Method.isOnCreateWithSplitLayout(): Boolean =
    name == "onCreate" &&
        returnType == "V" &&
        parameterTypes.size == 1 &&
        parameterTypes.first().toString() == "Landroid/os/Bundle;" &&
        referencesLiteral(SPLIT_LAYOUT_ID)

internal object PostContainerOnCreateFingerprint : Fingerprint(
    name = "onCreate",
    parameters = listOf("Landroid/os/Bundle;"),
    returnType = "V",
    custom = { method, classDef ->
        method.referencesLiteral(SPLIT_LAYOUT_ID) &&
            classDef.methods.any { candidate ->
                candidate.name == "onResume" &&
                    candidate.returnType == "V" &&
                    candidate.parameterTypes.isEmpty()
            }
    },
)

internal object PostContainerOnResumeFingerprint : Fingerprint(
    name = "onResume",
    parameters = emptyList(),
    returnType = "V",
    custom = { _, classDef ->
        classDef.methods.any { candidate -> candidate.isOnCreateWithSplitLayout() }
    },
)
