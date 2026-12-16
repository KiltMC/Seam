package xyz.bluspring.seam.modifier.complex

import org.objectweb.asm.Type
import xyz.bluspring.seam.MixinTypes
import xyz.bluspring.seam.analysis.ModifierContext
import xyz.bluspring.seam.modifier.MixinModifier

object RedirectAsMixinExtrasModifier : MixinModifier<RedirectAsMixinExtrasModifier.RedirectData> {
    override fun analyze(context: ModifierContext.Analyzer<RedirectData>) {
        // @Redirect annotations -> @WrapOperation
        context.findMethodsWithAnnotation(MixinTypes.REDIRECT)
            .forEach { methodNode ->

            }
    }

    override fun apply(context: ModifierContext, data: RedirectData) {
        TODO("Not yet implemented")
    }

    @JvmRecord
    data class RedirectData(
        val owner: Type,
        val methodName: String,
        val methodDesc: List<Type>,
        val returnType: Type,
    )
}
