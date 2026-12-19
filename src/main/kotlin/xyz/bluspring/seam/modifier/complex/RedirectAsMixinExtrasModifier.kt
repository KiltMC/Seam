package xyz.bluspring.seam.modifier.complex

import org.objectweb.asm.Type
import xyz.bluspring.seam.MixinTypes
import xyz.bluspring.seam.analysis.ModifierContext
import xyz.bluspring.seam.modifier.MixinModifier

object RedirectAsMixinExtrasModifier : MixinModifier.Complex {
    override val version: Int = 1

    override fun apply(context: ModifierContext) {
        // @Redirect annotations -> @WrapOperation
        context.findMethodsWithAnnotation(MixinTypes.REDIRECT) { methodNode, annotation ->

        }
    }

    @JvmRecord
    data class RedirectData(
        val owner: Type,
        val methodName: String,
        val methodDesc: List<Type>,
        val returnType: Type,
    )
}
