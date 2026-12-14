package xyz.bluspring.seam.modifier

import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.MethodNode

interface MixinModifier<T> {
    /**
     *
     */
    fun analyze(mixinOwner: ClassNode, mixinMethod: MethodNode): T?
}
