package xyz.bluspring.seam.util

import org.objectweb.asm.tree.AnnotationNode
import kotlin.reflect.KProperty

interface AnnotationSerializable {
    fun asAnnotationNode(): AnnotationNode
}

internal fun <T> T.createAnnotationValues(default: T, vararg properties: KProperty<Any>): Map<String, Any> {
    return properties.associate {
        val value = it.getter.call(this)
        val defaultValue = it.getter.call(default)

        var finalData = if (value == defaultValue)
            defaultValue
        else
            value

        if (finalData is AnnotationSerializable)
            finalData = finalData.asAnnotationNode()

        if (finalData is List<*>) {
            finalData = finalData.map { a ->
                if (a is AnnotationSerializable)
                    a.asAnnotationNode()
                else a
            }
        }

        it.name to finalData
    }
}
