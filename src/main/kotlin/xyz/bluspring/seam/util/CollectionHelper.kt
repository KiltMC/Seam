package xyz.bluspring.seam.util

fun <T> MutableList<T>.insertBefore(before: T, after: T) {
    val index = this.indexOf(before)
    if (index == -1)
        throw IllegalArgumentException("Unknown element $before!")

    this.add(index, after)
}

fun <T> MutableList<T>.insertAfter(before: T, after: T) {
    val index = this.indexOf(before)
    if (index == -1)
        throw IllegalArgumentException("Unknown element $before!")

    this.add(index + 1, after)
}
