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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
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
    var selected by remember { mutableStateOf("Editar") }
    var intensity by remember { mutableFloatStateOf(0.55f) }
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
                "Exportar",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(Accent, RoundedCornerShape(10.dp))
                    .clickable {
                        Toast.makeText(
                            context,
                            "La exportación se integrará en la siguiente etapa",
                            Toast.LENGTH_SHORT
                        ).show()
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
                        }
                    },
                    update = { it.player = player },
                    modifier = Modifier.fillMaxSize()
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
                Text("Intensidad de mejora", color = Muted, fontSize = 11.sp)
                Slider(
                    value = intensity,
                    onValueChange = { intensity = it },
                    colors = SliderDefaults.colors(
                        thumbColor = Accent,
                        activeTrackColor = Accent
                    )
                )
                Text(
                    "Motor de restauración IA pendiente de integración.",
                    color = Muted,
                    fontSize = 10.sp
                )
            }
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
