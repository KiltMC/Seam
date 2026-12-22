package xyz.bluspring.seam.annotation

import kotlin.reflect.KClass

/**
 * Represents a method that has been modified by Seam, so it becomes very obvious as to what changes
 * have occurred when reading through a Mixin export.
 */
@Target(AnnotationTarget.CLASS, AnnotationTarget.FIELD, AnnotationTarget.FUNCTION, AnnotationTarget.CONSTRUCTOR,
    AnnotationTarget.LOCAL_VARIABLE, AnnotationTarget.PROPERTY, AnnotationTarget.TYPE_PARAMETER, AnnotationTarget.VALUE_PARAMETER)
@Retention(AnnotationRetention.RUNTIME)
annotation class SeamModified(
    val modifier: KClass<*>,
    val changes: String,
)
