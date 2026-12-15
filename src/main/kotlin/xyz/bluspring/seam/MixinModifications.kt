package xyz.bluspring.seam

import xyz.bluspring.seam.modifier.complex.RedirectAsMixinExtrasModifier

object MixinModifications {
    @JvmField val REDIRECT_AS_WRAP_OPERATION = register(RedirectAsMixinExtrasModifier)
}
