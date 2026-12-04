package xyz.xxyyzz.compress

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform

expect fun getExecutableDirectory(): String