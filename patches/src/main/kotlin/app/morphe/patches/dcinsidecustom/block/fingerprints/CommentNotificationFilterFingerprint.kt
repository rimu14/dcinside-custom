package app.morphe.patches.dcinsidecustom.block.fingerprints

import app.morphe.patcher.Fingerprint

// 5.3.42: Lcom/dcinside/app/msg/MessagingService;.c(Lcom/google/firebase/messaging/RemoteMessage;)V
// 5.2.7: Lcom/dcinside/app/msg/MessagingService;.L(Ljava/util/Map;)V
// The method name and parameter type changed, so only the class and the two block-check
// calls are used to locate it.
internal object CommentNotificationFilterFingerprint : Fingerprint(
    definingClass = "Lcom/dcinside/app/msg/MessagingService;",
    returnType = "V",
    custom = { method, _ -> method.countBlockCheckCalls() >= 2 },
)
