package com.salat.gbinder

import com.salat.gbinder.entity.CarModel

object ModelHelper {

    @Volatile
    private var cached: CarModel? = null

    fun detectCarModel(): CarModel? = cached

    fun setCarModel(model: CarModel?) {
        cached = model
    }

    fun fromProduct(product: String): CarModel? = when {
        product.startsWith("FS11", ignoreCase = true) -> CarModel.PREFACE
        product.startsWith("G636", ignoreCase = true) -> CarModel.ATLAS
        product.startsWith("G426_J1", ignoreCase = true) -> CarModel.CITYRAY
        else -> null
    }

    fun detectFromSystem(): CarModel? {
        val product = try {
            val clazz = Class.forName("android.os.SystemProperties")
            val get = clazz.getMethod("get", String::class.java, String::class.java)
            (get.invoke(null, "ro.product.model", "") as String).trim()
        } catch (_: Exception) {
            ""
        }
        return fromProduct(product)
    }
}
