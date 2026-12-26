package xyz.bluspring.seam

import org.objectweb.asm.Type
import org.objectweb.asm.tree.ClassNode
import xyz.bluspring.seam.analysis.ModifierContext
import xyz.bluspring.seam.modifier.CachingMixinModifier
import xyz.bluspring.seam.modifier.MixinModifier
import xyz.bluspring.seam.modifier.complex.AutoRetargetingModifier
import xyz.bluspring.seam.modifier.complex.LocalVariableRedirectorModifier
import xyz.bluspring.seam.modifier.complex.RedirectAsMixinExtrasModifier
import xyz.bluspring.seam.util.MixinHelpers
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
    @JvmField val AUTO_RETARGETING = register(AutoRetargetingModifier)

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

    /**
     * Applies the registered simple mixin modifiers onto the mixin class.
     * @return The modified mixin class node. Currently, this modifies [mixinClass] directly, however this may not be the case in the future! Returns null if no changes have occurred.
     */
    @JvmStatic @JvmOverloads
    fun applySimple(mixinClass: ClassNode, targetClassGetter: (Type) -> ClassNode?, defaultPriority: Int = 1000): ClassNode? {
        return apply(mixinClass, targetClassGetter, defaultPriority, this.simpleModifiers)
    }

    /**
     * Applies the registered complex mixin modifiers onto the mixin class.
     * @return The modified mixin class node. Currently, this modifies [mixinClass] directly, however this may not be the case in the future! Returns null if no changes have occurred.
     */
    @JvmStatic @JvmOverloads
    fun applyComplex(mixinClass: ClassNode, targetClassGetter: (Type) -> ClassNode?, defaultPriority: Int = 1000): ClassNode? {
        return apply(mixinClass, targetClassGetter, defaultPriority, this.complexModifiers)
    }

    private fun apply(mixinClass: ClassNode, targetClassGetter: (Type) -> ClassNode?, defaultPriority: Int = 1000, modifiers: List<MixinModifier>): ClassNode? {
        val mixinAnnotation = MixinHelpers.getMixinAnnotation(mixinClass)
        if (mixinAnnotation == null) {
            Seam.LOGGER.warn("Provided class ${mixinClass.name} is not a mixin class!")
            return mixinClass
        }

        val mixinAnnotationData = MixinHelpers.annotationValuesToMap(mixinAnnotation.values)
        val priority = (mixinAnnotationData["priority"] as? Int) ?: defaultPriority
        val context = object : ModifierContext {
            var modified = false

            override val mixinClass: ClassNode = mixinClass
            override val targetClasses: Collection<ClassNode> = MixinHelpers.getMixinClassTargets(mixinClass, mixinAnnotation, mixinAnnotationData)
                .mapNotNull { targetClassGetter(it) }
            override var mixinPriority: Int = priority

            override fun locateClass(type: Type): ClassNode? = targetClassGetter(type)

            override fun setModified() {
                this.modified = true
            }
        }

        // run the modifiers in the order we have them registered.
        val startTime = System.nanoTime()

        Seam.LOGGER.debug("Applying ${if (modifiers == this.complexModifiers) "complex" else "simple"} modifiers to mixin class ${mixinClass.name}...")

        for (modifier in modifiers) {
            val time = System.nanoTime()
            Seam.LOGGER.debug("Applying modifier ${modifier.javaClass.name} to mixin class ${mixinClass.name}...")
            modifier.apply(context)
            Seam.LOGGER.debug("Applied modifier ${modifier.javaClass.name} to mixin class ${mixinClass.name}. (took: ${(System.nanoTime() - time) / 1e6} ms)")
        }

        if (context.modified)
            Seam.LOGGER.debug("Applied modifiers to mixin class ${mixinClass.name}. (took: ${(System.nanoTime() - startTime) / 1e6} ms)")
        else {
            Seam.LOGGER.debug("No modifiers seem to have applied to mixin class ${mixinClass.name}... (took: ${(System.nanoTime() - startTime) / 1e6} ms)")
            return null
        }

        // adjust priorities if it was modified.
        if (context.mixinPriority != priority) {
            val modified = mixinAnnotationData.toMutableMap()
            modified["priority"] = context.mixinPriority
            mixinAnnotation.values = MixinHelpers.mapToAnnotationValues(modified)
        }

        return mixinClass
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
