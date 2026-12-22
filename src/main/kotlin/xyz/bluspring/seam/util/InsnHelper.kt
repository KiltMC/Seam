package xyz.bluspring.seam.util

import org.objectweb.asm.tree.AbstractInsnNode
import org.objectweb.asm.tree.LabelNode

class LabelLookup : Map<LabelNode, LabelNode> {
    private val lookup = mutableMapOf<LabelNode, LabelNode>()
    
    fun findOrCreateLabel(label: LabelNode): LabelNode {
        return this.lookup.computeIfAbsent(label) { LabelNode() }
    }

    override val size: Int
        get() = this.lookup.size
    override val keys: Set<LabelNode>
        get() = this.lookup.keys
    override val values: Collection<LabelNode>
        get() = this.lookup.values
    override val entries: Set<Map.Entry<LabelNode, LabelNode>>
        get() = this.lookup.entries

    override fun isEmpty(): Boolean = this.lookup.isEmpty()
    override fun containsKey(key: LabelNode): Boolean = this.lookup.containsKey(key)
    override fun containsValue(value: LabelNode): Boolean = this.lookup.containsValue(value)
    override fun get(key: LabelNode): LabelNode = this.findOrCreateLabel(key)
}

fun <T : AbstractInsnNode> T.copy(labelLookup: LabelLookup): T {
    return this.clone(labelLookup) as T
}
