package com.example.video_play.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.video_play.share.VideoShare
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareVideoBottomSheet(
    title: String,
    videoUrl: String,
    onDismiss: () -> Unit,
    onShareError: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var preparingFile by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = {
            if (!preparingFile) onDismiss()
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = "Compartir vídeo",
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Se descargará el archivo y se abrirá el menú del sistema para elegir WhatsApp, Instagram, TikTok, YouTube, X u otra app.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    scope.launch {
                        preparingFile = true
                        val result = VideoShare.downloadAndShareVideoFile(context, videoUrl, title)
                        preparingFile = false
                        onDismiss()
                        result.onFailure { e ->
                            onShareError(e.message ?: "No se pudo preparar el vídeo")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !preparingFile,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (preparingFile) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .size(20.dp)
                                .padding(end = 10.dp),
                            strokeWidth = 2.dp,
                        )
                    }
                    Text(
                        if (preparingFile) "Preparando archivo…" else "Compartir archivo",
                    )
                }
            }
        }
    }
}
