package xyz.bluspring.seam.analysis.annotation

import org.objectweb.asm.Opcodes
import org.objectweb.asm.tree.AnnotationNode
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.InjectionPoint
import org.spongepowered.asm.mixin.injection.struct.MemberInfo
import xyz.bluspring.seam.util.AnnotationSerializable
import xyz.bluspring.seam.util.MixinHelpers
import xyz.bluspring.seam.util.MixinTypes
import xyz.bluspring.seam.util.createAnnotationValues

/**
 * Basically, a copy of [At] but as a record class.
 */
@JvmRecord
data class AtData(
    val value: String,
    val id: String = "",
    val slice: String = "",
    val shift: At.Shift = At.Shift.NONE,
    val by: Int = 0,
    val args: List<String> = emptyList(),
    val target: String = "",
    val desc: DescData = DescData(""),
    val ordinal: Int = -1,
    val opcode: Int = -1,
    val remap: Boolean = true,
    val unsafe: Boolean = true,
) : AnnotationSerializable {
    val injectionPoint: String
        get() = this.value.split(":")[0]

    val specifier: InjectionPoint.Specifier
        get() = if (this.value.indexOf(':') != -1)
            InjectionPoint.Specifier.valueOf(this.value.split(":")[1])
        else
            InjectionPoint.Specifier.DEFAULT

    fun tryResolveTargetAsMember(): MemberInfo? {
        if (injectionPoint == "FIELD" || injectionPoint == "METHOD")
            return MemberInfo.parse(this.target, null)

        return null
    }

    override fun asAnnotationNode(): AnnotationNode {
        val node = AnnotationNode(Opcodes.ASM9, MixinTypes.AT.descriptor)
        node.values = MixinHelpers.mapToAnnotationValues(createAnnotationValues(DEFAULT,
            AtData::value,
            AtData::id,
            AtData::slice,
            AtData::shift,
            AtData::by,
            AtData::args,
            AtData::target,
            AtData::desc,
            AtData::ordinal,
            AtData::opcode,
            AtData::remap,
            AtData::unsafe,
        ))
        return node
    }

    companion object {
        private val DEFAULT = AtData("")

        @JvmStatic
        fun fromData(map: Map<String, Any>): AtData {
            return AtData(
                value = map["value"] as String,
                id = map["id"] as? String ?: "",
                slice = map["slice"] as? String ?: "",
                //shift = map["shift"] as? String ?: "", // FIXME
                by = map["by"] as? Int ?: 0,
                args = map["args"] as? List<String> ?: emptyList(),
                target = map["target"] as? String ?: "",
                desc = (map["desc"] as? AnnotationNode)?.let { DescData.fromData(MixinHelpers.annotationValuesToMap(it.values)) } ?: DescData(""),
                ordinal = map["ordinal"] as? Int ?: -1,
                opcode = map["opcode"] as? Int ?: -1,
                remap = map["remap"] as? Boolean ?: true,
                unsafe = map["unsafe"] as? Boolean ?: true,
            )
        }
    }
}
