package xyz.bluspring.seam.modifier.complex

import org.objectweb.asm.Label
import org.objectweb.asm.Opcodes
import org.objectweb.asm.Type
import org.objectweb.asm.tree.*
import org.spongepowered.asm.mixin.injection.struct.MemberInfo
import xyz.bluspring.seam.analysis.ModifierContext
import xyz.bluspring.seam.modifier.MixinModifier
import xyz.bluspring.seam.util.*
import xyz.bluspring.seam.util.BytecodeHelpers.groupByLabels
import xyz.bluspring.seam.util.BytecodeHelpers.visitInt
import xyz.bluspring.seam.util.MixinHelpers.getMixinAtTargets
import xyz.bluspring.seam.util.MixinHelpers.getMixinMethodTargets
import xyz.bluspring.seam.util.MixinHelpers.getMixinSlices
import xyz.bluspring.seam.util.MixinHelpers.writeDataToVisitor
import java.lang.reflect.Modifier

object RedirectAsMixinExtrasModifier : MixinModifier.Complex {
    override val version: Int = 1

    // TODO: there are some mods that override their own mixins.....
    override fun apply(context: ModifierContext) {
        // @Redirect annotations -> @WrapOperation / @ModifyExpressionValue
        context.findMethodsWithAnnotation(MixinTypes.REDIRECT) { methodNode, annotationData ->
            val returnType = Type.getReturnType(methodNode.desc)
            var shouldUseWrapOperation = returnType == Type.VOID_TYPE

            var targetInfo: MemberInfo? = null
            var isStatic = true

            // check if the redirect changes any params.
            annotationData.getMixinMethodTargets().forEach { methodTarget ->
                val targets = context.tryResolveTargets(methodTarget, annotationData.getMixinAtTargets(), annotationData.getMixinSlices()).values.flatten()
                targets.forEach { targetInsn ->
                    if (targetInsn is MethodInsnNode) {
                        if (targetInfo == null) {
                            targetInfo = MemberInfo(targetInsn)
                            isStatic = targetInsn.opcode == Opcodes.INVOKESTATIC
                        } else if (targetInfo!!.name != targetInsn.name || targetInfo!!.desc != targetInsn.desc)
                            return@findMethodsWithAnnotation // We cannot safely determine any targets from this, so we should bail instantly.
                    } else if (targetInsn is FieldInsnNode) {
                        // would be nice if FieldInsnNode and MethodInsnNode shared a common interface.
                        if (targetInfo == null) {
                            targetInfo = MemberInfo(targetInsn)
                            isStatic = targetInsn.opcode == Opcodes.PUTSTATIC || targetInsn.opcode == Opcodes.GETSTATIC
                        } else if (targetInfo.name != targetInsn.name || targetInfo.desc != targetInsn.desc)
                            return@findMethodsWithAnnotation // We cannot safely determine any targets from this, so we should bail instantly.
                    }
                }
            }

            // okay, attempt reconstructing the At targets
            if (targetInfo == null) {
                var wasFound = false
                annotationData.getMixinAtTargets().forEach { atData ->
                    if (atData.injectionPoint == "INVOKE" || atData.injectionPoint == "FIELD") {
                        val memberInfo = MemberInfo.parse(atData.target, null)

                        // that's not good. the descriptors are different...
                        if (targetInfo != null && (memberInfo.name != targetInfo.name || memberInfo.desc != targetInfo.desc))
                            targetInfo = null

                        if (!wasFound)
                            targetInfo = memberInfo

                        wasFound = true
                    }
                }
            }

            // uh oh, we couldn't actually find anything. let's just pray.
//            if (targetDesc == null) {
//                // oh shit, a saving grace, maybe?
//                if (methodNode.visibleParameterAnnotations != null || methodNode.invisibleParameterAnnotations != null) {
//                    // okay the idea here was to reconstruct by dropping @Local targets, but I realized that was a bit futile due to INVOKESTATIC vs INVOKEVIRTUAL.
//                }
//            }

            // fuck. let's not proceed any further, we're not going to make any progress safely.
            if (targetInfo == null)
                return@findMethodsWithAnnotation

            // make sure we know whether it is actually static.
            if (isStatic) {
                for (insnNode in methodNode.instructions) {
                    if (targetInfo.isField && insnNode is FieldInsnNode && insnNode.owner == targetInfo.owner && insnNode.name == targetInfo.name && insnNode.desc == targetInfo.desc) {
                        isStatic = insnNode.opcode == Opcodes.PUTSTATIC || insnNode.opcode == Opcodes.GETSTATIC
                        break
                    } else if (!targetInfo.isField && insnNode is MethodInsnNode && insnNode.owner == targetInfo.owner && insnNode.name == targetInfo.name && insnNode.desc == targetInfo.desc) {
                        isStatic = insnNode.opcode == Opcodes.INVOKESTATIC
                        break
                    }
                }
            }

            // okay, double check.
            if (isStatic) {
                val methodArgs = Type.getArgumentTypes(methodNode.desc) // ABCDEFG
                val targetArgs = Type.getArgumentTypes(targetInfo.desc) // ABCDE
                val targetOwner = Type.getObjectType(targetInfo.owner)

                if (methodArgs.isNotEmpty() && methodArgs[0] == targetOwner) {
                    var offset = 0

                    for (type in targetArgs) {
                        if (type != targetOwner)
                            break
                        else
                            offset++
                    }

                    if (offset != 0) {
                        var targetOwnerCount = 0
                        for (type in methodArgs) {
                            if (type != targetOwner)
                                break
                            else
                                targetOwnerCount++
                        }

                        // maybe virtual? I might be wrong in my math here.
                        if (offset >= targetOwnerCount)
                            isStatic = false
                    } else {
                        // okay we're definitely virtual.
                        isStatic = false
                    }
                }
            }

            if (!shouldUseWrapOperation) {
                if (targetInfo.isField) {
                    // generally we can assume that all PUTFIELD/PUTSTATIC operations are under WrapOperation as-is, so let's make sure
                    // GETFIELD/GETSTATIC also is, if it's applicable.
                    for (insnNode in methodNode.instructions) {
                        if (insnNode is FieldInsnNode) {
                            if (insnNode.owner == targetInfo.owner && insnNode.name == targetInfo.name && insnNode.desc == targetInfo.desc) {
                                // i think we can safely assume this can be a WrapOperation.
                                shouldUseWrapOperation = true
                            }
                        }
                    }
                } else {
                    val argTypeCount = Type.getArgumentTypes(targetInfo.desc).size + (if (isStatic) 0 else 1)
                    val offset = if (Modifier.isStatic(methodNode.access)) 0 else 1

                    fullOperationCheck@for (insnNode in methodNode.instructions) {
                        if (insnNode is MethodInsnNode) {
                            if (insnNode.owner == targetInfo.owner && insnNode.name == targetInfo.name && insnNode.desc == targetInfo.desc) {
                                var currentIndex = argTypeCount - offset
                                var currentInsn = insnNode.previous

                                while (currentIndex >= 0) {
                                    if (currentInsn != null && currentInsn is VarInsnNode && currentInsn.`var` == currentIndex) {
                                        currentIndex--
                                        currentInsn = currentInsn.previous
                                    } else {
                                        // by all means this tells us that every call is never exactly 1:1.
                                        // maybe in some cases we should outright return here so some redirects stay redirects?
                                        shouldUseWrapOperation = true
                                        break@fullOperationCheck
                                    }
                                }
                            } else {
                                // some mixins rely on the exact order, so let's assume this is exactly the desired behaviour.
                                shouldUseWrapOperation = true
                                break@fullOperationCheck
                            }
                        }
                    }

                    // extra check, are any of the args used anywhere else?
                    if (!shouldUseWrapOperation) {
                        val argRange = offset..(argTypeCount - offset)
                        var maybeUsed = false
                        for (insnNode in methodNode.instructions) {
                            if (insnNode is VarInsnNode && argRange.contains(insnNode.`var`))
                                maybeUsed = true

                            if (maybeUsed) {
                                if (insnNode is MethodInsnNode)
                                    if (insnNode.owner == targetInfo.owner && insnNode.name == targetInfo.name && insnNode.desc == targetInfo.desc) {
                                        maybeUsed = false
                                    } else break
                                else if (insnNode is FieldInsnNode)
                                    if (insnNode.owner == targetInfo.owner && insnNode.name == targetInfo.name && insnNode.desc == targetInfo.desc)
                                        maybeUsed = false
                                    else break
                            }
                        }

                        // definitely, we need to preserve these args.
                        if (maybeUsed)
                            shouldUseWrapOperation = true
                    }
                }
            }

            // okay, now for the actual show.
            if (!shouldUseWrapOperation) {
                // @ModifyExpressionValue
                // TODO: impl, for now let's defer to WrapOperation.
                shouldUseWrapOperation = true
            }

            val originalLocals = methodNode.localVariables ?: emptyList()

            @Suppress("KotlinConstantConditions")
            if (shouldUseWrapOperation) {
                // @WrapOperation
                val argTypeCount = Type.getArgumentTypes(targetInfo.desc).size + (if (isStatic) 0 else 1)
                val offset = if (Modifier.isStatic(methodNode.access)) 0 else 1

                context.mixinClass.methods.remove(methodNode)
                val originalArgs = Type.getArgumentTypes(methodNode.desc)
                val originalSignatureArgs = (if (methodNode.signature != null)
                    MixinHelpers.splitSignature(originalArgs.size, methodNode.signature).toList()
                else originalArgs.map { it.descriptor }).toMutableList()
                val originalSignatureType = if (methodNode.signature != null)
                    MixinHelpers.getReturnType(methodNode.signature)
                else returnType.descriptor

                val modifiedArgs = originalArgs.toMutableList()

                // okay, we need to make sure we add Operation to the args...
                modifiedArgs.add(argTypeCount, MixinTypes.OPERATION)
                originalSignatureArgs.add(argTypeCount, "L${MixinTypes.OPERATION.internalName}<${BytecodeHelpers.primitiveAsSignature(originalSignatureType)}>;")

                val mv = MethodNode(methodNode.access, methodNode.name, Type.getMethodDescriptor(returnType, *modifiedArgs.toTypedArray()),
                    "${originalSignatureArgs.joinToString(prefix = "(", postfix = ")", separator = "")}$originalSignatureType",
                    methodNode.exceptions?.toTypedArray())

                mv.visitAnnotation(MixinTypes.SEAM_MODIFIED.descriptor, true).apply {
                    visit("modifier", Type.getType(RedirectAsMixinExtrasModifier::class.java))
                    visit("changes", "@Redirect -> @WrapOperation")
                    visitEnd()
                }

                mv.visitAnnotation(MixinTypes.WRAP_OPERATION.descriptor, true).apply {
                    writeDataToVisitor(annotationData)
                }

                mv.visitCode()

                val labelGroups = methodNode.instructions.groupByLabels()
                val labelLookup = LabelLookup()

                for ([labelNode, instructions] in labelGroups) {
                    mv.instructions.add(labelNode.copy(labelLookup))

                    // need to figure out whether this is a place that we should be doing this on.
                    var shouldDoOperationHandling = false
                    for (insnNode in instructions) {
                        if ((insnNode is MethodInsnNode && insnNode.owner == targetInfo.owner && insnNode.name == targetInfo.name && insnNode.desc == targetInfo.desc)
                            || (insnNode is FieldInsnNode && insnNode.owner == targetInfo.owner && insnNode.name == targetInfo.name && insnNode.desc == targetInfo.desc)) {
                            shouldDoOperationHandling = true
                            break
                        }
                    }

                    // okay now let's go about it.
                    if (shouldDoOperationHandling) {
                        // i was trying to overcomplicate stuff, i could've just done bridges instead actually.
                        val bridgeName = $$"seam$bridge$$${methodNode.name}"
                        val bridgeArgs = modifiedArgs.take(argTypeCount + 1)
                        val bridgeSig = originalSignatureArgs.take(argTypeCount + 1)
                        val bridgeDesc = Type.getMethodDescriptor(returnType, *bridgeArgs.toTypedArray())

                        // always make it static, so we don't need to worry about calling "this".
                        val bridgeMv = context.mixinClass.visitMethod(Opcodes.ACC_STATIC or Opcodes.ACC_PRIVATE or Opcodes.ACC_SYNTHETIC,
                            bridgeName, bridgeDesc,
                            "${bridgeSig.joinToString(prefix = "(", postfix = ")", separator = "")}$originalSignatureType",
                            null)

                        bridgeMv.visitAnnotation(MixinTypes.SEAM_ADDED.descriptor, true).apply {
                            visit("modifier", Type.getType(RedirectAsMixinExtrasModifier::class.java))
                            visitEnd()
                        }

                        bridgeMv.visitCode()

                        val l0 = Label()
                        val l1 = Label()
                        val l2 = Label()

                        bridgeMv.visitLabel(l0)
                        bridgeMv.visitVarInsn(Opcodes.ALOAD, argTypeCount)
                        bridgeMv.visitInt(argTypeCount)
                        bridgeMv.visitTypeInsn(Opcodes.ANEWARRAY, BytecodeHelpers.OBJECT_TYPE.internalName)

                        for (i in 0 until argTypeCount) {
                            bridgeMv.visitInsn(Opcodes.DUP)

                            val type = bridgeArgs[i]
                            bridgeMv.visitInt(i)
                            bridgeMv.visitVarInsn(type.getOpcode(Opcodes.ILOAD), i)

                            when (type) {
                                Type.BYTE_TYPE -> bridgeMv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Byte", "valueOf", "(B)Ljava/lang/Byte;", false)
                                Type.CHAR_TYPE -> bridgeMv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Character", "valueOf", "(C)Ljava/lang/Character;", false)
                                Type.DOUBLE_TYPE -> bridgeMv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Double", "valueOf", "(D)Ljava/lang/Double;", false)
                                Type.FLOAT_TYPE -> bridgeMv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Float", "valueOf", "(F)Ljava/lang/Float;", false)
                                Type.INT_TYPE -> bridgeMv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Integer", "valueOf", "(I)Ljava/lang/Integer;", false)
                                Type.LONG_TYPE -> bridgeMv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Long", "valueOf", "(J)Ljava/lang/Long;", false)
                                Type.SHORT_TYPE -> bridgeMv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Short", "valueOf", "(S)Ljava/lang/Short;", false)
                                Type.BOOLEAN_TYPE -> bridgeMv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Boolean", "valueOf", "(Z)Ljava/lang/Boolean;", false)
                            }

                            bridgeMv.visitInsn(Opcodes.AASTORE)
                        }

                        bridgeMv.visitMethodInsn(Opcodes.INVOKEINTERFACE, MixinTypes.OPERATION.internalName, "call", "([Ljava/lang/Object;)Ljava/lang/Object", true)
                        if (returnType.getOpcode(Opcodes.IRETURN) == Opcodes.ARETURN)
                            bridgeMv.visitTypeInsn(Opcodes.CHECKCAST, returnType.internalName)

                        bridgeMv.visitLabel(l1)
                        bridgeMv.visitInsn(returnType.getOpcode(Opcodes.IRETURN))

                        bridgeMv.visitLabel(l2)

                        for ([index, type] in bridgeArgs.withIndex()) {
                            val sig = bridgeSig[index]
                            bridgeMv.visitLocalVariable("var$index", type.descriptor, if (sig == type.descriptor) null else sig, l0, l2, index)
                        }

                        bridgeMv.visitMaxs(0, 0)
                        bridgeMv.visitEnd()

                        // okay now to replace the redirects.
                        for (insnNode in instructions) {
                            when (insnNode) {
                                is MethodInsnNode if insnNode.owner == targetInfo.owner && insnNode.name == targetInfo.name && insnNode.desc == targetInfo.desc -> {
                                    mv.instructions.add(VarInsnNode(Opcodes.ALOAD, argTypeCount + offset))
                                    mv.instructions.add(
                                        MethodInsnNode(Opcodes.INVOKESTATIC,
                                            context.mixinClass.name, bridgeName, bridgeDesc, Modifier.isInterface(context.mixinClass.access))
                                    )
                                }

                                is FieldInsnNode if insnNode.owner == targetInfo.owner && insnNode.name == targetInfo.name && insnNode.desc == targetInfo.desc -> {
                                    mv.instructions.add(VarInsnNode(Opcodes.ALOAD, argTypeCount + offset))
                                    mv.instructions.add(
                                        MethodInsnNode(Opcodes.INVOKESTATIC,
                                            context.mixinClass.name, bridgeName, bridgeDesc, Modifier.isInterface(context.mixinClass.access))
                                    )
                                }

                                else -> mv.instructions.add(insnNode.copy(labelLookup))
                            }
                        }
                    } else {
                        // copy instead.
                        for (insnNode in instructions) {
                            mv.instructions.add(insnNode.copy(labelLookup))
                        }
                    }
                }

                // now to copy the locals... with the addition of the operation!
                val labels = mv.instructions.filterIsInstance<LabelNode>()
                val firstLabel = labels.first()
                val lastLabel = labels.last()

                for (localVariable in originalLocals) {
                    mv.visitLocalVariable(localVariable.name, localVariable.desc, localVariable.signature, labelLookup.findOrCreateLabel(localVariable.start).label, labelLookup.findOrCreateLabel(localVariable.end).label,
                        localVariable.index + if (localVariable.index > argTypeCount) 1 else 0)
                }

                mv.visitLocalVariable($$"seam$injected$original", MixinTypes.OPERATION.descriptor, "L${MixinTypes.OPERATION.internalName}<${BytecodeHelpers.primitiveAsSignature(originalSignatureType)}>;", firstLabel.label, lastLabel.label,
                    argTypeCount + offset)

                mv.visitMaxs(0, 0)
                mv.visitEnd()

                context.mixinClass.methods.add(mv)
                context.setModified()
            }
        }
    }
}
