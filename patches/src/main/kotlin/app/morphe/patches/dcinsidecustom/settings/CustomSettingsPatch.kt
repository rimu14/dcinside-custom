package app.morphe.patches.dcinsidecustom.settings

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.getReference
import app.morphe.patches.dcinsidecustom.settings.fingerprints.ApplicationOnCreateFingerprint
import app.morphe.patches.dcinsidecustom.shared.Constants.COMPATIBILITY_DC_INSIDE
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

@Suppress("unused")
internal val customSettingsPatch = patch {
    compatibleWith(COMPATIBILITY_DC_INSIDE)
    extendWith("extensions/dcinside-custom.mpe")

    execute {
        val onCreateMethod = ApplicationOnCreateFingerprint.method
        val superOnCreateIndex = onCreateMethod.instructions.indexOfFirst { instruction ->
            (instruction.opcode == Opcode.INVOKE_SUPER || instruction.opcode == Opcode.INVOKE_SUPER_RANGE) &&
                instruction.getReference<MethodReference>()?.let { reference ->
                    reference.definingClass == "Landroid/app/Application;" &&
                        reference.name == "onCreate" &&
                        reference.returnType == "V" &&
                        reference.parameterTypes.isEmpty()
                } == true
        }

        if (superOnCreateIndex < 0) {
            throw PatchException(
                "Could not find super.onCreate() in " +
                    "${onCreateMethod.definingClass}->${onCreateMethod.name}.",
            )
        }

        // Inject after super.onCreate() instead of at index 0 so app initialization completes first.
        onCreateMethod.addInstructions(
            superOnCreateIndex + 1,
            "invoke-static/range {p0 .. p0}, Lapp/morphe/extension/dcinsidecustom/settings/CustomSettings;->init(Landroid/app/Application;)V",
        )
    }
}
