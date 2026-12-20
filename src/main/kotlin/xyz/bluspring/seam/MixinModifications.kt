package xyz.bluspring.seam

import xyz.bluspring.seam.modifier.CachingMixinModifier
import xyz.bluspring.seam.modifier.MixinModifier
import xyz.bluspring.seam.modifier.complex.LocalVariableRedirectorModifier
import xyz.bluspring.seam.modifier.complex.RedirectAsMixinExtrasModifier
import xyz.bluspring.seam.util.insertAfter
import xyz.bluspring.seam.util.insertBefore

object MixinModifications {
    @JvmStatic
    val simpleModifiers: List<MixinModifier.Simple>
        field = mutableListOf()

    @JvmStatic
    val complexModifiers: List<MixinModifier.Complex>
        field = mutableListOf()

    @JvmField val REDIRECT_AS_MIXIN_EXTRAS = register(RedirectAsMixinExtrasModifier)
    @JvmField val LOCAL_VARIABLE_REDIRECTOR = register(LocalVariableRedirectorModifier)

    @JvmStatic
    fun <T : MixinModifier> registerBefore(before: MixinModifier, modifier: T): T {
        when (modifier) {
            is MixinModifier.Simple if before is MixinModifier.Simple -> this.simpleModifiers.insertBefore(before, modifier)
            is MixinModifier.Complex if before is MixinModifier.Complex -> this.complexModifiers.insertBefore(before, modifier)

            else -> throw IllegalArgumentException("Mismatching modifier types between $before and $modifier!")
        }

        return modifier
    }

    @JvmStatic
    fun <T : MixinModifier> register(modifier: T): T {
        when (modifier) {
            is MixinModifier.Simple -> this.simpleModifiers.add(modifier)
            is MixinModifier.Complex -> this.complexModifiers.add(modifier)
        }

        return modifier
    }

    @JvmStatic
    fun disable(modifier: MixinModifier) {
        when (modifier) {
            is MixinModifier.Simple -> this.simpleModifiers.remove(modifier)
            is MixinModifier.Complex -> this.complexModifiers.remove(modifier)
        }

        Seam.LOGGER.info("Modifier $modifier is now disabled.")
    }

    @JvmStatic
    fun <T : MixinModifier> registerAfter(after: MixinModifier, modifier: T): T {
        when (modifier) {
            is MixinModifier.Simple if after is MixinModifier.Simple -> this.simpleModifiers.insertAfter(after, modifier)
            is MixinModifier.Complex if after is MixinModifier.Complex -> this.complexModifiers.insertAfter(after, modifier)

            else -> throw IllegalArgumentException("Mismatching modifier types between $after and $modifier!")
        }

        return modifier
    }
    
    @JvmStatic
    fun clearCaches() {
        for (modifier in this.simpleModifiers) {
            if (modifier is CachingMixinModifier)
                modifier.clearCache()
        }

        for (modifier in this.complexModifiers) {
            if (modifier is CachingMixinModifier)
                modifier.clearCache()
        }
    }
}
