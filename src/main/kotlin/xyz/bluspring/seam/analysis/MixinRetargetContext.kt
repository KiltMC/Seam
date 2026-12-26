package xyz.bluspring.seam.analysis

import com.google.common.cache.CacheBuilder
import org.objectweb.asm.ClassReader
import org.objectweb.asm.tree.ClassNode
import org.spongepowered.asm.mixin.injection.struct.MemberInfo
import xyz.bluspring.seam.Seam
import xyz.bluspring.seam.analysis.annotation.AtData
import xyz.bluspring.seam.util.MixinHelpers
import kotlin.time.Duration.Companion.minutes
import kotlin.time.toJavaDuration

@JvmRecord
data class MixinRetargetContext(
    val targetMethod: MemberInfo,
    val atTarget: AtData,
    val retargetCandidates: MutableCollection<ClassNode> = mutableSetOf(),
) {
    fun addRetargetCandidate(className: String) {
        // need to borrow this guy's class resources
        val caller = walker.callerClass
        val classResource = caller.getResource("/${className.replace(".", "/")}.class")

        if (classResource != null) {
            val classNode = classNodeCache.get(className) {
                val classReader = classResource.openStream().use { ClassReader(it) }
                val classNode = ClassNode()
                classReader.accept(classNode, ClassReader.EXPAND_FRAMES)

                classNode
            }

            if (MixinHelpers.getMixinClassTargets(classNode).isEmpty()) {
                Seam.LOGGER.warn("Provided retarget candidate class ${classNode.name} is not a mixin class, skipping.")
                return
            }

            this.retargetCandidates.add(classNode)
        } else {
            Seam.LOGGER.warn("Could not locate retarget candidate class $className (called from ${caller.name})")
        }
    }

    companion object {
        private val walker = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE)
        private val classNodeCache = CacheBuilder.newBuilder()
            .expireAfterAccess(15.minutes.toJavaDuration())
            .concurrencyLevel(4)
            .weakValues()
            .build<String, ClassNode>()
    }
}
