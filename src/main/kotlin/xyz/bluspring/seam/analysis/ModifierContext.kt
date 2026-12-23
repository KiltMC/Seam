package xyz.bluspring.seam.analysis

import org.objectweb.asm.Opcodes
import org.objectweb.asm.Type
import org.objectweb.asm.tree.*
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Constant
import org.spongepowered.asm.mixin.injection.InjectionPoint
import org.spongepowered.asm.mixin.injection.selectors.MatchResult
import org.spongepowered.asm.mixin.injection.struct.MemberInfo
import org.spongepowered.asm.util.Bytecode
import org.spongepowered.asm.util.Constants
import xyz.bluspring.seam.Seam
import xyz.bluspring.seam.analysis.annotation.AtData
import xyz.bluspring.seam.analysis.annotation.SliceData
import xyz.bluspring.seam.util.MixinHelpers
import xyz.bluspring.seam.util.MixinTypes
import java.util.function.BiConsumer

interface ModifierContext {
    val mixinClass: ClassNode
    val targetClasses: Collection<ClassNode>
    var mixinPriority: Int

    fun locateClass(type: Type): ClassNode?
    fun setModified()

    fun findFieldsWithAnnotation(annotationType: Type, searchFlags: Int = AnnotationSearchFlags.DEFAULT, modifier: BiConsumer<FieldNode, MutableMap<String, Any>>) {
        for (fieldNode in this.mixinClass.fields.toList()) {
            // ignore Seam-added fields
            if (fieldNode.visibleAnnotations?.any { it.desc == MixinTypes.SEAM_ADDED.descriptor } == true)
                continue

            fun modifyAnnotations(annotationNodes: List<AnnotationNode>?) {
                if (annotationNodes != null) {
                    MixinHelpers.nestedModifyAnnotations(annotationNodes) { annotationNode ->
                        val currentType = Type.getType(annotationNode.desc)
                        if (currentType == annotationType) {
                            val original = MixinHelpers.annotationValuesToMap(annotationNode.values)
                            val originalHash = original.hashCode()
                            val modifiable = original.toMutableMap()

                            modifier.accept(fieldNode, modifiable)

                            if (originalHash != modifiable.hashCode()) {
                                annotationNode.values = MixinHelpers.mapToAnnotationValues(modifiable)
                            }
                        }
                    }
                }
            }

            val includeVisible = AnnotationSearchFlags.check(searchFlags, AnnotationSearchFlags.INCLUDE_VISIBLE)
            val includeInvisible = AnnotationSearchFlags.check(searchFlags, AnnotationSearchFlags.INCLUDE_INVISIBLE)

            if (AnnotationSearchFlags.check(searchFlags, AnnotationSearchFlags.INCLUDE_RUNTIME)) {
                if (includeVisible) modifyAnnotations(fieldNode.visibleAnnotations)
                if (includeInvisible) modifyAnnotations(fieldNode.invisibleAnnotations)
            }

            if (AnnotationSearchFlags.check(searchFlags, AnnotationSearchFlags.INCLUDE_RETURN)) {
                if (includeVisible) modifyAnnotations(fieldNode.visibleTypeAnnotations)
                if (includeInvisible) modifyAnnotations(fieldNode.invisibleTypeAnnotations)
            }
        }
    }

    fun findMethodsWithAnnotation(annotationType: Type, searchFlags: Int = AnnotationSearchFlags.DEFAULT, modifier: BiConsumer<MethodNode, MutableMap<String, Any>>) {
        for (methodNode in this.mixinClass.methods.toList()) {
            // ignore Seam-added methods
            if (methodNode.visibleAnnotations?.any { it.desc == MixinTypes.SEAM_ADDED.descriptor } == true)
                continue

            fun modifyAnnotations(annotationNodes: List<AnnotationNode>?) {
                if (annotationNodes != null) {
                    MixinHelpers.nestedModifyAnnotations(annotationNodes) { annotationNode ->
                        val currentType = Type.getType(annotationNode.desc)
                        if (currentType == annotationType) {
                            val original = MixinHelpers.annotationValuesToMap(annotationNode.values)
                            val originalHash = original.hashCode()
                            val modifiable = original.toMutableMap()

                            modifier.accept(methodNode, modifiable)

                            if (originalHash != modifiable.hashCode()) {
                                annotationNode.values = MixinHelpers.mapToAnnotationValues(modifiable)
                            }
                        }
                    }
                }
            }

            val includeVisible = AnnotationSearchFlags.check(searchFlags, AnnotationSearchFlags.INCLUDE_VISIBLE)
            val includeInvisible = AnnotationSearchFlags.check(searchFlags, AnnotationSearchFlags.INCLUDE_INVISIBLE)

            if (AnnotationSearchFlags.check(searchFlags, AnnotationSearchFlags.INCLUDE_RUNTIME)) {
                if (includeVisible) modifyAnnotations(methodNode.visibleAnnotations)
                if (includeInvisible) modifyAnnotations(methodNode.invisibleAnnotations)
            }

            if (AnnotationSearchFlags.check(searchFlags, AnnotationSearchFlags.INCLUDE_LOCALS)) {
                if (includeVisible) modifyAnnotations(methodNode.visibleLocalVariableAnnotations)
                if (includeInvisible) modifyAnnotations(methodNode.invisibleLocalVariableAnnotations)
            }

            if (AnnotationSearchFlags.check(searchFlags, AnnotationSearchFlags.INCLUDE_PARAMETERS)) {
                if (includeVisible) methodNode.visibleParameterAnnotations.forEach { modifyAnnotations(it) }
                if (includeInvisible) methodNode.invisibleParameterAnnotations.forEach { modifyAnnotations(it) }
            }

            if (AnnotationSearchFlags.check(searchFlags, AnnotationSearchFlags.INCLUDE_RETURN)) {
                if (includeVisible) modifyAnnotations(methodNode.visibleTypeAnnotations)
                if (includeInvisible) modifyAnnotations(methodNode.invisibleTypeAnnotations)
            }
        }
    }

    fun tryResolveTargets(methodTarget: String, atTargets: Collection<AtData>, slice: Collection<SliceData> = emptyList()): Map<Pair<ClassNode, MethodNode>, Collection<AbstractInsnNode>> {
        return this.tryResolveTargets(this.findTargetMethods(methodTarget), atTargets, slice)
    }

    // btw, it's not our job to yell when a target can't be found. that's a future us problem.
    // We can however just warn.
    fun tryResolveTargets(targetMethods: Collection<Pair<ClassNode, MethodNode>>, atTargets: Collection<AtData>, slice: Collection<SliceData> = emptyList()): Map<Pair<ClassNode, MethodNode>, Collection<AbstractInsnNode>> {
        val targetMap = mutableMapOf<Pair<ClassNode, MethodNode>, MutableList<AbstractInsnNode>>()

        for (pair in targetMethods) {
            val [classNode, methodNode] = pair

            val sliceTargets = slice.mapNotNull {
                val context = resolveSliceContext(methodNode, it) ?: return@mapNotNull null
                it.id to context
            }.associate { it }

            for (at in atTargets) {
                val slice = sliceTargets[at.slice]

                if (slice == null) {
                    Seam.LOGGER.warn("Could not resolve slice \"${at.slice}\" in ${this.mixinClass.name}!")
                    continue
                }

                val targets = this.findMatchingInsns(slice, at)
                if (targets.isNotEmpty()) {
                    targetMap.computeIfAbsent(pair) { mutableListOf() }
                        .addAll(targets)
                }
            }
        }

        return targetMap
    }

    // TODO: handle @Desc
    /**
     * Essentially... this is a big reimplementation of being able to get every single mixin [At] target.
     */
    fun findMatchingInsns(insnList: Iterable<AbstractInsnNode>, at: AtData, defaultSpecifier: InjectionPoint.Specifier = InjectionPoint.Specifier.ALL): Collection<AbstractInsnNode> {
        val targetInfo by lazy {
            MemberInfo.parse(at.target, null)
        }

        val returnType by lazy {
            Type.getReturnType(targetInfo.desc)
        }

        val insns by lazy {
            mutableListOf<AbstractInsnNode>()
        }

        val candidates by lazy {
            mutableListOf<AbstractInsnNode>()
        }

        val args by lazy {
            at.args.associate {
                val split = it.trim().split("=")
                split[0].trim() to split[1].trim()
            }
        }

        // :conc: (ref: BeforeConstant in Mixin)
        val checkNull = args["nullValue"]?.toBooleanStrictOrNull() ?: false
        val intValue = args["intValue"]?.toIntOrNull()
        val floatValue = args["floatValue"]?.toFloatOrNull()
        val longValue = args["longValue"]?.toLongOrNull()
        val doubleValue = args["doubleValue"]?.toDoubleOrNull()
        val stringValue = args["stringValue"]
        val classValue = args["classValue"]?.let { Type.getObjectType(it.replace('.', '/')) }

        val strConditions = args["expandZeroConditions"]?.lowercase() ?: ""
        val conditions = Constant.Condition.entries.filter { strConditions.contains(it.name.lowercase()) }
        val expandOpcodes by lazy {
            val opcodes = mutableSetOf<Int>()
            for (condition in conditions) {
                val actual = condition.equivalentCondition
                for (opcode in actual.opcodes) {
                    opcodes.add(opcode)
                }
            }

            opcodes.toTypedArray()
        }

        var ordinal = 0
        var lastOpcode = 0

        for (insnNode in insnList) {
            when (at.injectionPoint) {
                "INVOKE", "INVOKE_ASSIGN", "INVOKE_STRING", "FIELD" -> {
                    if (((at.injectionPoint == "INVOKE" || at.injectionPoint == "INVOKE_ASSIGN" || at.injectionPoint == "INVOKE_STRING") && insnNode is MethodInsnNode)
                        || (at.injectionPoint == "FIELD" && insnNode is FieldInsnNode)
                    ) {
                        val nodeInfo = MemberInfo(insnNode)

                        if (targetInfo.matches(nodeInfo.owner, nodeInfo.name, nodeInfo.desc).isExactMatch) {
                            // Skip time
                            if (at.opcode != -1 && insnNode.opcode != at.opcode)
                                continue

                            if (at.ordinal == -1 || at.ordinal == ordinal) {
                                insns.add(insnNode)
                            }

                            ordinal++
                        }
                    }
                }

                "HEAD" -> {
                    // by all means, this should just return at the very start. if for some reason it does not,
                    // someone fucked up.
                    return listOf(insnNode)
                }

                "TAIL", "RETURN" -> {
                    if (insnNode is InsnNode && (insnNode.opcode == Opcodes.RETURN || insnNode.opcode == Opcodes.ARETURN || insnNode.opcode == Opcodes.DRETURN
                        || insnNode.opcode == Opcodes.FRETURN || insnNode.opcode == Opcodes.IRETURN || insnNode.opcode == Opcodes.LRETURN)
                    ) {
                        if (at.ordinal == -1 || at.ordinal == ordinal) {
                            insns.add(insnNode)
                        }

                        ordinal++
                    }
                }

                "JUMP" -> {
                    if (insnNode is JumpInsnNode) {
                        // Skip time
                        if (at.opcode != -1 && insnNode.opcode != at.opcode)
                            continue

                        if (at.ordinal == -1 || at.ordinal == ordinal) {
                            insns.add(insnNode)
                        }

                        ordinal++
                    }
                }

                "NEW" -> {
                    if (insnNode is TypeInsnNode && insnNode.opcode == Opcodes.NEW) {
                        val type = Type.getObjectType(insnNode.desc)
                        if (type == returnType) {
                            if (at.ordinal == -1 || at.ordinal == ordinal) {
                                candidates.add(insnNode)
                            }

                            ordinal++
                        }
                    }
                }

                "CONSTANT" -> {
                    val matchesInsn = run {
                        if (expandOpcodes.isNotEmpty()) {
                            // conditionals
                            for (opcode in expandOpcodes) {
                                if (insnNode.opcode == opcode) {
                                    if (lastOpcode == Opcodes.LCMP || lastOpcode == Opcodes.FCMPL || lastOpcode == Opcodes.FCMPG || lastOpcode == Opcodes.DCMPL || lastOpcode == Opcodes.DCMPG) {
                                        return@run false
                                    }

                                    return@run true
                                }
                            }

                            if (intValue != null && intValue == 0 && Bytecode.isConstant(insnNode)) {
                                val value = Bytecode.getConstant(insnNode)
                                return@run value is Int && value == 0
                            }

                            false
                        } else {
                            // constants
                            if (!Bytecode.isConstant(insnNode))
                                return@run false

                            return@run when (val value = Bytecode.getConstant(insnNode)) {
                                Type.VOID_TYPE -> checkNull //|| Constants.OBJECT_DESC == matchByType
                                is Int -> value == intValue
                                is Float -> value == floatValue
                                is Long -> value == longValue
                                is Double -> value == doubleValue
                                is String -> value == stringValue
                                is Type -> value == classValue

                                else -> false
                            }
                        }
                    }

                    if (matchesInsn) {
                        if (at.ordinal == -1 || at.ordinal == ordinal) {
                            insns.add(insnNode)
                        }

                        ordinal++
                    }

                    if (insnNode !is LabelNode && insnNode !is FrameNode)
                        lastOpcode = insnNode.opcode
                }
            }
        }

        // need to look for the init and figure out if we're correct.
        if (at.injectionPoint == "NEW" && at.target.contains("(")) {
            for (insnNode in candidates) {
                if (insnNode is TypeInsnNode && findInitNodeFor(insnList, insnNode, at.target.replaceAfter(")", "").replaceBefore("(", "")) != null)
                    insns.add(insnNode)
            }
        }

        if (at.injectionPoint == "TAIL")
            return listOf(insns.last())

        if (insns.isEmpty())
            return emptyList()

        val specifier = if (at.specifier != InjectionPoint.Specifier.DEFAULT)
            at.specifier
        else defaultSpecifier

        return when (specifier) {
            InjectionPoint.Specifier.ALL -> insns
            InjectionPoint.Specifier.FIRST -> listOf(insns.first())
            InjectionPoint.Specifier.LAST -> listOf(insns.last())
            InjectionPoint.Specifier.ONE -> {
                if (insns.size > 1)
                    emptyList()
                else
                    insns
            }
            InjectionPoint.Specifier.DEFAULT -> throw IllegalStateException()
        }
    }

    // copy of BeforeNew.findInitNodeFor
    private fun findInitNodeFor(insns: Iterable<AbstractInsnNode>, newNode: TypeInsnNode, desc: String?): MethodInsnNode? {
        val indexOf = insns.indexOf(newNode)
        var depth = 0

        insns.forEachIndexed { index, insn ->
            if (index < indexOf)
                return@forEachIndexed

            if (insn is MethodInsnNode && insn.opcode == Opcodes.INVOKESPECIAL) {
                if (Constants.CTOR == insn.name && --depth == 0)
                    return if (insn.owner == newNode.desc && (desc == null || insn.desc == desc))
                        insn
                    else null
            } else if (insn is TypeInsnNode && insn.opcode == Opcodes.NEW)
                depth++
        }

        return null
    }

    fun resolveSliceContext(methodNode: MethodNode, slice: SliceData): Collection<AbstractInsnNode>? {
        val insns = methodNode.instructions.toList()
        val from = this.findMatchingInsns(insns, slice.from, InjectionPoint.Specifier.FIRST).firstOrNull()
            ?: return null
        val to = this.findMatchingInsns(insns, slice.to, InjectionPoint.Specifier.FIRST).firstOrNull()
            ?: return null

        val insnList = mutableListOf<AbstractInsnNode>()
        var isInSlice = false

        for (insnNode in methodNode.instructions) {
            if (insnNode == from)
                isInSlice = true

            if (isInSlice)
                insnList.add(insnNode)

            if (insnNode == to)
                isInSlice = false
        }

        // We assume the slice wasn't closed, so it's unresolved.
        if (isInSlice)
            return null

        return insnList
    }

    fun findTargetMethods(methodTarget: String): Collection<Pair<ClassNode, MethodNode>> {
        // usually dynamic targets. we don't need dynamic targets.
        if (methodTarget.startsWith("@"))
            return emptyList()

        val weakTargets = mutableListOf<Pair<ClassNode, MethodNode>>()
        val targets = mutableListOf<Pair<ClassNode, MethodNode>>()
        val targetInfo = MemberInfo.parse(methodTarget, null)

        for (classNode in this.targetClasses) {
            for (methodNode in classNode.methods) {
                val matchResult = targetInfo.matches(classNode.name, methodNode.name, methodNode.desc)
                if (matchResult.isMatch) {
                    targets.add(classNode to methodNode)
                    if (matchResult.isExactMatch)
                        break
                } else if (matchResult == MatchResult.WEAK) {
                    weakTargets.add(classNode to methodNode)
                }
            }
        }

        // I think this is the best idea?
        if (targets.isEmpty() && weakTargets.isNotEmpty())
            targets.addAll(weakTargets)

        return targets
    }
}
