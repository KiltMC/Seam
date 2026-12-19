package xyz.bluspring.seam.analysis

object AnnotationSearchFlags {
    const val INCLUDE_VISIBLE = 1 shl 0
    const val INCLUDE_INVISIBLE = 1 shl 1
    const val INCLUDE_RUNTIME = 1 shl 2
    const val INCLUDE_PARAMETERS = 1 shl 3
    const val INCLUDE_LOCALS = 1 shl 4
    const val INCLUDE_RETURN = 1 shl 5

    const val DEFAULT = INCLUDE_VISIBLE or INCLUDE_INVISIBLE or INCLUDE_RUNTIME

    @JvmStatic
    inline fun check(flags: Int, flag: Int): Boolean = (flags and flag) != 0
}
