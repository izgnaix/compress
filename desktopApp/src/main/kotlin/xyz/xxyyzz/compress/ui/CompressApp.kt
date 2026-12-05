package xyz.xxyyzz.compress.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import java.awt.FileDialog
import java.io.File

@Composable
fun CompressApp() {
    val session = remember { CompressSession() }
    val scope = rememberCoroutineScope()

    MaterialTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("图片压缩", style = MaterialTheme.typography.headlineMedium)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = session.inputPath,
                    onValueChange = session::updateInputPath,
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text("输入图片 / 文件夹") },
                )
                Button(
                    onClick = { session.showOpenFileDialog = true },
                    enabled = !session.busy,
                ) {
                    Text("选文件")
                }
                Button(
                    onClick = { session.showOpenFolderDialog = true },
                    enabled = !session.busy,
                ) {
                    Text("选文件夹")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = session.outputPath,
                    onValueChange = { session.outputPath = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text(if (session.inputIsDirectory) "输出文件夹" else "输出 WebP") },
                )
                Button(
                    onClick = session::requestSaveTarget,
                    enabled = !session.busy,
                ) {
                    Text(if (session.inputIsDirectory) "选输出目录" else "另存为")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.toggleable(
                        value = session.lossless,
                        enabled = !session.busy,
                        role = Role.Checkbox,
                        onValueChange = session::updateLossless,
                    ),
                ) {
                    Checkbox(
                        checked = session.lossless,
                        onCheckedChange = null,
                        enabled = !session.busy,
                    )
                    Text("无损")
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.toggleable(
                        value = session.preserveIcc,
                        enabled = !session.busy,
                        role = Role.Checkbox,
                        onValueChange = { session.preserveIcc = it },
                    ),
                ) {
                    Checkbox(
                        checked = session.preserveIcc,
                        onCheckedChange = null,
                        enabled = !session.busy,
                    )
                    Text("保留 ICC")
                }
            }

            Column {
                Text(
                    if (session.lossless) {
                        "压缩力度: ${session.quality.toInt()}（无损模式下表示努力程度）"
                    } else {
                        "质量: ${session.quality.toInt()}"
                    },
                )
                Slider(
                    value = session.quality,
                    onValueChange = { session.quality = it },
                    valueRange = 0f..100f,
                    enabled = !session.busy,
                )
            }

            Button(
                onClick = { session.startCompress(scope) },
                enabled = !session.busy && session.inputPath.isNotBlank(),
            ) {
                Text(if (session.busy) "处理中…" else "开始压缩")
            }

            Text(session.status, style = MaterialTheme.typography.bodyMedium)
        }
    }

    if (session.showOpenFileDialog) {
        FileDialogWindow(
            title = "选择图片",
            mode = FileDialog.LOAD,
            onClose = session::onOpenFileSelected,
        )
    }

    if (session.showOpenFolderDialog) {
        DirectoryPicker(
            title = "选择输入文件夹",
            onClose = session::onOpenFolderSelected,
        )
    }

    if (session.showSaveFileDialog) {
        FileDialogWindow(
            title = "保存 WebP",
            mode = FileDialog.SAVE,
            initialFile = File(session.outputPath.ifBlank { "output.webp" }).name,
            onClose = session::onSaveFileSelected,
        )
    }

    if (session.showSaveFolderDialog) {
        DirectoryPicker(
            title = "选择输出文件夹",
            onClose = session::onSaveFolderSelected,
        )
    }
}
