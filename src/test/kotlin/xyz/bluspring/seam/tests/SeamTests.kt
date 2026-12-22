package xyz.bluspring.seam.tests

import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.Opcodes
import org.objectweb.asm.tree.ClassNode
import xyz.bluspring.seam.MixinModifications
import kotlin.io.path.Path
import kotlin.io.path.createParentDirectories
import kotlin.io.path.exists
import kotlin.io.path.writeBytes
import kotlin.test.Test

class SeamTests {
    private fun getTestClass(testName: String): ClassNode {
        val mixinClass = TestHelper::class.java.getResource("/xyz/bluspring/seam/tests/$testName.class")!!.readBytes()
        val classReader = ClassReader(mixinClass)
        val classNode = ClassNode(Opcodes.ASM9)
        classReader.accept(classNode, ClassReader.EXPAND_FRAMES)

        return classNode
    }

    @Test
    fun runComplexRedirectTests() {
        val redirectCasesNode = getTestClass("RedirectCasesMixin")
        val modifiedClassNode = MixinModifications.applyComplex(redirectCasesNode, { null })
        writeTestClass("RedirectCasesMixin", modifiedClassNode)
    }

    private fun writeTestClass(testName: String, classNode: ClassNode) {
        val path = Path("run/tests/$testName.class")
        if (!path.parent.exists())
            path.createParentDirectories()

        val writer = ClassWriter(ClassWriter.COMPUTE_FRAMES or ClassWriter.COMPUTE_MAXS)
        classNode.accept(writer)

        path.writeBytes(writer.toByteArray())
    }
}
