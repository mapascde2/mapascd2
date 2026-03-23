package com.example.video_play.ui

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.ImageLoader
import coil.compose.SubcomposeAsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import com.example.video_play.R
import com.example.video_play.data.BrowserItem
import kotlinx.coroutines.launch

private const val SETTINGS_PASSWORD = "maquina2010"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoBrowserScreen(
    onPlayVideo: (String) -> Unit,
    viewModel: VideoBrowserViewModel = viewModel(
        factory = androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.getInstance(
            LocalContext.current.applicationContext as android.app.Application,
        ),
    ),
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val imageLoader = remember(context) {
        // 🎾 OPTIMIZACIÓN: ImageLoader con cache agresivo + video frame decoder optimizado
        ImageLoader.Builder(context)
            .components {
                add(VideoFrameDecoder.Factory())
            }
            .crossfade(240)
            .memoryCache {
                // 🎾 Cache en memoria de 100MB para thumbnails
                coil.memory.MemoryCache.Builder(context)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                // 🎾 Cache en disco de 500MB para thumbnails
                coil.disk.DiskCache.Builder()
                    .directory(context.cacheDir.resolve("image_cache"))
                    .maxSizeBytes(500L * 1024L * 1024L)
                    .build()
            }
            .build()
    }
    var showSettings by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var passwordDraft by remember { mutableStateOf("") }
    var urlDraft by remember { mutableStateOf(ui.baseUrl) }
    var shareItem by remember { mutableStateOf<BrowserItem?>(null) }

    shareItem?.let { item ->
        ShareVideoBottomSheet(
            title = item.name,
            videoUrl = item.url,
            onDismiss = { shareItem = null },
            onShareError = { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
            },
        )
    }

    if (showPasswordDialog) {
        AlertDialog(
            onDismissRequest = {
                showPasswordDialog = false
                passwordDraft = ""
            },
            title = { Text("Configuración") },
            text = {
                Column {
                    Text(
                        "Introduce la contraseña para cambiar la dirección del servidor.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = passwordDraft,
                        onValueChange = { passwordDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Contraseña") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (passwordDraft == SETTINGS_PASSWORD) {
                            passwordDraft = ""
                            showPasswordDialog = false
                            urlDraft = ui.baseUrl
                            showSettings = true
                        } else {
                            scope.launch {
                                snackbarHostState.showSnackbar("Contraseña incorrecta")
                            }
                        }
                    },
                ) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPasswordDialog = false
                        passwordDraft = ""
                    },
                ) { Text("Cancelar") }
            },
        )
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Servidor de medios") },
            text = {
                Column {
                    Text(
                        "URL base (sin barra final). Debe ser la misma red Wi‑Fi que el dispositivo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = urlDraft,
                        onValueChange = { urlDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("http://192.168.10.197:8000") },
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.setBaseUrl(urlDraft)
                        showSettings = false
                    },
                ) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { showSettings = false }) { Text("Cancelar") }
            },
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            PadelHeaderBar(
                canGoUp = viewModel.canGoUp(),
                onGoUp = { viewModel.goUp() },
                onRefresh = { viewModel.refresh() },
                onOpenSettings = {
                    passwordDraft = ""
                    showPasswordDialog = true
                },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when {
                ui.isLoading && ui.items.isEmpty() -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                ui.error != null && ui.items.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            "No se pudo cargar el listado",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            ui.error!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                        Spacer(Modifier.height(16.dp))
                        TextButton(onClick = { viewModel.refresh() }) {
                            Text("Reintentar")
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(
                            ui.items,
                            key = { _, item -> item.url },
                        ) { index, item ->
                            MediaRow(
                                item = item,
                                imageLoader = imageLoader,
                                onOpen = {
                                    if (item.isDirectory) viewModel.openDirectory(item)
                                    else onPlayVideo(item.url)
                                },
                                onShare = {
                                    if (!item.isDirectory) shareItem = item
                                },
                                onDownload = {
                                    if (!item.isDirectory) {
                                        enqueueDownload(context, item.url, item.name)
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Descarga iniciada: ${item.name}")
                                        }
                                    }
                                },
                            )
                            if (index < ui.items.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.fillMaxWidth(),
                                    thickness = 1.dp,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                )
                            }
                        }
                    }
                    if (ui.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PadelHeaderBar(
    canGoUp: Boolean,
    onGoUp: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(188.dp)
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)),
    ) {
        Image(
            painter = painterResource(R.drawable.header_padel_hero),
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)),
            contentScale = ContentScale.Crop,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0F172A).copy(alpha = 0.35f),
                            Color.Transparent,
                            Color(0xFF0F172A).copy(alpha = 0.82f),
                        ),
                    ),
                ),
        )
        if (canGoUp) {
            IconButton(
                onClick = onGoUp,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(start = 4.dp, top = 4.dp)
                    .align(Alignment.TopStart),
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = Color.White,
                ),
            ) {
                Icon(Icons.Outlined.ArrowUpward, contentDescription = "Carpeta superior")
            }
        }
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .padding(top = 4.dp, end = 4.dp)
                .align(Alignment.TopEnd),
        ) {
            IconButton(
                onClick = onRefresh,
                colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White),
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Actualizar")
            }
            IconButton(
                onClick = onOpenSettings,
                colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White),
            ) {
                Icon(Icons.Default.Settings, contentDescription = "Configuración")
            }
        }
        Text(
            text = "Repeticiones",
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(
                    start = if (canGoUp) 52.dp else 16.dp,
                    top = 10.dp,
                ),
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
        )
    }
}

@Composable
private fun MediaRow(
    item: BrowserItem,
    imageLoader: ImageLoader,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDownload: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier = Modifier.width(128.dp),
        ) {
            if (item.isDirectory) {
                Box(
                    modifier = Modifier
                        .width(128.dp)
                        .height(72.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        tint = MaterialTheme.colorScheme.tertiary,
                    )
                }
            } else {
                val context = LocalContext.current
                // 🎾 OPTIMIZACIÓN: Tamaño reducido en request para menor consumo de red
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(item.url)
                        .size(256, 144)  // Reducido de 320x180
                        .crossfade(240)
                        .build(),
                    contentDescription = item.name,
                    imageLoader = imageLoader,
                    modifier = Modifier
                        .width(128.dp)
                        .height(72.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop,
                    loading = {
                        // 🎾 OPTIMIZACIÓN: Placeholder ultra-ligero
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 1.5.dp,
                            )
                        }
                    },
                    error = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Movie,
                                contentDescription = null,
                                modifier = Modifier.size(32.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                )
            }
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        if (!item.isDirectory) {
            Row {
                IconButton(onClick = onShare) {
                    Icon(
                        Icons.Default.Share,
                        contentDescription = "Compartir",
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                }
                IconButton(onClick = onDownload) {
                    Icon(
                        Icons.Default.Download,
                        contentDescription = "Descargar",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

private fun enqueueDownload(context: Context, url: String, filename: String) {
    val safeName = filename.replace(Regex("""[^\w.\- ]+"""), "_").trim().ifEmpty { "video.mp4" }
    val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    val request = DownloadManager.Request(Uri.parse(url))
        .setTitle(safeName)
        .setDescription("Video LAN")
        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, safeName)
    dm.enqueue(request)
}
