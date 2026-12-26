package xyz.bluspring.seam.modifier.complex

import org.spongepowered.asm.mixin.injection.struct.MemberInfo
import xyz.bluspring.seam.Seam
import xyz.bluspring.seam.analysis.MixinRetargetContext
import xyz.bluspring.seam.analysis.ModifierContext
import xyz.bluspring.seam.modifier.MixinModifier
import xyz.bluspring.seam.util.MixinHelpers
import xyz.bluspring.seam.util.MixinHelpers.getMixinAtTargets
import xyz.bluspring.seam.util.MixinHelpers.getMixinMethodTargets
import xyz.bluspring.seam.util.MixinHelpers.getMixinSlices

object AutoRetargetingModifier : MixinModifier.Complex {
    override val version: Int
        get() = 1

    override fun apply(context: ModifierContext) {
        for (methodNode in context.mixinClass.methods) {
            val methodAnnotations = MixinHelpers.mergeNullableCollections(methodNode.visibleAnnotations, methodNode.invisibleAnnotations)

            for (annotationNode in methodAnnotations) {
                val annotationValues = MixinHelpers.annotationValuesToMap(annotationNode.values)
                val methodTargets = annotationValues.getMixinMethodTargets()
                val atTargets = annotationValues.getMixinAtTargets()
                val sliceTargets = annotationValues.getMixinSlices()

                // search for if the method target is valid
                for (methodTarget in methodTargets) {
                    val targetMethods = context.findTargetMethods(methodTarget)
                    if (context.tryResolveTargets(targetMethods, atTargets, sliceTargets).isNotEmpty()) {
                        Seam.LOGGER.debug("Skipping retargeting of ${context.mixinClass.name}#${methodNode.name}${methodNode.desc}, as its mixin target already resolved successfully.")
                        continue
                    }

                    for ([targetClass, targetMethod] in targetMethods) {
                        // if we reached this point, the method target does in fact exist, so locate their retargeting positions if necessary.
                        val targetMember = MemberInfo(targetMethod.name, targetClass.name, targetMethod.desc)

                        for (atTarget in atTargets) {
                            val retargetContext = MixinRetargetContext(targetMember, atTarget)

                            for (candidate in retargetContext.retargetCandidates) {
                                val candidateTargets = MixinHelpers.getMixinClassTargets(candidate)

                                // validate these guys because otherwise we're targeting the wrong place.
                                if (candidateTargets.none { type -> context.targetClasses.any { it.name == type.internalName } })
                                    continue

                                // game plan, because otherwise i'm going to forget:
                                // @Inject - should functionally match the target that Kilt's own mixin uses.
                                // anything else - try to find the target from within Kilt's existing mixins.
                            }
                        }
                    }
                }
            }
        }
    }
}
