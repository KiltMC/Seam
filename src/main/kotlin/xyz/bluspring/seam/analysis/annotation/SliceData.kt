package xyz.bluspring.seam.analysis.annotation

import org.objectweb.asm.tree.AnnotationNode
import xyz.bluspring.seam.util.AnnotationSerializable
import xyz.bluspring.seam.util.MixinHelpers
import xyz.bluspring.seam.util.MixinTypes
import xyz.bluspring.seam.util.createAnnotationValues

@JvmRecord
data class SliceData(
    val id: String = "",
    val from: AtData = AtData("HEAD"),
    val to: AtData = AtData("TAIL"),
) : AnnotationSerializable {
    override fun asAnnotationNode(): AnnotationNode {
        val node = AnnotationNode(MixinTypes.SLICE.descriptor)
        node.values = MixinHelpers.mapToAnnotationValues(createAnnotationValues(DEFAULT,
            SliceData::id,
            SliceData::from,
            SliceData::to,
        ))

        return node
    }

    companion object {
        private val DEFAULT = SliceData()

        @JvmStatic
        fun fromData(map: Map<String, Any>): SliceData {
            return SliceData(
                id = map["id"] as? String ?: "",
                from = (map["from"] as? AnnotationNode)?.let { AtData.fromData(MixinHelpers.annotationValuesToMap(it.values)) } ?: AtData("HEAD"),
                to = (map["to"] as? AnnotationNode)?.let { AtData.fromData(MixinHelpers.annotationValuesToMap(it.values)) } ?: AtData("TAIL"),
            )
        }
    }
}
