package xyz.bluspring.seam.modifier.simple

import xyz.bluspring.seam.analysis.ModifierContext
import xyz.bluspring.seam.modifier.MixinModifier
import xyz.bluspring.seam.util.MixinHelpers
import xyz.bluspring.seam.util.MixinHelpers.getMixinAtTargets
import xyz.bluspring.seam.util.MixinHelpers.getMixinMethodTargets

object AutoRetargetingModifier : MixinModifier.Simple {
    override fun apply(context: ModifierContext) {
        for (methodNode in context.mixinClass.methods) {
            val methodAnnotations = MixinHelpers.mergeNullableCollections(methodNode.visibleAnnotations, methodNode.invisibleAnnotations)

            for (annotationNode in methodAnnotations) {
                val methodTargets = MixinHelpers.annotationValuesToMap(annotationNode.values).getMixinMethodTargets()
                val atTargets = MixinHelpers.annotationValuesToMap(annotationNode.values).getMixinAtTargets()

                // search for if the method target is valid
                for (methodTarget in methodTargets) {

                }
            }
        }
    }
}
