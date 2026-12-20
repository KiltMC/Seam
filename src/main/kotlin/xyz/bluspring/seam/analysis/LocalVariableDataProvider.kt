package xyz.bluspring.seam.analysis

import java.util.*

interface LocalVariableDataProvider {
    fun query(owner: String, name: String, desc: String, index: Int): LocalData?

    companion object : LocalVariableDataProvider {
        private val service by lazy { ServiceLoader.load(LocalVariableDataProvider::class.java) }

        override fun query(owner: String, name: String, desc: String, index: Int): LocalData? {
            for (provider in this.service) {
                val data = provider.query(owner, name, desc, index)
                if (data != null)
                    return data
            }

            return null
        }
    }
}
