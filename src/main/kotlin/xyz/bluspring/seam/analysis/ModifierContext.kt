package xyz.bluspring.seam.analysis

import org.objectweb.asm.Type
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.MethodNode

interface ModifierContext {
    val mixinClass: ClassNode
    val targetClass: ClassNode

    fun findMethodsWithAnnotation(annotationType: Type): Collection<MethodNode>

    interface Analyzer<T : Any> : ModifierContext {
        fun attachModifier(methodNode: MethodNode, data: T)
    }
}
