package xyz.xxyyzz.compress

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import kotlinx.coroutines.delay
import xyz.xxyyzz.compress.ui.CompressApp
import kotlin.time.Duration.Companion.seconds

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "compress",
    ) {
        CompressApp()

        // Packaging with AppCdsPrebuild launches a training run; exit after first frame settles.
        if (System.getProperty("compose.aot.training-run") == "true") {
            LaunchedEffect(Unit) {
                delay(3.seconds)
                exitApplication()
            }
        }
    }
}
