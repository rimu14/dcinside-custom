package app.morphe.patches.dcinsidecustom.settings.fingerprints

import app.morphe.patcher.Fingerprint

// 5.3.42: Lcom/dcinside/app/Application; extends Landroid/app/Application;
internal object ApplicationOnCreateFingerprint : Fingerprint(
    definingClass = "Lcom/dcinside/app/Application;",
    name = "onCreate",
    returnType = "V",
    parameters = emptyList(),
)
