package xyz.bluspring.seam.analysis

import org.objectweb.asm.Type
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.FieldNode
import org.objectweb.asm.tree.MethodNode
import java.util.function.BiConsumer

interface ModifierContext {
    val mixinClass: ClassNode
    val targetClass: ClassNode

    fun findFieldsWithAnnotation(annotationType: Type, searchFlags: Int = AnnotationSearchFlags.DEFAULT, modifier: BiConsumer<FieldNode, MutableMap<String, Any?>>)
    fun findMethodsWithAnnotation(annotationType: Type, searchFlags: Int = AnnotationSearchFlags.DEFAULT, modifier: BiConsumer<MethodNode, MutableMap<String, Any?>>)

    fun findTargetMethod(method: String): MethodNode? {


        return null
    }
}
