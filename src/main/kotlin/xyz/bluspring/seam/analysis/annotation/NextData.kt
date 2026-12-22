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
data class NextData(
    val name: String = "",
    val ret: Type = Type.VOID_TYPE,
    val args: List<Type> = emptyList(),
    val min: Int = 0,
    val max: Int = Int.MAX_VALUE,
) : AnnotationSerializable {
    override fun asAnnotationNode(): AnnotationNode {
        val node = AnnotationNode(MixinTypes.NEXT.descriptor)
        node.values = MixinHelpers.mapToAnnotationValues(createAnnotationValues(DEFAULT,
            NextData::name,
            NextData::ret,
            NextData::args,
            NextData::min,
            NextData::max,
        ))

        return node
    }

    companion object {
        private val DEFAULT = NextData()

        @JvmStatic
        fun fromData(map: Map<String, Any>): NextData {
            return NextData(
                name = map["name"] as? String ?: "",
                ret = map["ret"] as? Type ?: Type.VOID_TYPE,
                args = map["args"] as? List<Type> ?: emptyList(),
                min = map["min"] as? Int ?: 0,
                max = map["max"] as? Int ?: Int.MAX_VALUE,
            )
        }
    }
}
