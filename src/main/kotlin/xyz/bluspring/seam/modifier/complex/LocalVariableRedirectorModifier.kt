package xyz.bluspring.seam.modifier.complex

import org.objectweb.asm.Type
import xyz.bluspring.seam.MixinTypes
import xyz.bluspring.seam.analysis.ModifierContext
import xyz.bluspring.seam.modifier.MixinModifier

object LocalVariableRedirectorModifier : MixinModifier.Complex {
    override val version = 1

    override fun apply(context: ModifierContext) {
        context.findMethodsWithAnnotation(MixinTypes.MODIFY_VARIABLE) { methodNode, annotationData ->
            val returnType = Type.getReturnType(methodNode.desc)

            if (annotationData.contains("name")) {

            }
        }
    }

    sealed interface LocalInfo {
        val type: Type

        // For name annotations
        @JvmRecord
        data class NamedLocal(override val type: Type, val name: String) : LocalInfo

        // For index annotations
        @JvmRecord
        data class IndexedLocal(override val type: Type, val index: Int) : LocalInfo
    }

    sealed interface LocalVariableData {
        @JvmRecord data class InjectorData(val locals: List<LocalInfo>)
        @JvmRecord data class ModifyVariableData(val info: LocalInfo)
    }
}
