package xyz.bluspring.seam.modifier

import xyz.bluspring.seam.analysis.ModifierContext

sealed interface MixinModifier {
    fun apply(context: ModifierContext)

    /**
     * Simple modifiers represent mixin modifiers that can run at runtime (e.g. through a Mixin extension), so they are allowed to be changed at any time.
     */
    interface Simple : MixinModifier

    /**
     * Complex modifiers represent mixin modifiers that can only run during the remapping stage, and any updates to occur to these modifiers would require a full new remap.
     */
    interface Complex : MixinModifier {
        /**
         * Represents the version that these modifiers target, intended for the remapper's reference.
         */
        val version: Int
    }
}
