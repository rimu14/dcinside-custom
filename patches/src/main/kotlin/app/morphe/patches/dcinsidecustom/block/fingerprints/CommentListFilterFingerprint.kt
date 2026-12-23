package app.morphe.patches.dcinsidecustom.block.fingerprints

import app.morphe.patcher.Fingerprint

// 5.3.42: Lx11;.a(Luv9;)Z (comment list filter)
// 5.2.7: Lcom/dcinside/app/settings/block/d;.c(Lcom/dcinside/app/response/j;)Z
//
// The same DTO class also has b(Lcom/dcinside/app/response/PostItem;)Z for post lists.
// The comment filter is the single-argument Z-returning method that is not the post-list
// filter and delegates to the same class's block-values filter method.
internal object CommentListFilterFingerprint : Fingerprint(
    parameters = listOf("L"),
    returnType = "Z",
    custom = { method, _ ->
        val parameterType = method.parameterTypes.singleOrNull()?.toString()
        parameterType != null &&
            parameterType != POST_ITEM_CLASS &&
            method.countMethodReferences { reference ->
                reference.definingClass == method.definingClass && reference.isBlockValuesFilterCall()
            } >= 1
    },
)
