package app.morphe.patches.dcinsidecustom.block.fingerprints

import app.morphe.patcher.Fingerprint

// 5.3.42: Lx11;.c(Z;String;String;String;String;String;)Z (public final instance)
// 5.2.7: Lcom/dcinside/app/settings/block/d;.d(Z;String;String;String;String;String;)Z
internal object BlockValuesFilterFingerprint : Fingerprint(
    parameters = listOf(
        "Z",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
    ),
    returnType = "Z",
    custom = { method, _ ->
        method.countContainsObjectCalls() >= 2 && method.countWordContainsCalls() >= 1
    },
)
