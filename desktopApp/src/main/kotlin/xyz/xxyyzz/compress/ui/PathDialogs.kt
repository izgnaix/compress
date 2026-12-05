package xyz.xxyyzz.compress.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.window.AwtWindow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.swing.Swing
import kotlinx.coroutines.withContext
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import javax.swing.JFileChooser

@Composable
fun DirectoryPicker(
    title: String,
    onClose: (File?) -> Unit,
) {
    LaunchedEffect(title) {
        val selected = withContext(Dispatchers.Swing) {
            val chooser = JFileChooser().apply {
                fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
                dialogTitle = title
                isAcceptAllFileFilterUsed = false
            }
            val result = chooser.showOpenDialog(null)
            if (result == JFileChooser.APPROVE_OPTION) chooser.selectedFile else null
        }
        onClose(selected)
    }
}

@Composable
fun FileDialogWindow(
    title: String,
    mode: Int,
    initialFile: String? = null,
    onClose: (File?) -> Unit,
) {
    AwtWindow(
        create = {
            object : FileDialog(null as Frame?, title, mode) {
                init {
                    if (!initialFile.isNullOrBlank()) {
                        file = initialFile
                    }
                }

                override fun setVisible(visible: Boolean) {
                    super.setVisible(visible)
                    if (!visible) {
                        val selected = if (directory != null && file != null) {
                            File(directory, file)
                        } else {
                            null
                        }
                        onClose(selected)
                    }
                }
            }
        },
        dispose = FileDialog::dispose,
    )
}
