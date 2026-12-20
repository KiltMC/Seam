package xyz.bluspring.seam.analysis

import org.objectweb.asm.Type

@JvmRecord
data class LocalData(val name: String, val type: Type, val index: Int, val isParam: Boolean)
