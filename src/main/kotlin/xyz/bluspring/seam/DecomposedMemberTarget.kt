package xyz.bluspring.seam

import org.objectweb.asm.Type

sealed interface DecomposedMemberTarget {
    val className: String?
    val memberName: String
    val descriptor: String?

    @JvmRecord
    data class Field(
        override val className: String? = null,
        override val memberName: String,
        val type: Type? = null,
    ) : DecomposedMemberTarget {
        override val descriptor: String?
            get() = this.type?.descriptor
    }

    @JvmRecord
    data class Method(
        override val className: String? = null,
        override val memberName: String,
        val paramTypes: List<Type>? = null,
        val returnType: Type? = null,
    ) : DecomposedMemberTarget {
        override val descriptor: String?
            get() = if (this.paramTypes == null || this.returnType == null)
                null
            else
                Type.getMethodDescriptor(this.returnType, *this.paramTypes.toTypedArray())
    }
}
