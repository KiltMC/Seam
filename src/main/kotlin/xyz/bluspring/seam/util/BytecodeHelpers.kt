package xyz.bluspring.seam.util

import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes
import org.objectweb.asm.Type
import org.objectweb.asm.tree.AbstractInsnNode
import org.objectweb.asm.tree.InsnList
import org.objectweb.asm.tree.LabelNode
import java.util.*

object BytecodeHelpers {
    @JvmField val OBJECT_TYPE: Type = Type.getType("Ljava/lang/Object;")

    fun InsnList.groupByLabels(): SortedMap<LabelNode, List<AbstractInsnNode>> {
        val labels = this.filterIsInstance<LabelNode>()
        val groups = labels.associateWith { mutableListOf<AbstractInsnNode>() }

        var currentLabel: LabelNode? = null
        for (insnNode in this) {
            if (insnNode is LabelNode)
                currentLabel = insnNode
            else
                groups[currentLabel]!!.add(insnNode)
        }

        return groups.toSortedMap(compareBy { labels.indexOf(it) })
    }

    fun MethodVisitor.visitInt(value: Int, opcode: Int = Opcodes.BIPUSH) {
        when (value) {
            -1 -> visitInsn(Opcodes.ICONST_M1)
            0 -> visitInsn(Opcodes.ICONST_0)
            1 -> visitInsn(Opcodes.ICONST_1)
            2 -> visitInsn(Opcodes.ICONST_2)
            3 -> visitInsn(Opcodes.ICONST_3)
            4 -> visitInsn(Opcodes.ICONST_4)
            5 -> visitInsn(Opcodes.ICONST_5)
            else -> visitIntInsn(opcode, value)
        }
    }

    fun primitiveAsSignature(type: String): String {
        return when (type) {
            "B" -> "Ljava/lang/Byte;"
            "C" -> "Ljava/lang/Character;"
            "D" -> "Ljava/lang/Double;"
            "F" -> "Ljava/lang/Float;"
            "I" -> "Ljava/lang/Integer;"
            "J" -> "Ljava/lang/Long;"
            "S" -> "Ljava/lang/Short;"
            "V" -> "Ljava/lang/Void;"
            "Z" -> "Ljava/lang/Boolean;"

            else -> type
        }
    }

//    fun List<AbstractInsnNode>.groupByArgCalls(localVariables: List<LocalVariableNode>): List<List<AbstractInsnNode>> {
//        val argGroups = mutableListOf<MutableList<AbstractInsnNode>>()
//        val finalMethodCall = this.filterIsInstance<MethodInsnNode>().lastOrNull()
//        val finalFieldCall = this.filterIsInstance<FieldInsnNode>().lastOrNull()
//
//        if (finalFieldCall != null && (finalMethodCall == null || this.indexOf(finalFieldCall) > this.indexOf(finalMethodCall)) && (finalFieldCall.opcode == Opcodes.PUTSTATIC || finalFieldCall.opcode == Opcodes.PUTFIELD)) {
//
//        } else if (finalMethodCall != null && (finalFieldCall == null || this.indexOf(finalMethodCall) > this.indexOf(finalFieldCall))) {
//            val args = Type.getArgumentTypes(finalMethodCall.desc)
//
//            for (_ in args) {
//                argGroups.add(mutableListOf())
//            }
//
//            // are we basically implementing a mini-JVM here, what the hell, okay
//            val stack = Stack<MutableList<AbstractInsnNode>>()
//            stack.push(mutableListOf())
//            for (insnNode in this) {
//                if (insnNode is VarInsnNode) {
//                    stack.peek().add(insnNode)
//                } else if ((insnNode is FieldInsnNode && (insnNode.opcode == Opcodes.PUTFIELD || insnNode.opcode == Opcodes.PUTSTATIC)) || insnNode is MethodInsnNode
//                    || insnNode is ) {
//
//                }
//            }
//
//            return argGroups
//        }
//
//        return listOf(this)
//    }
}
