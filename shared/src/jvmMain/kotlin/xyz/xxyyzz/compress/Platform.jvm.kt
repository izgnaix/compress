package xyz.xxyyzz.compress

import java.io.File

class JVMPlatform: Platform {
    override val name: String = "Java ${System.getProperty("java.version")}"
}

actual fun getPlatform(): Platform = JVMPlatform()

actual fun getExecutableDirectory(): String {
    val command = ProcessHandle.current().info().command()
    if (command.isPresent) {
        return File(command.get()).parentFile?.absolutePath ?: command.get()
    }
    return System.getProperty("user.dir") ?: "."
}