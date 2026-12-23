package xyz.bluspring.seam.util

import com.google.common.cache.CacheBuilder
import org.objectweb.asm.Type
import org.objectweb.asm.tree.ClassNode
import java.util.*
import kotlin.time.Duration.Companion.minutes
import kotlin.time.toJavaDuration

class CachingTargetClassGetter(private val getter: (Type) -> ClassNode?) {
    private val classNodeCache = CacheBuilder.newBuilder()
        .concurrencyLevel(4)
        .maximumSize(5000)
        .weakValues()
        .expireAfterAccess(1.minutes.toJavaDuration())
        .build<Type, Optional<ClassNode>>()

    fun getClassNode(type: Type): ClassNode? {
        return this.classNodeCache.get(type) {
            Optional.ofNullable(getter(type))
        }.orElse(null)
    }

    fun clearCaches() {
        classNodeCache.invalidateAll()
    }
}
