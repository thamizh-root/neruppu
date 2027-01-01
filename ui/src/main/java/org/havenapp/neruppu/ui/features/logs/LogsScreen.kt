/*
 * Copyright (C) 2026 thamizh-root
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.havenapp.neruppu.ui.features.logs

import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import coil.compose.rememberAsyncImagePainter
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.havenapp.neruppu.core.ui.theme.*
import org.havenapp.neruppu.domain.model.Event
import org.havenapp.neruppu.domain.model.SensorType
import org.havenapp.neruppu.domain.model.UploadStatus
import org.havenapp.neruppu.ui.R
import org.havenapp.neruppu.ui.components.ScreenHeader
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogsScreen(
    viewModel: LogsViewModel,
    onRequestDelete: () -> Unit
) {
    val pagingItems = viewModel.events.collectAsLazyPagingItems()
    val selectedFilter by viewModel.filter.collectAsState()
    val deleteState by viewModel.deleteState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }

    LaunchedEffect(deleteState.deleteMessage) {
        val message = deleteState.deleteMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = when (message) {
                LogsDeleteMessage.Success -> "Events and media cleared"
                is LogsDeleteMessage.Error -> message.text
            },
            duration = SnackbarDuration.Short
        )
        viewModel.clearDeleteMessage()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Neruppu.colors.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 4.dp)
        ) {
            ScreenHeader(title = "Events") {
                IconButton(onClick = { showDeleteDialog = true }) {
                    Icon(
                        Icons.Default.DeleteSweep,
                        contentDescription = "Clear all",
                        tint = Neruppu.colors.textSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            if (showDeleteDialog) {
                DeleteConfirmationDialog(
                    onConfirm = {
                        onRequestDelete()
                        showDeleteDialog = false
                    },
                    onDismiss = { showDeleteDialog = false }
                )
            }

            if (deleteState.showPasswordDialog) {
                DeletePasswordDialog(
                    password = password,
                    onPasswordChange = { password = it },
                    onConfirm = {
                        viewModel.clearLogs(password)
                        password = ""
                    },
                    onDismiss = {
                        viewModel.hidePasswordDialog()
                        password = ""
                    },
                    isLoading = deleteState.isDeleting
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EventTag("All", active = selectedFilter == "All", onClick = { viewModel.setFilter("All") })
                EventTag("Motion", active = selectedFilter == "Motion", onClick = { viewModel.setFilter("Motion") })
                EventTag("Sound", active = selectedFilter == "Sound", onClick = { viewModel.setFilter("Sound") })
                EventTag("Light", active = selectedFilter == "Light", onClick = { viewModel.setFilter("Light") })
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(pagingItems.itemCount) { index ->
                    pagingItems[index]?.let { event ->
                        EventItem(event)
                    }
                }

                pagingItems.apply {
                    if (loadState.refresh is LoadState.Loading) {
                        item {
                            Box(Modifier.fillParentMaxSize(), Alignment.Center) {
                                CircularProgressIndicator(color = Neruppu.colors.orange)
                            }
                        }
                    } else if (itemCount == 0) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillParentMaxSize()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.neruppu_brand_logo),
                                    contentDescription = null,
                                    tint = Neruppu.colors.border,
                                    modifier = Modifier.size(100.dp)
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                                Text(
                                    "No events recorded",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Neruppu.colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "When sensors are triggered during monitoring, events will be listed here.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Neruppu.colors.textSecondary,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EventTag(text: String, active: Boolean = false, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (active) Neruppu.colors.orange else Color.Transparent,
        border = if (active) null else BorderStroke(1.dp, Neruppu.colors.border),
        modifier = Modifier.height(36.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Text(
                text = text,
                color = if (active) Neruppu.colors.onOrange else Neruppu.colors.textSecondary,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}

@Composable
fun EventItem(event: Event) {
    var expanded by remember { mutableStateOf(false) }
    val timeFormatter = DateTimeFormatter.ofPattern("hh:mm a").withZone(ZoneId.systemDefault())
    val (color, icon) = when (event.sensorType) {
        SensorType.CAMERA_MOTION -> Neruppu.colors.orange to Icons.Default.CameraAlt
        SensorType.MICROPHONE -> Neruppu.colors.blue to Icons.Default.Mic
        SensorType.LIGHT -> Neruppu.colors.amber to Icons.Default.WbSunny
        else -> Neruppu.colors.green to Icons.Default.OpenWith
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Neruppu.colors.surface, RoundedCornerShape(12.dp))
            .border(0.5.dp, Neruppu.colors.border, RoundedCornerShape(12.dp))
            .clickable { expanded = !expanded }
            .animateContentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(color.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when(event.sensorType) {
                        SensorType.CAMERA_MOTION -> "Motion detected"
                        SensorType.MICROPHONE -> "Loud noise burst"
                        SensorType.LIGHT -> "Light change"
                        else -> event.sensorType.name
                    },
                    color = Neruppu.colors.textPrimary,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = timeFormatter.format(event.timestamp),
                        color = Neruppu.colors.textSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (event.mediaUri != null) {
                        IconIndicator(Icons.Default.Image, Neruppu.colors.orange)
                    } else if (event.audioUri != null) {
                        IconIndicator(Icons.Default.AudioFile, Neruppu.colors.blue)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    when (event.uploadStatus) {
                        UploadStatus.PENDING -> IconIndicator(Icons.Default.Schedule, Neruppu.colors.amber)
                        UploadStatus.UPLOADED -> IconIndicator(Icons.Default.CheckCircle, Neruppu.colors.green)
                        UploadStatus.FAILED -> IconIndicator(Icons.Default.Error, Neruppu.colors.red)
                    }
                }
            }

            IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(24.dp)) {
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = Neruppu.colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (expanded) {
            val mediaExists = event.mediaUri?.let { File(Uri.parse(it).path ?: "").exists() } ?: false
            val audioExists = event.audioUri?.let { File(Uri.parse(it).path ?: "").exists() } ?: false

            if (mediaExists && event.mediaUri != null) {
                Image(
                    painter = rememberAsyncImagePainter(event.mediaUri),
                    contentDescription = "Event Photo",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Neruppu.colors.mediaBackground),
                    contentScale = ContentScale.Fit
                )
                Spacer(modifier = Modifier.height(12.dp))
            } else if (event.mediaUri != null && event.uploadStatus == UploadStatus.UPLOADED && !mediaExists) {
                DeletedMediaPlaceholder("Image uploaded and deleted locally")
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (audioExists && event.audioUri != null) {
                AudioPlayer(uriString = event.audioUri!!)
                Spacer(modifier = Modifier.height(12.dp))
            } else if (event.audioUri != null && event.uploadStatus == UploadStatus.UPLOADED && !audioExists) {
                DeletedMediaPlaceholder("Audio uploaded and deleted locally")
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (event.sensorType == SensorType.MICROPHONE) {
                Waveform(color = Neruppu.colors.blue)
                Spacer(modifier = Modifier.height(8.dp))
            }

            val detailMeta = when(event.sensorType) {
                SensorType.CAMERA_MOTION -> "High confidence motion detected via CameraX analysis."
                SensorType.MICROPHONE -> "Sound level exceeded threshold."
                SensorType.LIGHT -> "Ambient light shifted significantly."
                else -> "Sensor trigger event."
            }
            Text(detailMeta, color = Neruppu.colors.textSecondary, style = MaterialTheme.typography.bodySmall)

            Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (event.mediaUri != null || event.audioUri != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (event.mediaUri != null) {
                            Icon(Icons.Default.Image, null, modifier = Modifier.size(14.dp), tint = Neruppu.colors.orange)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Photo", color = Neruppu.colors.textSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                        if (event.audioUri != null) {
                            Icon(Icons.Default.AudioFile, null, modifier = Modifier.size(14.dp), tint = Neruppu.colors.blue)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Audio", color = Neruppu.colors.textSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                when (event.uploadStatus) {
                    UploadStatus.PENDING -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Schedule, null, modifier = Modifier.size(14.dp), tint = Neruppu.colors.amber)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pending upload", color = Neruppu.colors.textSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    UploadStatus.UPLOADED -> {
                        val targetText = when (event.uploadTarget) {
                            "TELEGRAM" -> "Uploaded to Telegram"
                            "MATRIX" -> "Uploaded to Matrix"
                            else -> "Uploaded"
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CloudDone, null, modifier = Modifier.size(14.dp), tint = Neruppu.colors.green)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(targetText, color = Neruppu.colors.textSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    UploadStatus.FAILED -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Error, null, modifier = Modifier.size(14.dp), tint = Neruppu.colors.red)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Upload failed", color = Neruppu.colors.textSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AudioPlayer(uriString: String) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(false) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var duration by remember { mutableIntStateOf(0) }
    var currentPosition by remember { mutableIntStateOf(0) }
    var isReleased by remember { mutableStateOf(false) }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            val mp = mediaPlayer
            if (mp != null && mp.isPlaying) {
                currentPosition = mp.currentPosition
            } else if (mp != null && !mp.isPlaying) {
                break
            }
            delay(100)
        }
    }

    DisposableEffect(uriString) {
        onDispose {
            isReleased = true
            try {
                mediaPlayer?.release()
            } catch (_: Exception) {
            }
            mediaPlayer = null
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = Neruppu.colors.surfaceMuted,
                shape = RoundedCornerShape(24.dp)
            )
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        IconButton(
            onClick = {
                if (isPlaying) {
                    mediaPlayer?.pause()
                    isPlaying = false
                } else {
                    try {
                        if (mediaPlayer == null) {
                            val uri = Uri.parse(uriString)
                            val contentUri = if (uri.scheme == "file") {
                                val file = File(uri.path ?: "")
                                FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    file
                                )
                            } else {
                                uri
                            }
                            val player = MediaPlayer().apply {
                                setDataSource(context, contentUri)
                                setOnPreparedListener {
                                    if (!isReleased && mediaPlayer == this@apply) {
                                        duration = this.duration
                                        start()
                                        isPlaying = true
                                    }
                                }
                                setOnCompletionListener {
                                    isPlaying = false
                                    currentPosition = 0
                                    seekTo(0)
                                }
                                setOnErrorListener { _, _, _ ->
                                    isReleased = true
                                    try {
                                        release()
                                    } catch (_: Exception) {
                                    }
                                    mediaPlayer = null
                                    true
                                }
                                prepareAsync()
                            }
                            mediaPlayer = player
                        } else if (!isReleased) {
                            mediaPlayer?.start()
                            isPlaying = true
                        }
                    } catch (e: Exception) {
                        Log.e("LogsScreen", "Error playing audio", e)
                        try {
                            mediaPlayer?.release()
                        } catch (_: Exception) {
                        }
                        mediaPlayer = null
                    }
                }
            },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = null,
                tint = Neruppu.colors.textSecondary,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.width(4.dp))

        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            Slider(
                value = if (duration > 0) currentPosition.toFloat() else 0f,
                onValueChange = {
                    currentPosition = it.toInt()
                    mediaPlayer?.seekTo(it.toInt())
                },
                valueRange = 0f..(if (duration > 0) duration.toFloat() else 1f),
                modifier = Modifier.fillMaxWidth().height(32.dp),
                colors = SliderDefaults.colors(
                    thumbColor = Neruppu.colors.green,
                    activeTrackColor = Neruppu.colors.green,
                    inactiveTrackColor = Neruppu.colors.border
                )
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = formatTime(if (isPlaying) currentPosition else duration),
            fontSize = 11.sp,
            color = Neruppu.colors.textSecondary,
            modifier = Modifier.padding(end = 8.dp)
        )
    }
}

fun formatTime(ms: Int): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}

@Composable
fun DeleteConfirmationDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Clear all events and media?",
                style = MaterialTheme.typography.headlineSmall,
                color = Neruppu.colors.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "This will permanently remove all recorded security events and their media files from this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neruppu.colors.textSecondary
                )
                Text(
                    "A configured delete password must be verified before anything is removed.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neruppu.colors.textPrimary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = Neruppu.colors.red),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Continue", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Neruppu.colors.textSecondary)
            }
        },
        containerColor = Neruppu.colors.surfaceElevated,
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
fun DeletePasswordDialog(
    password: String,
    onPasswordChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isLoading: Boolean
) {
    AlertDialog(
        onDismissRequest = if (isLoading) { {} } else onDismiss,
        title = {
            Text(
                "Verify delete password",
                style = MaterialTheme.typography.headlineSmall,
                color = Neruppu.colors.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Enter the delete password to remove all events and media files.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neruppu.colors.textSecondary
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    label = { Text("Delete password", color = Neruppu.colors.textSecondary) },
                    singleLine = true,
                    enabled = !isLoading,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Neruppu.colors.textPrimary,
                        unfocusedTextColor = Neruppu.colors.textPrimary,
                        cursorColor = Neruppu.colors.orange,
                        focusedBorderColor = Neruppu.colors.orange,
                        unfocusedBorderColor = Neruppu.colors.border,
                        unfocusedContainerColor = Neruppu.colors.surfaceElevated,
                        focusedContainerColor = Neruppu.colors.surfaceElevated
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = password.isNotBlank() && !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = Neruppu.colors.orange),
                shape = RoundedCornerShape(8.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Neruppu.colors.onOrange,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Clear All", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading
            ) {
                Text("Cancel", color = Neruppu.colors.textSecondary)
            }
        },
        containerColor = Neruppu.colors.surfaceElevated,
        shape = RoundedCornerShape(16.dp)
    )
}

@Preview(showBackground = true)
@Composable
fun LogsScreenPreview() {
}

@Preview(showBackground = true)
@Composable
fun LogsScreenEmptyPreview() {
}

@Preview
@Composable
fun DeleteConfirmationDialogPreview() {
    NeruppuTheme {
        DeleteConfirmationDialog(onConfirm = {}, onDismiss = {})
    }
}

@Composable
fun DeletedMediaPlaceholder(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(Neruppu.colors.surfaceMuted, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = Icons.Default.CloudDone,
            contentDescription = null,
            tint = Neruppu.colors.textSecondary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            color = Neruppu.colors.textSecondary,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
fun IconIndicator(icon: ImageVector, tint: Color) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .background(tint.copy(alpha = 0.12f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
fun Waveform(color: Color) {
    Row(
        modifier = Modifier
            .padding(vertical = 8.dp)
            .height(20.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val heights = listOf(4, 9, 16, 18, 11, 7, 14, 6, 3)
        heights.forEach { h ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(h.dp)
                    .background(color, RoundedCornerShape(2.dp))
            )
        }
    }
}
