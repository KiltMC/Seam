package xyz.bluspring.seam.analysis.annotation

import org.objectweb.asm.Type
import org.objectweb.asm.tree.AnnotationNode
import org.spongepowered.asm.mixin.injection.Desc
import xyz.bluspring.seam.util.AnnotationSerializable
import xyz.bluspring.seam.util.MixinHelpers
import xyz.bluspring.seam.util.MixinTypes
import xyz.bluspring.seam.util.createAnnotationValues

/**
 * Basically, a copy of [Desc] but as a record.
 */
@JvmRecord
data class DescData(
    val value: String,
    val owner: Type = Type.VOID_TYPE,
    val id: String = "",
    val ret: Type = Type.VOID_TYPE,
    val args: List<Type> = emptyList(),
    val next: List<NextData> = emptyList(),
    val min: Int = 0,
    val max: Int = Int.MAX_VALUE,
) : AnnotationSerializable {
    override fun asAnnotationNode(): AnnotationNode {
        val node = AnnotationNode(MixinTypes.DESC.descriptor)
        node.values = MixinHelpers.mapToAnnotationValues(createAnnotationValues(DEFAULT,
            DescData::value,
            DescData::owner,
            DescData::id,
            DescData::ret,
            DescData::args,
            DescData::next,
            DescData::min,
            DescData::max,
        ))

        return node
    }

    companion object {
        private val DEFAULT = DescData("")

        @JvmStatic
        fun fromData(map: Map<String, Any>): DescData {
            return DescData(
                value = map["value"] as String,
                owner = map["owner"] as? Type ?: Type.VOID_TYPE,
                id = map["id"] as? String ?: "",
                ret = map["ret"] as? Type ?: Type.VOID_TYPE,
                args = map["args"] as? List<Type> ?: emptyList(),
                next = (map["next"] as? List<AnnotationNode>)?.let { it.map { b -> NextData.fromData(MixinHelpers.annotationValuesToMap(b.values)) } } ?: emptyList(),
                min = map["min"] as? Int ?: 0,
                max = map["max"] as? Int ?: Int.MAX_VALUE,
            )
        }
    }
}
