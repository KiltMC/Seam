package xyz.bluspring.seam.modifier.complex

import com.google.common.cache.CacheBuilder
import org.objectweb.asm.Type
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.LocalVariableNode
import org.objectweb.asm.tree.MethodNode
import org.spongepowered.asm.mixin.FabricUtil
import org.spongepowered.asm.util.Locals
import xyz.bluspring.seam.analysis.LocalData
import xyz.bluspring.seam.analysis.LocalVariableDataProvider
import xyz.bluspring.seam.analysis.ModifierContext
import xyz.bluspring.seam.modifier.CachingMixinModifier
import xyz.bluspring.seam.modifier.MixinModifier
import xyz.bluspring.seam.util.MixinHelpers.getMixinAtTargets
import xyz.bluspring.seam.util.MixinHelpers.getMixinMethodTargets
import xyz.bluspring.seam.util.MixinHelpers.getMixinSlices
import xyz.bluspring.seam.util.MixinTypes
import java.lang.reflect.Modifier
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.fetchAndIncrement
import kotlin.time.Duration.Companion.minutes
import kotlin.time.toJavaDuration

object LocalVariableRedirectorModifier : MixinModifier.Complex, CachingMixinModifier {
    private val localNamesCache = CacheBuilder.newBuilder()
        .concurrencyLevel(4)
        .weakKeys()
        .expireAfterAccess(5.minutes.toJavaDuration())
        .build<String, List<LocalData>>()

    override val version = 1

    override fun apply(context: ModifierContext) {
        context.findMethodsWithAnnotation(MixinTypes.MODIFY_VARIABLE) { methodNode, annotationData ->
            // no point doing all of this for no reason.
            if (!annotationData.contains("name") && !annotationData.contains("index"))
                return@findMethodsWithAnnotation

            val returnType = Type.getReturnType(methodNode.desc)
            val methodTargets = annotationData.getMixinMethodTargets()
            val atTargets = annotationData.getMixinAtTargets()
            val slices = annotationData.getMixinSlices()

            val allVisibleLocals = mutableListOf<Array<LocalVariableNode>>()
            val commonMatchingLocals = allVisibleLocals.map { it.filter { b -> b.desc == returnType.descriptor } }

            val classAndMethodPairs = mutableSetOf<Pair<ClassNode, MethodNode>>()

            for (methodTargetName in methodTargets) {
                for ([pair, targetedNodes] in context.tryResolveTargets(methodTargetName, atTargets, slices)) {
                    val [classNode, methodNode] = pair

                    for (insnNode in targetedNodes) {
                        // TODO: if this doesn't work out, copy whatever the hell I did the other day. it's in my IntelliJ stash so good luck to anyone else that touches this code.
                        val localsAt = Locals.getLocalsAt(classNode, methodNode, insnNode, FabricUtil.COMPATIBILITY_LATEST)
                        allVisibleLocals.add(localsAt)
                    }

                    classAndMethodPairs.add(pair)
                }
            }

            // unfortunately, we couldn't find shit! let's just not pass through.
            if (allVisibleLocals.isEmpty())
                return@findMethodsWithAnnotation

            var assumedLocalName: String? = annotationData["name"] as? String

            // ever wanted to run on pure guesswork? well!
            if (annotationData.contains("index") && assumedLocalName == null) {
                val index = annotationData["index"] as Int
                for ([classNode, methodNode] in classAndMethodPairs) {
                     val originalLocal = LocalVariableDataProvider.query(classNode.name, methodNode.name, methodNode.desc, index)

                    if (originalLocal != null) {
                        assumedLocalName = originalLocal.name

                        // let's just pray this doesn't cause problems later on...
                        break
                    } else {
                        // everything has gone horribly wrong and now we should just hope we can find it.
                        val locals = getOrCreateLocals(classNode, methodNode)

                        val local = locals.firstOrNull { it.index == index && it.type == returnType }

                        // holy shit we found it, let's try to make this significantly less brittle immediately.
                        if (local != null) {
                            var currentOrdinal = 0


                        }
                    }
                }
            }

            if (assumedLocalName != null) {
                for ([classNode, methodNode] in classAndMethodPairs) {
                    val locals = getOrCreateLocals(classNode, methodNode)


                }
            }
        }
    }

    @OptIn(ExperimentalAtomicApi::class)
    private fun getOrCreateLocals(classNode: ClassNode, methodNode: MethodNode): List<LocalData> {
        return this.localNamesCache.get("${classNode.name}#${methodNode.name}${methodNode.desc}") {
            val localVars = mutableListOf<LocalData>()
            val funnyLocalCounts = mutableMapOf<String, AtomicInt>()
            val params = Type.getArgumentTypes(methodNode.desc)

            for (localVar in methodNode.localVariables.sortedBy { it.index }) {
                val type = Type.getType(localVar.desc)
                var localName = localVar.name

                if (localName.startsWith("$$") && localName.removePrefix("$$").toIntOrNull() != null) {
                    val funnyOrdinal = funnyLocalCounts.computeIfAbsent(localVar.desc) { AtomicInt(0) }.fetchAndIncrement()

                    // follow the same formatting that Neo follows
                    localName = if (type.sort == Type.OBJECT) {
                        type.className.split(".").last().lowercase()
                    } else {
                        type.descriptor.lowercase()
                    }

                    if (funnyOrdinal > 0)
                        localName = "$localName$funnyOrdinal"
                }

                if (localVars.any { it.name == localName }) {
                    continue
                }

                val offset = if (Modifier.isStatic(methodNode.access)) 0 else 1

                if (offset == 1 && localVar.index == 0 && localName == "this")
                    continue

                val isParam = params.lastIndex >= (localVar.index - offset)

                localVars.add(LocalData(localName, type, localVar.index, isParam))
            }

            localVars
        }
    }

    override fun clearCache() {
        this.localNamesCache.invalidateAll()
    }
}
