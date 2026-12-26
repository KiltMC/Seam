package xyz.bluspring.seam.analysis

import java.util.*

interface MixinRetargetProvider {
    fun collectRetargetCandidates(context: MixinRetargetContext)

    companion object : MixinRetargetProvider {
        private val service by lazy { ServiceLoader.load(MixinRetargetProvider::class.java) }

        override fun collectRetargetCandidates(context: MixinRetargetContext) {
            for (provider in service) {
                provider.collectRetargetCandidates(context)
            }
        }
    }
}
