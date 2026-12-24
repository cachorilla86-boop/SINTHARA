package com.sinthara.studio

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.transformer.*
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Composition as TransformerComposition
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.Presentation
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.ui.AspectRatioFrameLayout
import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay

private val Bg = Color(0xFF0B0C12)
private val Panel = Color(0xFF191B25)
private val Accent = Color(0xFF9B72FF)
private val Muted = Color(0xFF9295A5)

class MainActivity : ComponentActivity() {
    private var player: ExoPlayer? = null

    private val pickVideo =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                player?.setMediaItem(MediaItem.fromUri(uri))
                player?.prepare()
                player?.playWhenReady = true
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        player = ExoPlayer.Builder(this).build()

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Bg,
                    surface = Panel,
                    primary = Accent
                )
            ) {
                StudioScreen(
                    onImport = { pickVideo.launch("video/*") },
                    player = player
                )
            }
        }
    }

    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun StudioScreen(onImport: () -> Unit, player: ExoPlayer?) {
    val context = LocalContext.current
    var exportRunning by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf("Editar") }
    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(0f) }
    var aspectPreset by remember { mutableStateOf("Original") }
    var zoom by remember { mutableFloatStateOf(1f) }
    var rotation by remember { mutableFloatStateOf(0f) }

    val outputAspect = when (aspectPreset) {
        "9:16" -> 9f / 16f
        "16:9" -> 16f / 9f
        "1:1" -> 1f
        "4:5" -> 4f / 5f
        else -> 0f
    }
    var trimStartMs by remember { mutableLongStateOf(0L) }
    var trimEndMs by remember { mutableLongStateOf(0L) }
    var currentPosition by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }
    val splitPoints = remember { mutableStateListOf<Long>() }

    LaunchedEffect(player) {
        while (true) {
            currentPosition = player?.currentPosition?.coerceAtLeast(0L) ?: 0L
            duration = player?.duration?.takeIf { it > 0L } ?: 0L
            isPlaying = player?.isPlaying == true
            delay(250)
        }
    }

    LaunchedEffect(duration) {
        if (duration > 0L) {
            trimStartMs = 0L
            trimEndMs = duration
        }
    }

   LaunchedEffect(player, brightness, contrast) {
    if (player == null || player.mediaItemCount == 0) {
        return@LaunchedEffect
    }

    delay(300)

    player.setVideoEffects(
        listOf(
            Brightness(brightness),
            Contrast(contrast)
        )
    )
} 

    Column(
        Modifier
            .fillMaxSize()
            .background(Bg)
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "SINTHARA",
                    color = Color.White,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    "NEURAL INTELLIGENCE ENGINE",
                    color = Accent,
                    fontSize = 9.sp,
                    letterSpacing = 1.5.sp
                )
            }
            Text(
                "4K",
                color = Color.White,
                modifier = Modifier
                    .background(Panel, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                if (exportRunning) "Exportando..." else "Exportar",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(Accent, RoundedCornerShape(10.dp))
                    .clickable(enabled = !exportRunning) {
                        val inputUri = player?.currentMediaItem?.localConfiguration?.uri
                        if (inputUri == null) {
                            Toast.makeText(context, "Primero importa un video", Toast.LENGTH_SHORT).show()
                        } else {
                            exportRunning = true
                            val outputFile = File(context.cacheDir, "SINTHARA_${System.currentTimeMillis()}.mp4")
                            val listener = object : Transformer.Listener {
                                override fun onCompleted(composition: TransformerComposition, result: ExportResult) {
                                    try {
                                        val values = ContentValues().apply {
                                            put(MediaStore.MediaColumns.DISPLAY_NAME, outputFile.name)
                                            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/SINTHARA")
                                                put(MediaStore.MediaColumns.IS_PENDING, 1)
                                            }
                                        }
                                        val savedUri = context.contentResolver.insert(
                                            MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values
                                        ) ?: throw Exception("No se pudo crear el archivo")
                                        context.contentResolver.openOutputStream(savedUri)?.use { output ->
                                            outputFile.inputStream().use { input -> input.copyTo(output) }
                                        } ?: throw Exception("No se pudo guardar el video")
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                            context.contentResolver.update(
                                                savedUri,
                                                ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) },
                                                null, null
                                            )
                                        }
                                        Toast.makeText(context, "Video exportado en Películas/SINTHARA", Toast.LENGTH_LONG).show()
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Error al guardar: ${e.message}", Toast.LENGTH_LONG).show()
                                    } finally {
                                        outputFile.delete()
                                        exportRunning = false
                                    }
                                }

                                override fun onError(
                                    composition: TransformerComposition,
                                    result: ExportResult,
                                    exception: ExportException
                                ) {
                                    outputFile.delete()
                                    exportRunning = false
                                    Toast.makeText(context, "Error de exportación: ${exception.message}", Toast.LENGTH_LONG).show()
                                }
                            }

                            try {
                                val transformer = Transformer.Builder(context)
                                    .addListener(listener)
                                    .build()

                                val cutBoundaries = (
                                    listOf(trimStartMs) +
                                    splitPoints
                                        .filter { it > trimStartMs && it < trimEndMs }
                                        .distinct()
                                        .sorted() +
                                    listOf(trimEndMs)
                                )

                                val videoEffects =
                                    mutableListOf<androidx.media3.common.Effect>()

                                videoEffects.add(Brightness(brightness))
                                videoEffects.add(Contrast(contrast))
                                videoEffects.add(
                                    ScaleAndRotateTransformation.Builder()
                                        .setScale(zoom, zoom)
                                        .setRotationDegrees(rotation)
                                        .build()
                                )

                                if (outputAspect > 0f) {
                                    videoEffects.add(
                                        Presentation.createForAspectRatio(
                                            outputAspect,
                                            Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
                                        )
                                    )
                                }

                                val exportEffects = Effects(
                                    emptyList(),
                                    videoEffects
                                )

                                val segments = cutBoundaries
                                    .zipWithNext()
                                    .filter { (start, end) -> end - start >= 100L }
                                    .map { (start, end) ->
                                        val segmentMediaItem = MediaItem.Builder()
                                            .setUri(inputUri)
                                            .setClippingConfiguration(
                                                MediaItem.ClippingConfiguration.Builder()
                                                    .setStartPositionMs(start)
                                                    .setEndPositionMs(end)
                                                    .build()
                                            )
                                            .build()

                                        EditedMediaItem.Builder(segmentMediaItem)
                                            .setEffects(exportEffects)
                                            .build()
                                    }

                                if (segments.isEmpty()) {
                                    throw IllegalArgumentException(
                                        "No hay segmentos validos para exportar."
                                    )
                                }

                                val videoSequence =
                                    EditedMediaItemSequence.Builder(segments)
                                        .experimentalSetForceAudioTrack(true)
                                        .experimentalSetForceVideoTrack(true)
                                        .build()

                                val composition =
                                    TransformerComposition.Builder(videoSequence).build()

                                transformer.start(composition, outputFile.absolutePath)
                                Toast.makeText(context, "Exportación iniciada", Toast.LENGTH_SHORT).show()
                            } catch (e: Exception) {
                                exportRunning = false
                                Toast.makeText(context, "No se pudo iniciar: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 9.dp)
            )
        }

        Box(
            Modifier
                .fillMaxWidth()
                .height(230.dp)
                .background(Color(0xFF05060A), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (player != null && player.mediaItemCount > 0) {
                AndroidView(
                    factory = { context ->
                        PlayerView(context).apply {
                            this.player = player
                            useController = false
                            resizeMode = if (aspectPreset == "Original") {
                                AspectRatioFrameLayout.RESIZE_MODE_FIT
                            } else {
                                AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            }
                        }
                    },
                    update = { it.player = player },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            rotationZ = rotation
                        }
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Movie,
                        null,
                        tint = Accent,
                        modifier = Modifier.size(44.dp)
                    )
                    Text("Tu próxima creación comienza aquí", color = Color.White)
                    Text(
                        "Importa un video para comenzar",
                        color = Muted,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(formatTime(currentPosition), color = Color.White, fontSize = 12.sp)
            Text("VISTA PREVIA", color = Muted, fontSize = 10.sp)
            Text(formatTime(duration), color = Color.White, fontSize = 12.sp)
        }

        Slider(
            value = if (duration > 0L)
                currentPosition.toFloat().coerceIn(0f, duration.toFloat())
            else 0f,
            onValueChange = {
                currentPosition = it.toLong()
                player?.seekTo(currentPosition)
            },
            valueRange = 0f..duration.toFloat().coerceAtLeast(1f),
            enabled = duration > 0L,
            colors = SliderDefaults.colors(
                thumbColor = Accent,
                activeTrackColor = Accent
            )
        )

        Column(
            Modifier
                .fillMaxWidth()
                .background(Panel, RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "FORMATO Y ENCUADRE",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                listOf("Original", "9:16", "16:9").forEach { preset ->
                    FilterChip(
                        selected = aspectPreset == preset,
                        onClick = { aspectPreset = preset },
                        label = { Text(preset, fontSize = 11.sp) }
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                listOf("1:1", "4:5").forEach { preset ->
                    FilterChip(
                        selected = aspectPreset == preset,
                        onClick = { aspectPreset = preset },
                        label = { Text(preset, fontSize = 11.sp) }
                    )
                }

                OutlinedButton(
                    onClick = {
                        rotation = (rotation + 90f) % 360f
                    }
                ) {
                    Icon(Icons.Default.RotateRight, contentDescription = null)
                    Text("Girar")
                }
            }

            Text(
                "ZOOM: ${"%.1f".format(zoom)}x",
                color = Accent,
                fontSize = 12.sp
            )

            Slider(
                value = zoom,
                onValueChange = { zoom = it },
                valueRange = 1f..2.5f,
                colors = SliderDefaults.colors(
                    thumbColor = Accent,
                    activeTrackColor = Accent
                )
            )

            Text(
                "Los cambios de formato, zoom y rotación se aplican al exportar.",
                color = Muted,
                fontSize = 10.sp
            )
        }

        if (duration > 1000L) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Panel, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text("RECORTE DEL VIDEO", color = Color.White, fontWeight = FontWeight.Bold)
                Text("Inicio: ${formatTime(trimStartMs)}", color = Accent, fontSize = 12.sp)
                Slider(
                    value = trimStartMs.toFloat().coerceIn(
                        0f, (trimEndMs - 500L).coerceAtLeast(0L).toFloat()
                    ),
                    onValueChange = {
                        trimStartMs = it.toLong().coerceAtMost(
                            (trimEndMs - 500L).coerceAtLeast(0L)
                        )
                    },
                    valueRange = 0f..duration.toFloat()
                )
                Text("Final: ${formatTime(trimEndMs)}", color = Accent, fontSize = 12.sp)
                Slider(
                    value = trimEndMs.toFloat().coerceIn(
                        (trimStartMs + 500L).toFloat(), duration.toFloat()
                    ),
                    onValueChange = {
                        trimEndMs = it.toLong().coerceAtLeast(
                            (trimStartMs + 500L).coerceAtMost(duration)
                        )
                    },
                    valueRange = 0f..duration.toFloat()
                )
                Text(
                    "Se exportará únicamente el tramo seleccionado.",
                    color = Muted,
                    fontSize = 10.sp
                )
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    if (isPlaying) player?.pause() else player?.play()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Accent),
                enabled = (player?.mediaItemCount ?: 0) > 0
            ) {
                Icon(
                    if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = null
                )
                Text(if (isPlaying) "Pausar" else "Reproducir")
            }

            OutlinedButton(
                onClick = {
                    if (duration > 0L && currentPosition < duration) {
                        if (splitPoints.none { kotlin.math.abs(it - currentPosition) < 300L }) {
                            splitPoints.add(currentPosition)
                        }
                    }
                },
                enabled = duration > 0L
            ) {
                Icon(Icons.Default.ContentCut, contentDescription = null)
                Text("Marcar división")
            }
        }

        Column(
            Modifier
                .fillMaxWidth()
                .background(Panel, RoundedCornerShape(14.dp))
                .padding(12.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "LÍNEA DE TIEMPO",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "${splitPoints.size} marcadores",
                    color = Accent,
                    fontSize = 11.sp
                )
            }

            Spacer(Modifier.height(12.dp))
            Track("VIDEO", listOf(Color(0xFF6550A8), Color(0xFF8065C9), Color(0xFF6550A8)))
            Spacer(Modifier.height(7.dp))
            Track("AUDIO", listOf(Color(0xFF267F83), Color(0xFF267F83)))
            Spacer(Modifier.height(7.dp))
            Track("TEXTO", listOf(Color(0xFF9A6A39)))

            if (splitPoints.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text("PUNTOS DE EDICIÓN", color = Muted, fontSize = 10.sp)
                splitPoints.sorted().forEachIndexed { index, point ->
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${index + 1}. ${formatTime(point)}",
                            color = Color.White,
                            modifier = Modifier.weight(1f),
                            fontSize = 12.sp
                        )
                        Text(
                            "Eliminar",
                            color = Accent,
                            modifier = Modifier.clickable {
                                splitPoints.remove(point)
                            }.padding(6.dp),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        if (selected == "IA") {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Panel, RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Text(
                    "RESTAURACIÓN INTELIGENTE",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                Text("ILUMINACIÓN / BRILLO", color = Muted, fontSize = 11.sp)
                Slider(
                    value = brightness + 1f,
                    onValueChange = { brightness = it - 1f },
                    valueRange = 0f..2f,
                    colors = SliderDefaults.colors(
                        thumbColor = Accent,
                        activeTrackColor = Accent
                    )
                )
                Text("CONTRASTE", color = Muted, fontSize = 11.sp)
                Slider(
                    value = contrast + 1f,
                    onValueChange = { contrast = it - 1f },
                    valueRange = 0f..2f,
                    colors = SliderDefaults.colors(
                        thumbColor = Accent,
                        activeTrackColor = Accent
                    )
                )
                Text(
                    "Los ajustes se aplican a la vista previa y a la exportación.",
                    color = Muted,
                    fontSize = 10.sp
                )
            }
        }

        if (selected == "Creator") {
            CreatorStudioPanel(context)
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            Tool("Importar", Icons.Default.Add, selected == "Importar") {
                selected = "Importar"
                onImport()
            }
            Tool("Editar", Icons.Default.ContentCut, selected == "Editar") {
                selected = "Editar"
            }
            Tool("Audio", Icons.Default.MusicNote, selected == "Audio") {
                selected = "Audio"
            }
            Tool("Texto", Icons.Default.Title, selected == "Texto") {
                selected = "Texto"
            }
            Tool("IA", Icons.Default.AutoAwesome, selected == "IA") {
                selected = "IA"
            }
            Tool("Creator", Icons.Default.VideoLibrary, selected == "Creator") {
                selected = "Creator"
            }
        }
    }
}

@Composable
private fun CreatorStudioPanel(context: android.content.Context) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Panel, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "CREATOR STUDIO",
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Black
        )
        Text(
            "CENTRO DE CREACIÓN AUDIOVISUAL",
            color = Accent,
            fontSize = 10.sp
        )

        CreatorActionCard(
            "Teleprompter",
            "Guiones y desplazamiento automático",
            Icons.Default.Description,
            context
        )
        CreatorActionCard(
            "Cámara y grabación",
            "Captura de video y voz",
            Icons.Default.Videocam,
            context
        )
        CreatorActionCard(
            "Texto a voz",
            "Narraciones con voces e idiomas",
            Icons.Default.RecordVoiceOver,
            context
        )
        CreatorActionCard(
            "Imágenes IA",
            "Creación y restauración visual",
            Icons.Default.Image,
            context
        )
        CreatorActionCard(
            "Video IA",
            "Escenas, referencias y continuidad",
            Icons.Default.Movie,
            context
        )
        CreatorActionCard(
            "Estudio de audio",
            "Limpieza, voz y mezcla",
            Icons.Default.GraphicEq,
            context
        )
        CreatorActionCard(
            "Redes sociales",
            "Compartir y preparar publicaciones",
            Icons.Default.Share,
            context
        )
    }
}

@Composable
private fun CreatorActionCard(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    context: android.content.Context
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Bg, RoundedCornerShape(12.dp))
            .clickable {
                Toast.makeText(
                    context,
                    "$title: módulo pendiente de integración",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = title, tint = Accent)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold)
            Text(description, color = Muted, fontSize = 11.sp)
        }
    }
}

private fun formatTime(ms: Long): String {
    val seconds = ms / 1000
    return "%02d:%02d".format(seconds / 60, seconds % 60)
}

@Composable
private fun Track(label: String, blocks: List<Color>) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Muted, fontSize = 8.sp, modifier = Modifier.width(42.dp))
        Row(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            blocks.forEachIndexed { i, color ->
                Box(
                    Modifier
                        .weight(if (i == 1) 1.3f else 1f)
                        .height(25.dp)
                        .background(color, RoundedCornerShape(5.dp))
                )
            }
        }
    }
}

@Composable
private fun Tool(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick).padding(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = if (active) Accent else Muted)
        Text(label, color = if (active) Color.White else Muted, fontSize = 9.sp)
    }
}
