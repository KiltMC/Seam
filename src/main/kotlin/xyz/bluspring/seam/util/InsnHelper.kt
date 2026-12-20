package xyz.bluspring.seam.util

import org.objectweb.asm.tree.*

class LabelLookup {
    private val lookup = mutableMapOf<Int, LabelNode>()
    
    fun findOrCreateLabel(label: LabelNode): LabelNode {
        return this.lookup.computeIfAbsent(label.label.offset) { LabelNode() }
    }
}

fun <T : AbstractInsnNode> T.copy(labelLookup: LabelLookup): T {
    return when (this) {
        is FieldInsnNode -> FieldInsnNode(this.opcode, this.owner, this.name, this.desc)
        is FrameNode -> FrameNode(this.type, this.local.size, this.local.map {
            if (it is LabelNode)
                it.copy(labelLookup)
            else it
        }.toTypedArray(), this.stack.size, this.stack.map {
            if (it is LabelNode)
                it.copy(labelLookup)
            else it
        }.toTypedArray())
        is IincInsnNode -> IincInsnNode(this.`var`, this.incr)
        is InsnNode -> InsnNode(this.opcode)
        is IntInsnNode -> IntInsnNode(this.opcode, this.operand)
        is InvokeDynamicInsnNode -> InvokeDynamicInsnNode(this.name, this.desc, this.bsm, *this.bsmArgs)
        is JumpInsnNode -> JumpInsnNode(this.opcode, this.label.copy(labelLookup))
        is LabelNode -> labelLookup.findOrCreateLabel(this)
        is LdcInsnNode -> LdcInsnNode(this.cst)
        is LineNumberNode -> LineNumberNode(this.line, this.start.copy(labelLookup))
        is LookupSwitchInsnNode -> LookupSwitchInsnNode(this.dflt.copy(labelLookup), this.keys.toTypedArray().toIntArray(), this.labels.map { it.copy(labelLookup) }.toTypedArray())
        is MethodInsnNode -> MethodInsnNode(this.opcode, this.owner, this.name, this.desc, this.itf)
        is MultiANewArrayInsnNode -> MultiANewArrayInsnNode(this.desc, this.dims)
        is TableSwitchInsnNode -> TableSwitchInsnNode(this.min, this.max, this.dflt.copy(labelLookup), *this.labels.map { it.copy(labelLookup) }.toTypedArray())
        is TypeInsnNode -> TypeInsnNode(this.opcode, this.desc)
        is VarInsnNode -> VarInsnNode(this.opcode, this.`var`)
        
        else -> throw IllegalArgumentException("Unknown insn node ${this::class.java.name}!")
    } as T // why?
}
