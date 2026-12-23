package app.morphe.patches.dcinsidecustom.settings

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch
import app.morphe.patches.dcinsidecustom.settings.fingerprints.ApplicationOnCreateFingerprint
import app.morphe.patches.dcinsidecustom.shared.Constants.COMPATIBILITY_DC_INSIDE

@Suppress("unused")
internal val customSettingsPatch = patch {
    compatibleWith(COMPATIBILITY_DC_INSIDE)

    execute {
        ApplicationOnCreateFingerprint.method.addInstructions(
            0,
            "invoke-static {p0}, Lapp/morphe/extension/dcinsidecustom/settings/CustomSettings;->init(Landroid/app/Application;)V",
        )
    }
}
