package app.morphe.patches.dcinsidecustom.block.fingerprints

import app.morphe.patcher.Fingerprint

// 5.3.42: Lvy0;.b(Lwy0;String;String;String;String;)Z (static)
// 5.2.7: Lcom/dcinside/app/realm/e$a;.b(Lcom/dcinside/app/realm/e;String;String;String;String;)Z
internal object BlockFilterFingerprint : Fingerprint(
    parameters = listOf(
        "L",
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
