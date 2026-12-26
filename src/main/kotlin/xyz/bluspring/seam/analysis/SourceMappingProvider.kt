package xyz.bluspring.seam.analysis

import org.spongepowered.asm.mixin.injection.struct.MemberInfo
import java.util.*

interface SourceMappingProvider {
    /**
     * Remaps classes to their original (source) variant. In Minecraft's case, towards Mojmap.
     * Class names must be their internal (slashed) names.
     */
    fun mapClass(className: String): String

    /**
     * Remaps members to their original (source) variant. In Minecraft's case, towards Mojmap.
     * Class names must be their internal (slashed) names.
     */
    fun mapMember(member: MemberInfo): String

    companion object : SourceMappingProvider {
        private val service by lazy { ServiceLoader.load(SourceMappingProvider::class.java) }

        override fun mapClass(className: String): String {
            for (provider in service) {
                val mapped = provider.mapClass(className)
                if (mapped != className)
                    return mapped
            }

            return className
        }

        override fun mapMember(member: MemberInfo): String {
            val originalName = member.name

            for (provider in service) {
                val mapped = provider.mapMember(member)
                if (mapped != originalName)
                    return mapped
            }

            return originalName
        }
    }
}
