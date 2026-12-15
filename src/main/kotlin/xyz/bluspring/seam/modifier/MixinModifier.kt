package xyz.bluspring.seam.modifier

import xyz.bluspring.seam.analysis.ModifierContext

interface MixinModifier<T : Any> {
    /**
     * Analyzes a class for modifiers to be applied.
     * Do not modify the class at this point.
     */
    fun analyze(context: ModifierContext.Analyzer<T>)

    fun apply(context: ModifierContext, data: T)
}
