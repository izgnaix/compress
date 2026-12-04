package xyz.xxyyzz.compress

import android.os.Build

class AndroidPlatform : Platform {
    override val name: String = "Android ${Build.VERSION.SDK_INT}"
}

actual fun getPlatform(): Platform = AndroidPlatform()

actual fun getExecutableDirectory(): String = System.getProperty("user.dir") ?: "."