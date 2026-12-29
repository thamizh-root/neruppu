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

import android.Manifest
import android.content.ClipData
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.media.MediaFormat
import android.media.MediaExtractor
import android.media.MediaCodec
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.util.Log
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import coil.compose.rememberAsyncImagePainter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import org.havenapp.neruppu.core.ui.theme.*
import org.havenapp.neruppu.domain.model.Event
import org.havenapp.neruppu.domain.model.EvidenceItem
import org.havenapp.neruppu.domain.model.EvidenceKind
import org.havenapp.neruppu.domain.model.MediaDeletionReason
import org.havenapp.neruppu.domain.model.SensorType
import org.havenapp.neruppu.domain.model.UploadStatus
import org.havenapp.neruppu.ui.R
import org.havenapp.neruppu.ui.components.ScreenHeader
import java.io.File
import java.nio.ByteOrder
import java.util.Locale
import java.time.Instant
import java.time.LocalDate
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
    val totalEventCount by viewModel.eventCount.collectAsState(initial = 0)
    val eventCounts by viewModel.eventCounts.collectAsState(initial = EventCounts())
    val selectedEvidenceFilter by viewModel.evidenceFilter.collectAsState()
    val evidence by viewModel.evidence.collectAsState(initial = emptyList())
    val allEvidence by viewModel.allEvidence.collectAsState(initial = emptyList())
    val deleteState by viewModel.deleteState.collectAsState()
    val exportMessage by viewModel.exportMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var selectedSection by remember { mutableStateOf("Events") }
    val context = LocalContext.current
    var pendingExport by remember { mutableStateOf<List<Pair<String, EvidenceKind>>?>(null) }
    val storagePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingExport
        pendingExport = null
        if (pending != null) {
            if (granted) viewModel.exportToGallery(pending)
            else viewModel.reportExportPermissionDenied()
        }
    }

    fun requestExportItems(items: List<Pair<String, EvidenceKind>>) {
        if (items.isEmpty()) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pendingExport = items
            storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            viewModel.exportToGallery(items)
        }
    }

    fun requestExport(uri: String, kind: EvidenceKind) {
        requestExportItems(listOf(uri to kind))
    }

    fun shareMediaList(items: List<Pair<String, EvidenceKind>>) {
        if (items.isEmpty()) return
        try {
            val resolved = items.map { (uri, kind) ->
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(uri)) to kind
            }
            val shareIntent = when {
                resolved.size == 1 -> {
                    val (contentUri, kind) = resolved.first()
                    Intent(Intent.ACTION_SEND).apply {
                        type = when (kind) {
                            EvidenceKind.PHOTO -> "image/jpeg"
                            EvidenceKind.VIDEO -> "video/mp4"
                            EvidenceKind.AUDIO -> "audio/mp4"
                        }
                        putExtra(Intent.EXTRA_STREAM, contentUri)
                        clipData = ClipData.newUri(context.contentResolver, "evidence", contentUri)
                    }
                }
                else -> {
                    val allPhotos = resolved.all { it.second == EvidenceKind.PHOTO }
                    val allVideos = resolved.all { it.second == EvidenceKind.VIDEO }
                    Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                        type = when {
                            allPhotos -> "image/*"
                            allVideos -> "video/*"
                            else -> "*/*"
                        }
                        putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(resolved.map { it.first }))
                        clipData = ClipData.newUri(context.contentResolver, "evidence", resolved.first().first).apply {
                            resolved.drop(1).forEach { (uri, _) -> addItem(ClipData.Item(uri)) }
                        }
                    }
                }
            }
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(
                Intent.createChooser(shareIntent, "Share evidence").apply {
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            )
        } catch (e: Exception) {
            Log.e("LogsScreen", "Error sharing media", e)
            viewModel.reportShareFailure()
        }
    }

    fun shareMedia(uri: String, kind: EvidenceKind) {
        shareMediaList(listOf(uri to kind))
    }

    LaunchedEffect(exportMessage) {
        val message = exportMessage ?: return@LaunchedEffect
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        viewModel.clearExportMessage()
    }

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
        containerColor = BackgroundPrimary,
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
                        tint = TextSecondary,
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
                        viewModel.submitCode(password)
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
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EventTag(
                    text = "Events",
                    active = selectedSection == "Events",
                    onClick = { selectedSection = "Events" }
                )
                EventTag(
                    text = "Evidence",
                    active = selectedSection == "Evidence",
                    onClick = { selectedSection = "Evidence" }
                )
            }

            if (selectedSection == "Events") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 4.dp)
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
            Text(
                text = buildString {
                    append(if (eventCounts.all == 1) "1 event" else "${eventCounts.all} events")
                    append(" · ${eventCounts.motion} motion")
                    append(" · ${eventCounts.sound} sound")
                    append(" · ${eventCounts.light} light")
                },
                color = TextSecondary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            val eventsListState = rememberLazyListState()
            val density = LocalDensity.current
            var eventsItemHeightPx by remember { mutableStateOf<Float?>(null) }
            LaunchedEffect(eventsListState, pagingItems.itemCount) {
                if (eventsItemHeightPx == null && pagingItems.itemCount > 2) {
                    val sizes = snapshotFlow { eventsListState.layoutInfo.visibleItemsInfo.map { it.size } }
                        .filter { it.size >= 3 }
                        .first()
                    val median = sizes.sorted()[sizes.size / 2].toFloat()
                    val spacingPx = with(density) { 10.dp.toPx() }
                    eventsItemHeightPx = median + spacingPx
                }
            }
            val eventsContentHeightPx = eventsItemHeightPx?.let {
                it * maxOf(totalEventCount, pagingItems.itemCount) + with(density) { 24.dp.toPx() }
            }
            Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = eventsListState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(pagingItems.itemCount) { index ->
                    pagingItems[index]?.let { event ->
                        val zone = ZoneId.systemDefault()
                        val eventDate = event.timestamp.atZone(zone).toLocalDate()
                        val previousDate = if (index > 0) {
                            pagingItems[index - 1]?.timestamp?.atZone(zone)?.toLocalDate()
                        } else null
                        Column {
                            if (eventDate != previousDate) {
                                EvidenceDateHeader(eventDate)
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                            EventItem(
                                event = event,
                                onExportMedia = ::requestExport,
                                onShareMedia = ::shareMedia
                            )
                        }
                    }
                }

                pagingItems.apply {
                    if (loadState.refresh is LoadState.Loading) {
                        item {
                            Box(Modifier.fillParentMaxSize(), Alignment.Center) {
                                CircularProgressIndicator(color = NeruppuOrange)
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
                                    tint = BorderTertiary,
                                    modifier = Modifier.size(100.dp)
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                                Text(
                                    "No events recorded",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "When sensors are triggered during monitoring, events will be listed here.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }
                }
            }
                EvidenceScrollbar(
                    listState = eventsListState,
                    contentHeightPx = eventsContentHeightPx,
                    averageItemHeightPx = eventsItemHeightPx,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .width(44.dp)
                        .padding(end = 20.dp)
                )
            }
            } else {
                EvidenceSection(
                    evidence = evidence,
                    allEvidence = allEvidence,
                    selectedFilter = selectedEvidenceFilter,
                    onFilterChange = { viewModel.setEvidenceFilter(it) },
                    onExportMedia = ::requestExport,
                    onShareMedia = ::shareMedia,
                    onExportItems = { items -> requestExportItems(items.map { it.uri to it.kind }) },
                    onShareItems = { items -> shareMediaList(items.map { it.uri to it.kind }) },
                    onDeleteItems = { items -> viewModel.deleteEvidenceItems(items) }
                )
            }
        }
    }
}

private fun EvidenceItem.selectionKey(): String = "$eventId:${kind.name}:$uri"

private data class EvidenceDay(
    val date: LocalDate,
    val items: List<IndexedValue<EvidenceItem>>
)

private data class ScrollbarMetrics(
    val thumbTop: Float,
    val thumbHeight: Float,
    val viewportHeight: Float,
    val maxScroll: Float
)

private fun evidenceDateLabel(date: LocalDate, today: LocalDate = LocalDate.now()): String {
    if (date == today) return "Today"
    if (date == today.minusDays(1)) return "Yesterday"
    val pattern = if (date.year == today.year) "EEEE d MMMM" else "EEEE d MMMM yyyy"
    return date.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
}

private fun evidenceItemDateTimeLabel(instant: Instant, context: android.content.Context): String {
    val time = android.text.format.DateFormat.getTimeFormat(context).format(java.util.Date.from(instant))
    val zone = ZoneId.systemDefault()
    val date = instant.atZone(zone).toLocalDate()
    val today = LocalDate.now()
    if (date == today) return time
    val pattern = if (date.year == today.year) "d MMM" else "d MMM yyyy"
    val day = date.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
    return "$day $time"
}

@Composable
private fun EvidenceDateHeader(date: LocalDate) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(BackgroundPrimary)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = evidenceDateLabel(date),
            color = TextPrimary,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun EvidenceScrollbar(
    listState: LazyListState,
    modifier: Modifier = Modifier,
    contentHeightPx: Float? = null,
    averageItemHeightPx: Float? = null
) {
    val minThumbPx = with(LocalDensity.current) { 24.dp.toPx() }
    var dragging by remember { mutableStateOf(false) }
    val firstVisibleIndex = listState.firstVisibleItemIndex
    val firstVisibleOffset = listState.firstVisibleItemScrollOffset
    val info = listState.layoutInfo
    val visible = info.visibleItemsInfo
    val metrics = if (info.totalItemsCount > 0 && visible.isNotEmpty()) {
        val viewportHeight = info.viewportSize.height.toFloat()
        val fallbackAverage = visible.sumOf { it.size.toDouble() }.toFloat() / visible.size
        val averageItemHeight = averageItemHeightPx ?: fallbackAverage
        val resolvedContentHeight = contentHeightPx ?: (averageItemHeight * info.totalItemsCount)
        if (resolvedContentHeight > viewportHeight && viewportHeight > 0f) {
            val thumbHeight = (viewportHeight / resolvedContentHeight * viewportHeight)
                .coerceIn(minThumbPx, viewportHeight)
            val scrollOffset = firstVisibleIndex * averageItemHeight + firstVisibleOffset
            val maxScroll = (resolvedContentHeight - viewportHeight).coerceAtLeast(1f)
            val thumbTop = (scrollOffset / maxScroll * (viewportHeight - thumbHeight))
                .coerceIn(0f, (viewportHeight - thumbHeight).coerceAtLeast(0f))
            ScrollbarMetrics(thumbTop, thumbHeight, viewportHeight, maxScroll)
        } else {
            null
        }
    } else {
        null
    }
    val current = metrics ?: return
    val thumbColor = TextSecondary.copy(alpha = if (dragging) 0.9f else 0.65f)
    Box(
        modifier = modifier.pointerInput(listState, contentHeightPx, averageItemHeightPx) {
            detectVerticalDragGestures(
                onDragStart = { dragging = true },
                onDragEnd = { dragging = false },
                onDragCancel = { dragging = false },
                onVerticalDrag = { change, dragAmount ->
                    change.consume()
                    val layout = listState.layoutInfo
                    val vis = layout.visibleItemsInfo
                    if (layout.totalItemsCount == 0 || vis.isEmpty()) {
                        return@detectVerticalDragGestures
                    }
                    val viewportHeight = layout.viewportSize.height.toFloat()
                    val fallbackAverage = vis.sumOf { it.size.toDouble() }.toFloat() / vis.size
                    val averageItemHeight = averageItemHeightPx ?: fallbackAverage
                    val resolvedContentHeight = contentHeightPx ?: (averageItemHeight * layout.totalItemsCount)
                    if (viewportHeight <= 0f || resolvedContentHeight <= viewportHeight) {
                        return@detectVerticalDragGestures
                    }
                    val thumbHeight = (viewportHeight / resolvedContentHeight * viewportHeight)
                        .coerceIn(minThumbPx, viewportHeight)
                    val thumbRange = (viewportHeight - thumbHeight).coerceAtLeast(1f)
                    val maxScroll = (resolvedContentHeight - viewportHeight).coerceAtLeast(1f)
                    listState.dispatchRawDelta(dragAmount / thumbRange * maxScroll)
                }
            )
        }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val thumbWidth = 5.dp.toPx()
            drawRoundRect(
                color = thumbColor,
                topLeft = Offset(size.width - thumbWidth, current.thumbTop),
                size = Size(thumbWidth, current.thumbHeight),
                cornerRadius = CornerRadius(thumbWidth / 2f, thumbWidth / 2f)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EvidenceSection(
    evidence: List<EvidenceItem>,
    allEvidence: List<EvidenceItem>,
    selectedFilter: String,
    onFilterChange: (String) -> Unit,
    onExportMedia: (String, EvidenceKind) -> Unit,
    onShareMedia: (String, EvidenceKind) -> Unit,
    onExportItems: (List<EvidenceItem>) -> Unit,
    onShareItems: (List<EvidenceItem>) -> Unit,
    onDeleteItems: (List<EvidenceItem>) -> Unit = {}
) {
    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    var selectedKeys by remember { mutableStateOf(setOf<String>()) }
    var pendingDelete by remember { mutableStateOf<List<EvidenceItem>?>(null) }
    val selectedItems = evidence.filter { it.selectionKey() in selectedKeys }
    val photoCount = allEvidence.count { it.kind == EvidenceKind.PHOTO }
    val videoCount = allEvidence.count { it.kind == EvidenceKind.VIDEO }
    val audioCount = allEvidence.count { it.kind == EvidenceKind.AUDIO }

    Column(modifier = Modifier.fillMaxSize()) {
        if (selectedItems.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { selectedKeys = emptySet() }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear selection", tint = TextPrimary)
                    }
                    Text(
                        text = "${selectedItems.size} selected",
                        modifier = Modifier.weight(1f),
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(onClick = { selectedKeys = evidence.map { it.selectionKey() }.toSet() }) {
                        Text("All", color = NeruppuOrange)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onExportItems(selectedItems)
                            selectedKeys = emptySet()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Save") }
                    OutlinedButton(
                        onClick = {
                            onShareItems(selectedItems)
                            selectedKeys = emptySet()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Share") }
                    OutlinedButton(
                        onClick = { pendingDelete = selectedItems },
                        modifier = Modifier.weight(1f)
                    ) { Text("Delete", color = NeruppuRed) }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EventTag("All", active = selectedFilter == "All", onClick = { onFilterChange("All") })
                    EventTag("Photos", active = selectedFilter == "Photos", onClick = { onFilterChange("Photos") })
                    EventTag("Videos", active = selectedFilter == "Videos", onClick = { onFilterChange("Videos") })
                    EventTag("Audio", active = selectedFilter == "Audio", onClick = { onFilterChange("Audio") })
                }
                Text(
                    text = buildString {
                        append(if (allEvidence.size == 1) "1 item" else "${allEvidence.size} items")
                        append(" · $photoCount photo" + if (photoCount == 1) "" else "s")
                        append(" · $videoCount video" + if (videoCount == 1) "" else "s")
                        append(" · $audioCount audio")
                    },
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }

        if (evidence.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Videocam,
                    contentDescription = null,
                    tint = BorderTertiary,
                    modifier = Modifier.size(72.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "No evidence captured yet",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Photos and video clips from events will appear here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        } else {
            val zone = remember { ZoneId.systemDefault() }
            val days = remember(evidence) {
                evidence.mapIndexed { index, item -> IndexedValue(index, item) }
                    .groupBy { (_, item) -> item.timestamp.atZone(zone).toLocalDate() }
                    .toSortedMap(compareByDescending { it })
                    .map { (date, items) -> EvidenceDay(date, items) }
            }
            val listState = rememberLazyListState()
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val density = LocalDensity.current
                val totalRows = days.sumOf { (it.items.size + 2) / 3 }
                val totalHeaders = days.size
                val totalItems = totalRows + totalHeaders
                val rowHeightPx = with(density) { ((maxWidth - 36.dp) / 3).toPx().coerceAtLeast(1f) }
                val headerHeightPx = with(density) { 34.dp.toPx() }
                val spacingPx = with(density) { 6.dp.toPx() }
                val paddingPx = with(density) { 16.dp.toPx() }
                val evidenceContentHeightPx = if (totalItems > 0) {
                    totalRows * rowHeightPx + totalHeaders * headerHeightPx +
                        (totalItems - 1).coerceAtLeast(0) * spacingPx + paddingPx
                } else null
                val evidenceAverageItemHeightPx = evidenceContentHeightPx?.let { it / totalItems }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    days.forEach { day ->
                        stickyHeader(key = "day-${day.date}") {
                            EvidenceDateHeader(day.date)
                        }
                        val rows = day.items.chunked(3)
                        itemsIndexed(rows, key = { rowIndex, _ -> "row-${day.date}-$rowIndex" }) { _, row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                row.forEach { (index, item) ->
                                    val key = item.selectionKey()
                                    val selected = key in selectedKeys
                                    val selectionMode = selectedItems.isNotEmpty()
                                    EvidenceTile(
                                        item = item,
                                        selected = selected,
                                        onClick = {
                                            if (selectionMode) {
                                                selectedKeys = if (selected) selectedKeys - key else selectedKeys + key
                                            } else {
                                                selectedIndex = index
                                            }
                                        },
                                        onLongClick = {
                                            selectedKeys = if (selectionMode) {
                                                if (selected) selectedKeys - key else selectedKeys + key
                                            } else {
                                                setOf(key)
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(3 - row.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
                EvidenceScrollbar(
                    listState = listState,
                    contentHeightPx = evidenceContentHeightPx,
                    averageItemHeightPx = evidenceAverageItemHeightPx,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .width(44.dp)
                        .padding(end = 20.dp)
                )
            }
        }
    }

    selectedIndex?.let { index ->
        if (evidence.isNotEmpty()) {
            EvidenceViewer(
                items = evidence,
                initialIndex = index.coerceIn(0, evidence.lastIndex),
                onDismiss = { selectedIndex = null },
                onExportMedia = onExportMedia,
                onShareMedia = onShareMedia
            )
        }
    }

    pendingDelete?.let { itemsToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete selected media?") },
            text = {
                Text(
                    if (itemsToDelete.size == 1) "Permanently delete this media file?"
                    else "Permanently delete ${itemsToDelete.size} media files?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteItems(itemsToDelete)
                        selectedKeys = emptySet()
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeruppuRed)
                ) { Text("Delete", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(16.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EvidenceTile(
    item: EvidenceItem,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mediaDurationMs = if (item.kind == EvidenceKind.VIDEO || item.kind == EvidenceKind.AUDIO) {
        rememberMediaDuration(item.uri)
    } else null
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(Color(0xFF20242C))
            .then(
                if (selected) Modifier.border(2.dp, NeruppuOrange, shape) else Modifier
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        if (item.kind == EvidenceKind.PHOTO) {
            Image(
                painter = rememberAsyncImagePainter(item.uri),
                contentDescription = "Photo evidence",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (item.kind == EvidenceKind.VIDEO) {
            val thumbnail = rememberVideoThumbnail(item.uri)
            if (thumbnail != null) {
                Image(
                    bitmap = thumbnail.asImageBitmap(),
                    contentDescription = "Video thumbnail",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .align(Alignment.Center)
                    .background(Color(0x66000000), RoundedCornerShape(19.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Play video",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        } else {
            val waveform = rememberAudioWaveform(item.uri)
            if (waveform.isNotEmpty()) {
                AudioWaveformBars(
                    waveform = waveform,
                    color = NeruppuBlue,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 26.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "Audio recording",
                    tint = NeruppuBlue,
                    modifier = Modifier.size(36.dp).align(Alignment.Center)
                )
            }
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .align(Alignment.Center)
                    .background(Color(0x66000000), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Play audio",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxSize()
                    .background(NeruppuOrange.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Selected",
                    tint = NeruppuOrange,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .background(Color.White, RoundedCornerShape(12.dp))
                        .size(24.dp)
                )
            }
        }
        Text(
            text = evidenceItemDateTimeLabel(item.timestamp, context),
            color = Color.White,
            fontSize = 10.sp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(4.dp)
                .background(Color(0x99000000), RoundedCornerShape(4.dp))
                .padding(horizontal = 4.dp, vertical = 1.dp)
        )
        if (item.kind == EvidenceKind.VIDEO || item.kind == EvidenceKind.AUDIO) {
            val kindLabel = if (item.kind == EvidenceKind.VIDEO) "Video" else "Audio"
            Text(
                text = mediaDurationMs?.let { "$kindLabel ${formatTime(it.toInt())}" } ?: kindLabel,
                color = Color.White,
                fontSize = 10.sp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .background(Color(0x99000000), RoundedCornerShape(4.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            )
        }
    }
}

@Composable
private fun rememberAudioWaveform(path: String, bars: Int = 28): List<Float> {
    var waveform by remember(path) { mutableStateOf(emptyList<Float>()) }
    LaunchedEffect(path) {
        waveform = withContext(Dispatchers.IO) { extractAudioWaveform(path, bars) }
    }
    return waveform
}

@Composable
private fun AudioWaveformBars(
    waveform: List<Float>,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (waveform.isEmpty()) return@Canvas
        val normalizedMax = waveform.maxOrNull()?.takeIf { it > 0f } ?: 1f
        val slot = size.width / waveform.size
        val barWidth = slot * 0.55f
        waveform.forEachIndexed { index, sample ->
            val amplitude = (sample / normalizedMax).coerceIn(0.12f, 1f)
            val barHeight = size.height * amplitude
            drawRoundRect(
                color = color,
                topLeft = Offset(index * slot + (slot - barWidth) / 2f, (size.height - barHeight) / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

private fun extractAudioWaveform(path: String, bars: Int): List<Float> {
    val extractor = MediaExtractor()
    var decoder: MediaCodec? = null
    return try {
        extractor.setDataSource(path)
        var trackIndex = -1
        var format: MediaFormat? = null
        for (i in 0 until extractor.trackCount) {
            val candidate = extractor.getTrackFormat(i)
            val mime = candidate.getString(MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith("audio/")) {
                trackIndex = i
                format = candidate
                break
            }
        }
        if (trackIndex < 0 || format == null) return emptyList()
        extractor.selectTrack(trackIndex)
        val mime = format.getString(MediaFormat.KEY_MIME) ?: return emptyList()
        val codec = MediaCodec.createDecoderByType(mime)
        decoder = codec
        codec.configure(format, null, null, 0)
        codec.start()
        val amplitudes = mutableListOf<Float>()
        val info = MediaCodec.BufferInfo()
        var inputDone = false
        var outputDone = false
        var iterations = 0
        while (!outputDone && iterations++ < 2000) {
            if (!inputDone) {
                val inIndex = codec.dequeueInputBuffer(10_000)
                if (inIndex >= 0) {
                    val inputBuffer = codec.getInputBuffer(inIndex)
                    if (inputBuffer != null) {
                        val sampleSize = extractor.readSampleData(inputBuffer, 0)
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIndex, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
            }
            val outIndex = codec.dequeueOutputBuffer(info, 10_000)
            if (outIndex >= 0) {
                val outputBuffer = codec.getOutputBuffer(outIndex)
                if (outputBuffer != null && info.size > 0) {
                    val shorts = outputBuffer.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                    var sum = 0.0
                    val count = shorts.remaining()
                    while (shorts.hasRemaining()) {
                        val sample = shorts.get().toDouble()
                        sum += sample * sample
                    }
                    if (count > 0) {
                        amplitudes.add((kotlin.math.sqrt(sum / count) / 32768.0).toFloat().coerceIn(0f, 1f))
                    }
                }
                codec.releaseOutputBuffer(outIndex, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
            } else if (outIndex == MediaCodec.INFO_TRY_AGAIN_LATER && inputDone) {
                break
            }
        }
        if (amplitudes.isEmpty()) {
            emptyList()
        } else {
            (0 until bars).map { index ->
                val start = (index * amplitudes.size / bars).coerceAtMost(amplitudes.lastIndex)
                val end = (((index + 1) * amplitudes.size) / bars).coerceIn(start + 1, amplitudes.size)
                amplitudes.subList(start, end).maxOrNull() ?: 0f
            }
        }
    } catch (_: Exception) {
        emptyList()
    } finally {
        runCatching { decoder?.stop() }
        runCatching { decoder?.release() }
        runCatching { extractor.release() }
    }
}

@Composable
private fun rememberVideoThumbnail(path: String): Bitmap? {
    var bitmap by remember(path) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(path) {
        bitmap = withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(path)
                retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } catch (e: Exception) {
                null
            } finally {
                retriever.release()
            }
        }
    }
    return bitmap
}

@Composable
private fun rememberMediaDuration(path: String): Long? {
    var durationMs by remember(path) { mutableStateOf<Long?>(null) }
    LaunchedEffect(path) {
        durationMs = withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(path)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()
            } catch (_: Exception) {
                null
            } finally {
                runCatching { retriever.release() }
            }
        }
    }
    return durationMs
}

@Composable
private fun EvidenceViewer(
    items: List<EvidenceItem>,
    initialIndex: Int,
    onDismiss: () -> Unit,
    onExportMedia: (String, EvidenceKind) -> Unit,
    onShareMedia: (String, EvidenceKind) -> Unit
) {
    val pagerState = rememberPagerState(initialPage = initialIndex) { items.size }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val timeFormatter = remember(context) { android.text.format.DateFormat.getTimeFormat(context) }
    val dateFormatter = remember(context) { android.text.format.DateFormat.getMediumDateFormat(context) }
    val currentItem = items[pagerState.currentPage.coerceIn(items.indices)]

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close evidence",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = "Evidence ${pagerState.currentPage + 1} / ${items.size}",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onExportMedia(currentItem.uri, currentItem.kind) }) {
                        Icon(
                            imageVector = Icons.Default.SaveAlt,
                            contentDescription = "Save media",
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = { onShareMedia(currentItem.uri, currentItem.kind) }) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share media",
                            tint = Color.White
                        )
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { page ->
                    val item = items[page]
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        when (item.kind) {
                            EvidenceKind.PHOTO -> Image(
                                painter = rememberAsyncImagePainter(item.uri),
                                contentDescription = "Evidence photo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                            EvidenceKind.VIDEO -> EvidenceVideoPlayer(
                                uriString = item.uri,
                                isActive = page == pagerState.currentPage,
                                modifier = Modifier.fillMaxSize()
                            )
                            EvidenceKind.AUDIO -> Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = null,
                                    tint = NeruppuBlue,
                                    modifier = Modifier.size(72.dp)
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                val waveform = rememberAudioWaveform(item.uri)
                                if (waveform.isNotEmpty()) {
                                    AudioWaveformBars(
                                        waveform = waveform,
                                        color = NeruppuBlue,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(84.dp)
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                                AudioPlayer(uriString = item.uri)
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = currentItem.description,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = dateFormatter.format(java.util.Date.from(currentItem.timestamp)) +
                            " · " + timeFormatter.format(java.util.Date.from(currentItem.timestamp)) +
                            when (currentItem.kind) {
                                EvidenceKind.VIDEO -> " · Video"
                                EvidenceKind.AUDIO -> " · Audio"
                                else -> " · Photo"
                            },
                        color = Color(0xFFAAAAAA),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onExportMedia(currentItem.uri, currentItem.kind) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF2A2A2A),
                                contentColor = Color.White
                            )
                        ) { Text("Save") }
                        Button(
                            onClick = { onShareMedia(currentItem.uri, currentItem.kind) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF2A2A2A),
                                contentColor = Color.White
                            )
                        ) { Text("Share") }
                    }
                }
            }

            if (pagerState.currentPage > 0) {
                IconButton(
                    onClick = {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                    },
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.NavigateBefore,
                        contentDescription = "Previous evidence",
                        tint = Color.White
                    )
                }
            }
            if (pagerState.currentPage < items.lastIndex) {
                IconButton(
                    onClick = {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    },
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                        contentDescription = "Next evidence",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun EvidenceVideoPlayer(
    uriString: String,
    isActive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val videoViewState = remember(uriString) { mutableStateOf<VideoView?>(null) }
    val mediaControllerState = remember(uriString) { mutableStateOf<MediaController?>(null) }
    var prepared by remember(uriString) { mutableStateOf(false) }
    var isPlaying by remember(uriString) { mutableStateOf(false) }

    val cleanupVideoPlayer = {
        mediaControllerState.value?.let { controller ->
            runCatching { controller.hide() }
        }
        mediaControllerState.value = null
        videoViewState.value?.let { view ->
            runCatching { view.stopPlayback() }
            runCatching { view.setMediaController(null) }
        }
        videoViewState.value = null
    }

    DisposableEffect(uriString) {
        onDispose { cleanupVideoPlayer() }
    }

    LaunchedEffect(isActive, prepared, uriString) {
        val vv = videoViewState.value ?: return@LaunchedEffect
        if (!prepared) return@LaunchedEffect
        if (isActive) {
            if (!vv.isPlaying) {
                vv.start()
                isPlaying = true
            }
        } else if (vv.isPlaying) {
            vv.pause()
            isPlaying = false
        }
    }

    val togglePlayback = {
        val vv = videoViewState.value
        if (vv != null && prepared) {
            if (vv.isPlaying) {
                vv.pause()
                isPlaying = false
            } else {
                vv.start()
                isPlaying = true
            }
        }
    }

    Box(
        modifier = modifier.background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                VideoView(ctx).apply {
                    val controller = MediaController(ctx)
                    controller.setAnchorView(this)
                    setMediaController(controller)
                    mediaControllerState.value = controller
                    setOnPreparedListener {
                        prepared = true
                    }
                    setOnCompletionListener {
                        isPlaying = false
                    }
                    setOnErrorListener { _, _, _ ->
                        isPlaying = false
                        true
                    }
                    setVideoPath(uriString)
                    videoViewState.value = this
                }
            },
            update = { videoViewState.value = it },
            onRelease = { view ->
                runCatching { view.stopPlayback() }
                runCatching { view.setMediaController(null) }
                cleanupVideoPlayer()
            }
        )
        Box(
            modifier = Modifier
                .size(120.dp)
                .background(
                    if (!isPlaying) Color(0x77000000) else Color.Transparent,
                    RoundedCornerShape(60.dp)
                )
                .clickable(onClick = togglePlayback),
            contentAlignment = Alignment.Center
        ) {
            if (!isPlaying) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Play video",
                    tint = Color.White,
                    modifier = Modifier.size(52.dp)
                )
            }
        }
    }
}

@Composable
fun EventTag(text: String, active: Boolean = false, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (active) NeruppuOrange else Color.Transparent,
        border = if (active) null else BorderStroke(1.dp, BorderTertiary),
        modifier = Modifier.height(36.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Text(
                text = text,
                color = if (active) Color.White else TextSecondary,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}

@Composable
fun EventItem(
    event: Event,
    onExportMedia: (String, EvidenceKind) -> Unit = { _, _ -> },
    onShareMedia: (String, EvidenceKind) -> Unit = { _, _ -> }
) {
    var expanded by remember { mutableStateOf(false) }
    var showVideoViewer by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val mediaExists = event.mediaUri?.let { File(Uri.parse(it).path ?: "").exists() } ?: false
    val audioExists = event.audioUri?.let { File(Uri.parse(it).path ?: "").exists() } ?: false
    val videoExists = event.videoUri?.let { File(Uri.parse(it).path ?: "").exists() } ?: false
    val (color, icon) = when (event.sensorType) {
        SensorType.CAMERA_MOTION -> NeruppuOrange to Icons.Default.CameraAlt
        SensorType.MICROPHONE -> NeruppuBlue to Icons.Default.Mic
        SensorType.LIGHT -> NeruppuAmber to Icons.Default.WbSunny
        else -> NeruppuGreen to Icons.Default.OpenWith
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BackgroundSecondary, RoundedCornerShape(12.dp))
            .border(0.5.dp, BorderTertiary, RoundedCornerShape(12.dp))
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
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = evidenceItemDateTimeLabel(event.timestamp, context),
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (event.mediaUri != null || event.photoDeletedReason != MediaDeletionReason.NONE) {
                        IconIndicator(Icons.Default.Image, if (mediaExists) NeruppuOrange else TextSecondary)
                    }
                    if (event.videoUri != null || event.videoDeletedReason != MediaDeletionReason.NONE) {
                        IconIndicator(Icons.Default.Videocam, if (videoExists) NeruppuBlue else TextSecondary)
                    }
                    if (event.audioUri != null || event.audioDeletedReason != MediaDeletionReason.NONE) {
                        IconIndicator(Icons.Default.AudioFile, if (audioExists) NeruppuBlue else TextSecondary)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    when (event.uploadStatus) {
                        UploadStatus.PENDING -> IconIndicator(Icons.Default.Schedule, NeruppuAmber)
                        UploadStatus.UPLOADED -> IconIndicator(Icons.Default.CheckCircle, NeruppuGreen)
                        UploadStatus.FAILED -> IconIndicator(Icons.Default.Error, NeruppuRed)
                    }
                }
            }

            IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(24.dp)) {
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (expanded) {
            if (mediaExists && event.mediaUri != null) {
                Image(
                    painter = rememberAsyncImagePainter(event.mediaUri),
                    contentDescription = "Event Photo",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black),
                    contentScale = ContentScale.Fit
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onExportMedia(event.mediaUri!!, EvidenceKind.PHOTO) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Save") }
                    OutlinedButton(
                        onClick = { onShareMedia(event.mediaUri!!, EvidenceKind.PHOTO) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Share") }
                }
                Spacer(modifier = Modifier.height(12.dp))
            } else if ((event.mediaUri != null || event.photoDeletedReason != MediaDeletionReason.NONE) && !mediaExists) {
                DeletedMediaPlaceholder(deletedMediaMessage("Photo", event.photoDeletedReason))
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (audioExists && event.audioUri != null) {
                AudioPlayer(uriString = event.audioUri!!)
                Spacer(modifier = Modifier.height(12.dp))
            } else if ((event.audioUri != null || event.audioDeletedReason != MediaDeletionReason.NONE) && !audioExists) {
                DeletedMediaPlaceholder(deletedMediaMessage("Audio", event.audioDeletedReason))
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (videoExists && event.videoUri != null) {
                val videoThumbnail = rememberVideoThumbnail(event.videoUri!!)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BackgroundSecondary, RoundedCornerShape(8.dp))
                        .clickable { showVideoViewer = true }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 56.dp, height = 42.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (videoThumbnail != null) {
                            Image(
                                bitmap = videoThumbnail.asImageBitmap(),
                                contentDescription = "Video thumbnail",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Videocam,
                                contentDescription = null,
                                tint = NeruppuBlue,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(Color(0x88000000), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Play video",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Video clip · Tap to play",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onExportMedia(event.videoUri!!, EvidenceKind.VIDEO) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Save") }
                    OutlinedButton(
                        onClick = { onShareMedia(event.videoUri!!, EvidenceKind.VIDEO) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Share") }
                }
                Spacer(modifier = Modifier.height(12.dp))
            } else if ((event.videoUri != null || event.videoDeletedReason != MediaDeletionReason.NONE) && !videoExists) {
                DeletedMediaPlaceholder(deletedMediaMessage("Video", event.videoDeletedReason))
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (event.sensorType == SensorType.MICROPHONE) {
                Waveform(color = NeruppuBlue)
                Spacer(modifier = Modifier.height(8.dp))
            }

            val detailMeta = when(event.sensorType) {
                SensorType.CAMERA_MOTION -> "High confidence motion detected via CameraX analysis."
                SensorType.MICROPHONE -> "Sound level exceeded threshold."
                SensorType.LIGHT -> "Ambient light shifted significantly."
                else -> "Sensor trigger event."
            }
            Text(detailMeta, color = TextSecondary, style = MaterialTheme.typography.bodySmall)

            Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (event.mediaUri != null || event.videoUri != null || event.audioUri != null ||
                    event.photoDeletedReason != MediaDeletionReason.NONE ||
                    event.videoDeletedReason != MediaDeletionReason.NONE ||
                    event.audioDeletedReason != MediaDeletionReason.NONE
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (event.mediaUri != null || event.photoDeletedReason != MediaDeletionReason.NONE) {
                            Icon(Icons.Default.Image, null, modifier = Modifier.size(14.dp), tint = if (mediaExists) NeruppuOrange else TextSecondary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (mediaExists) "Photo" else deletedMediaShort("Photo", event.photoDeletedReason), color = if (mediaExists) TextSecondary else NeruppuRed, style = MaterialTheme.typography.bodySmall)
                        }
                        if (event.videoUri != null || event.videoDeletedReason != MediaDeletionReason.NONE) {
                            Icon(Icons.Default.Videocam, null, modifier = Modifier.size(14.dp), tint = if (videoExists) NeruppuBlue else TextSecondary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (videoExists) "Video" else deletedMediaShort("Video", event.videoDeletedReason), color = if (videoExists) TextSecondary else NeruppuRed, style = MaterialTheme.typography.bodySmall)
                        }
                        if (event.audioUri != null || event.audioDeletedReason != MediaDeletionReason.NONE) {
                            Icon(Icons.Default.AudioFile, null, modifier = Modifier.size(14.dp), tint = if (audioExists) NeruppuBlue else TextSecondary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (audioExists) "Audio" else deletedMediaShort("Audio", event.audioDeletedReason), color = if (audioExists) TextSecondary else NeruppuRed, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                when (event.uploadStatus) {
                    UploadStatus.PENDING -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Schedule, null, modifier = Modifier.size(14.dp), tint = NeruppuAmber)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pending upload", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    UploadStatus.UPLOADED -> {
                        val targetText = when (event.uploadTarget) {
                            "TELEGRAM" -> "Uploaded to Telegram"
                            "MATRIX" -> "Uploaded to Matrix"
                            else -> "Uploaded"
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CloudDone, null, modifier = Modifier.size(14.dp), tint = NeruppuGreen)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(targetText, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    UploadStatus.FAILED -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Error, null, modifier = Modifier.size(14.dp), tint = NeruppuRed)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Upload failed", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
    if (showVideoViewer && event.videoUri != null) {
        EvidenceViewer(
            items = listOf(
                EvidenceItem(
                    eventId = event.id,
                    kind = EvidenceKind.VIDEO,
                    uri = event.videoUri!!,
                    timestamp = event.timestamp,
                    sensorType = event.sensorType,
                    description = event.description
                )
            ),
            initialIndex = 0,
            onDismiss = { showVideoViewer = false },
            onExportMedia = onExportMedia,
            onShareMedia = onShareMedia
        )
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
                color = Color(0xFFF0F0F0),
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
                tint = Color(0xFF555555),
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
                    thumbColor = Color(0xFF075E54),
                    activeTrackColor = Color(0xFF075E54),
                    inactiveTrackColor = Color(0xFFCCCCCC)
                )
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = formatTime(if (isPlaying) currentPosition else duration),
            fontSize = 11.sp,
            color = Color(0xFF666666),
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
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "This will permanently remove all recorded security events and their media files from this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Text(
                    "A configured delete password must be verified before anything is removed.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = NeruppuRed),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Continue", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
        containerColor = Color.White,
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
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Enter the delete password to remove all events and media files.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    label = { Text("Delete password", color = TextSecondary) },
                    singleLine = true,
                    enabled = !isLoading,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = NeruppuOrange,
                        focusedBorderColor = NeruppuOrange,
                        unfocusedBorderColor = BorderTertiary,
                        unfocusedContainerColor = Color.White,
                        focusedContainerColor = Color.White
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = password.isNotBlank() && !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = NeruppuOrange),
                shape = RoundedCornerShape(8.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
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
                Text("Cancel", color = TextSecondary)
            }
        },
        containerColor = Color.White,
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

private fun deletedMediaMessage(type: String, reason: MediaDeletionReason): String = when (reason) {
    MediaDeletionReason.MANUAL -> "$type was deleted manually"
    MediaDeletionReason.AUTOMATIC -> "$type was deleted automatically"
    else -> "$type was deleted"
}

private fun deletedMediaShort(type: String, reason: MediaDeletionReason): String = when (reason) {
    MediaDeletionReason.MANUAL -> "$type deleted manually"
    MediaDeletionReason.AUTOMATIC -> "$type deleted automatically"
    else -> "$type deleted"
}

@Composable
fun DeletedMediaPlaceholder(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFF5F5F5), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Delete,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            color = TextSecondary,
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
