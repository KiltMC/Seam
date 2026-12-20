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
}
