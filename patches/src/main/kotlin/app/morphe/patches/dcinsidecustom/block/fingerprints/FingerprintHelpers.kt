package app.morphe.patches.dcinsidecustom.block.fingerprints

import app.morphe.patcher.util.getReference
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.Instruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val STRING = "Ljava/lang/String;"
private val CHAR_SEQUENCES = setOf("Ljava/lang/CharSequence;", STRING)

internal const val POST_ITEM_CLASS = "Lcom/dcinside/app/response/PostItem;"

internal fun MethodReference.isContainsObjectCall(): Boolean {
    if (name != "contains" || returnType != "Z") return false
    val parameters = parameterTypes.map { it.toString() }
    return parameters.size == 1 && parameters[0] == "Ljava/lang/Object;"
}

internal fun MethodReference.isWordContainsCall(): Boolean {
    if (returnType != "Z") return false
    val parameters = parameterTypes.map { it.toString() }
    return when (parameters.size) {
        // 5.3.42: Kotlin StringsKt.contains(CharSequence, CharSequence, boolean)
        3 -> parameters[0] in CHAR_SEQUENCES &&
            parameters[1] in CHAR_SEQUENCES &&
            parameters[2] == "Z"
        // 5.2.7: synthetic default-argument bridge (CharSequence, CharSequence, Z, I, Object)
        5 -> parameters[0] in CHAR_SEQUENCES &&
            parameters[1] in CHAR_SEQUENCES &&
            parameters[2] == "Z" &&
            parameters[3] == "I" &&
            parameters[4] == "Ljava/lang/Object;"
        else -> false
    }
}

internal fun MethodReference.isBlockCheckCall(): Boolean {
    if (returnType != "Z") return false
    val parameters = parameterTypes.map { it.toString() }
    return parameters.size == 5 &&
        parameters[0].startsWith("L") &&
        parameters[1] == STRING &&
        parameters[2] == STRING &&
        parameters[3] == STRING &&
        parameters[4] == STRING
}

internal fun MethodReference.isBlockValuesFilterCall(): Boolean {
    if (returnType != "Z") return false
    val parameters = parameterTypes.map { it.toString() }
    if (parameters == listOf("Z", STRING, STRING, STRING, STRING, STRING)) return true

    // Legacy synthetic default-argument bridge:
    // (BlockValuesDTO, Z, String, String, String, String, String, I, Object)Z
    return parameters.size == 9 &&
        parameters[0].startsWith("L") &&
        parameters[1] == "Z" &&
        parameters.subList(2, 7).all { it == STRING } &&
        parameters[7] == "I" &&
        parameters[8] == "Ljava/lang/Object;"
}

internal fun Instruction.isStaticInvoke(): Boolean =
    opcode == Opcode.INVOKE_STATIC || opcode == Opcode.INVOKE_STATIC_RANGE

internal fun Method.methodReferences(): Sequence<MethodReference> {
    val instructions = implementation?.instructions ?: return emptySequence()
    return instructions.asSequence().mapNotNull { it.getReference<MethodReference>() }
}

internal fun Method.countMethodReferences(predicate: (MethodReference) -> Boolean): Int =
    methodReferences().count(predicate)

internal fun Method.countContainsObjectCalls(): Int =
    countMethodReferences { it.isContainsObjectCall() }

internal fun Method.countWordContainsCalls(): Int =
    countMethodReferences { it.isWordContainsCall() }

internal fun Method.countBlockCheckCalls(): Int {
    val instructions = implementation?.instructions ?: return 0
    return instructions.count { instruction ->
        instruction.isStaticInvoke() &&
            instruction.getReference<MethodReference>()?.isBlockCheckCall() == true
    }
}
