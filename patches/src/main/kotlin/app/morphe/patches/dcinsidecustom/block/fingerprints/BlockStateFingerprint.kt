package app.morphe.patches.dcinsidecustom.block.fingerprints

import app.morphe.patcher.Fingerprint

// 5.3.42: Lv11;.a(String;String;String;String;)Lcom/dcinside/app/read/reply/more/BlockState; (static)
// 5.2.7: Lcom/dcinside/app/read/reply/more/BlockState$a;.a(String;String;String;String;)Lcom/dcinside/app/read/reply/more/BlockState;
internal object BlockStateFingerprint : Fingerprint(
    parameters = listOf(
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
    ),
    returnType = "Lcom/dcinside/app/read/reply/more/BlockState;",
    custom = { method, _ -> method.countContainsObjectCalls() >= 3 },
)
