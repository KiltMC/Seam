package xyz.bluspring.seam.analysis

@JvmRecord
data class MethodData(
    val name: String,
    val desc: String,
    val signature: String?,
    val mixinAnnotations: Collection<MethodMixinAnnotationData>,
)
