package com.papermintx.ruangkita.ui.post

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.papermintx.ruangkita.R
import com.papermintx.ruangkita.ui.components.ImageSourcePickerSheet
import com.papermintx.ruangkita.ui.components.rememberPhotoCaptureController
import com.papermintx.ruangkita.ui.post.components.MemoryAppearance
import com.papermintx.ruangkita.ui.post.components.MemoryCard
import com.papermintx.ruangkita.ui.post.components.MemoryFontOption
import com.papermintx.ruangkita.ui.post.components.MemoryThemePreset
import com.papermintx.ruangkita.ui.post.components.estimateReadingMinutes
import com.papermintx.ruangkita.ui.post.components.memoryBgSwatches
import com.papermintx.ruangkita.ui.post.components.parseHexColorOrNull
import com.papermintx.ruangkita.ui.post.components.resolveMemoryAppearance
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateEditPostScreen(
    roomId: String?,
    postId: String?,
    onNavigateBack: () -> Unit,
    viewModel: CreateEditPostViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var isPreviewMode by remember { mutableStateOf(false) }
    var showStyleSheet by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val appearance = resolveMemoryAppearance(uiState.styleConfig)
    val animatedBgColor by animateColorAsState(
        targetValue = appearance.containerColor,
        label = "studio_bg_color"
    )
    val animatedContentColor by animateColorAsState(
        targetValue = appearance.contentColor,
        label = "studio_content_color"
    )

    val (coverPhotoController, showPhotoSourceSheet) = rememberPhotoCaptureController(
        onPhotoCaptured = { _, bytes ->
            viewModel.onCoverImageSelected(bytes)
        },
        onError = viewModel::showError
    )

    LaunchedEffect(uiState.savedSuccessfully, uiState.deletedSuccessfully) {
        if (uiState.savedSuccessfully || uiState.deletedSuccessfully) {
            onNavigateBack()
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg.asString(context))
        viewModel.clearSnackbar()
    }

    val memoryDateLabel = remember(uiState.memoryDate) {
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(uiState.memoryDate))
    }
    val wordCount = remember(uiState.content) {
        uiState.content.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }
    val readingMinutes = remember(uiState.content) {
        estimateReadingMinutes(uiState.content)
    }

    Scaffold(
        containerColor = animatedBgColor,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = animatedBgColor,
                    titleContentColor = animatedContentColor,
                    navigationIconContentColor = animatedContentColor,
                    actionIconContentColor = animatedContentColor
                ),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = stringResource(if (uiState.isEditMode) R.string.post_title_edit else R.string.post_title_create),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val selectedRoomName = uiState.rooms
                            .firstOrNull { it.roomId == uiState.selectedRoomId }
                            ?.roomName
                        if (!selectedRoomName.isNullOrBlank()) {
                            Text(
                                text = selectedRoomName,
                                style = MaterialTheme.typography.labelSmall,
                                color = appearance.mutedColor
                            )
                        }
                    }
                },
                actions = {
                    Surface(
                        onClick = { isPreviewMode = !isPreviewMode },
                        shape = RoundedCornerShape(999.dp),
                        color = if (isPreviewMode) {
                            appearance.accentColor.copy(alpha = 0.16f)
                        } else {
                            appearance.quoteContainerColor
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isPreviewMode) Icons.Default.Edit else Icons.Default.Visibility,
                                contentDescription = null,
                                tint = if (isPreviewMode) appearance.accentColor else appearance.mutedColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(if (isPreviewMode) R.string.post_mode_write else R.string.post_mode_preview),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isPreviewMode) appearance.accentColor else animatedContentColor
                            )
                        }
                    }

                    if (uiState.isEditMode) {
                        IconButton(
                            onClick = { showDeleteConfirmDialog = true },
                            enabled = !uiState.isSaving && !uiState.isDeleting
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = stringResource(R.string.post_cd_delete),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    Spacer(Modifier.width(4.dp))

                    Button(
                        onClick = viewModel::savePost,
                        enabled = uiState.canSubmit,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = appearance.accentColor,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .height(36.dp)
                    ) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Text(
                                text = stringResource(if (uiState.isEditMode) R.string.action_save else R.string.post_action_publish),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
            if (uiState.isLoadingPost) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = appearance.accentColor)
                }
            } else if (isPreviewMode) {
                val previewMemory = remember(
                    uiState.title,
                    uiState.content,
                    uiState.coverImageUrl,
                    uiState.styleConfig,
                    uiState.locationTag,
                    uiState.memoryDate
                ) {
                    viewModel.buildPreviewMemory()
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = appearance.chipContainerColor,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.post_preview_banner),
                            style = MaterialTheme.typography.labelMedium,
                            color = appearance.accentColor,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }

                    MemoryCard(
                        memory = previewMemory,
                        authorName = uiState.currentUserName.ifBlank { stringResource(R.string.label_you) },
                        authorPhotoUrl = uiState.currentUserPhotoUrl,
                        isLiked = false,
                        canEdit = false,
                        canDelete = false,
                        onCardClick = {},
                        onImageClick = {},
                        onToggleLike = {},
                        onCommentClick = {},
                        onEditClick = {},
                        onDeleteClick = {},
                        localPreviewImageModel = uiState.activeCoverModel,
                        isInteractive = false
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Pemilih room jika mode tulis baru dan punya > 1 room
                    if (!uiState.isEditMode && uiState.rooms.size > 1) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(uiState.rooms, key = { it.roomId }) { room ->
                                FilterChip(
                                    selected = room.roomId == uiState.selectedRoomId,
                                    onClick = { viewModel.selectRoom(room.roomId) },
                                    label = { Text(room.roomName) }
                                )
                            }
                        }
                    }

                    // Foto sampul kenangan
                    val coverModel = uiState.activeCoverModel
                    if (coverModel != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 10f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(appearance.quoteContainerColor)
                        ) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(coverModel)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = stringResource(R.string.post_cd_cover_image),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    onClick = { coverPhotoController.openSourcePicker() },
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.Black.copy(alpha = 0.6f)
                                ) {
                                    Text(
                                        text = stringResource(R.string.post_action_change_photo),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                                Surface(
                                    onClick = viewModel::removeCoverImage,
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.6f),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = stringResource(R.string.post_cd_remove_photo),
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Surface(
                            onClick = { coverPhotoController.openSourcePicker() },
                            shape = RoundedCornerShape(16.dp),
                            color = appearance.quoteContainerColor,
                            border = BorderStroke(1.dp, appearance.borderColor),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = appearance.accentColor,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.post_add_photo_title),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = animatedContentColor
                                    )
                                    Text(
                                        text = stringResource(R.string.post_add_photo_subtitle),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = appearance.mutedColor
                                    )
                                }
                            }
                        }
                    }

                    // Bar metadata interaktif: Tanggal, Lokasi, Tema & Font
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioMetaChip(
                            icon = Icons.Default.CalendarToday,
                            label = memoryDateLabel,
                            containerColor = appearance.chipContainerColor,
                            contentColor = appearance.accentColor,
                            onClick = { showDatePicker = true }
                        )
                        StudioMetaChip(
                            icon = Icons.Default.LocationOn,
                            label = uiState.locationTag.ifBlank { stringResource(R.string.post_add_location) },
                            containerColor = if (uiState.locationTag.isNotBlank()) {
                                appearance.chipContainerColor
                            } else {
                                appearance.quoteContainerColor
                            },
                            contentColor = if (uiState.locationTag.isNotBlank()) {
                                appearance.accentColor
                            } else {
                                appearance.mutedColor
                            },
                            onClick = { showLocationDialog = true }
                        )
                        StudioMetaChip(
                            icon = Icons.Default.Palette,
                            label = "${stringResource(appearance.themePreset.labelRes)} · ${
                                stringResource(MemoryFontOption.fromId(uiState.styleConfig.fontFamily).labelRes)
                            }",
                            containerColor = appearance.quoteContainerColor,
                            contentColor = animatedContentColor,
                            onClick = { showStyleSheet = true }
                        )
                    }

                    // Judul postingan (opsional)
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (uiState.title.isEmpty()) {
                            Text(
                                text = stringResource(R.string.post_title_placeholder),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = appearance.fontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = appearance.mutedColor.copy(alpha = 0.65f)
                                )
                            )
                        }
                        BasicTextField(
                            value = uiState.title,
                            onValueChange = viewModel::onTitleChange,
                            textStyle = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = appearance.fontFamily,
                                fontWeight = FontWeight.Bold,
                                color = animatedContentColor
                            ),
                            cursorBrush = SolidColor(appearance.accentColor),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    HorizontalDivider(color = appearance.borderColor)

                    // Editor teks biasa yang fleksibel mengikuti keyboard
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 200.dp)
                    ) {
                        if (uiState.content.isEmpty()) {
                            Text(
                                text = stringResource(R.string.post_content_placeholder),
                                style = TextStyle(
                                    fontFamily = appearance.fontFamily,
                                    fontSize = 16.sp,
                                    lineHeight = 25.sp,
                                    color = appearance.mutedColor.copy(alpha = 0.65f)
                                )
                            )
                        }
                        BasicTextField(
                            value = uiState.content,
                            onValueChange = viewModel::onContentChange,
                            textStyle = TextStyle(
                                fontFamily = appearance.fontFamily,
                                fontSize = 16.sp,
                                lineHeight = 25.sp,
                                color = animatedContentColor
                            ),
                            cursorBrush = SolidColor(appearance.accentColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 200.dp)
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                }

                // Bar alat bawah menyatu di dalam Column imePadding agar ikut naik-turun bersama keyboard
                PostComposerBottomBar(
                    appearance = appearance,
                    wordCount = wordCount,
                    readingMinutes = readingMinutes,
                    charCount = uiState.content.length,
                    onPickPhoto = { coverPhotoController.openSourcePicker() },
                    onOpenStyleStudio = { showStyleSheet = true }
                )
            }
        }
    }

    if (showPhotoSourceSheet) {
        ImageSourcePickerSheet(
            onDismiss = coverPhotoController::dismissSourcePicker,
            onTakePhoto = coverPhotoController::launchCamera,
            onChooseGallery = coverPhotoController::launchGallery
        )
    }

    if (showStyleSheet) {
        ModalBottomSheet(
            onDismissRequest = { showStyleSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            StyleStudioSheetContent(
                selectedThemeId = uiState.styleConfig.theme,
                selectedFontId = uiState.styleConfig.fontFamily,
                selectedBgHex = uiState.styleConfig.bgColor,
                onSelectTheme = viewModel::selectTheme,
                onSelectFont = viewModel::selectFont,
                onSelectBgHex = viewModel::selectBgColor,
                onDone = { showStyleSheet = false }
            )
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = uiState.memoryDate)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { viewModel.onMemoryDateSelected(it) }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(R.string.action_select))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showLocationDialog) {
        var draftLocation by remember(uiState.locationTag) { mutableStateOf(uiState.locationTag) }
        AlertDialog(
            onDismissRequest = { showLocationDialog = false },
            title = { Text(stringResource(R.string.post_location_dialog_title)) },
            text = {
                OutlinedTextField(
                    value = draftLocation,
                    onValueChange = {
                        if (it.length <= CreateEditPostViewModel.MAX_LOCATION_LENGTH) {
                            draftLocation = it
                        }
                    },
                    label = { Text(stringResource(R.string.post_location_field_label)) },
                    placeholder = { Text(stringResource(R.string.post_location_field_placeholder)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.onLocationChange(draftLocation)
                        showLocationDialog = false
                    }
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                Row {
                    if (uiState.locationTag.isNotBlank()) {
                        TextButton(
                            onClick = {
                                viewModel.onLocationChange("")
                                showLocationDialog = false
                            }
                        ) {
                            Text(stringResource(R.string.action_delete))
                        }
                    }
                    TextButton(onClick = { showLocationDialog = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            }
        )
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text(stringResource(R.string.dialog_delete_story_title)) },
            text = {
                Text(stringResource(R.string.post_delete_dialog_desc))
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        viewModel.deletePost()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun StudioMetaChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun PostComposerBottomBar(
    appearance: MemoryAppearance,
    wordCount: Int,
    readingMinutes: Int,
    charCount: Int,
    onPickPhoto: () -> Unit,
    onOpenStyleStudio: () -> Unit
) {
    Surface(
        color = appearance.containerColor,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            HorizontalDivider(color = appearance.borderColor)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onPickPhoto,
                        shape = RoundedCornerShape(10.dp),
                        color = appearance.quoteContainerColor
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = stringResource(R.string.post_cd_add_photo),
                                tint = appearance.accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.post_toolbar_photo),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = appearance.contentColor
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenStyleStudio,
                        shape = RoundedCornerShape(10.dp),
                        color = appearance.quoteContainerColor
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = stringResource(R.string.post_cd_theme_style),
                                tint = appearance.accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.post_toolbar_style),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = appearance.contentColor
                            )
                        }
                    }
                }

                Text(
                    text = if (wordCount > 0) {
                        stringResource(R.string.post_word_char_count, wordCount, charCount.toString())
                    } else {
                        stringResource(R.string.post_word_char_empty)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = appearance.mutedColor
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StyleStudioSheetContent(
    selectedThemeId: String,
    selectedFontId: String,
    selectedBgHex: String,
    onSelectTheme: (MemoryThemePreset) -> Unit,
    onSelectFont: (MemoryFontOption) -> Unit,
    onSelectBgHex: (String) -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(R.string.style_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.style_sheet_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onDone) {
                Text(stringResource(R.string.action_done), fontWeight = FontWeight.SemiBold)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.style_section_theme),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MemoryThemePreset.entries.forEach { preset ->
                    val selected = preset.id.equals(selectedThemeId, ignoreCase = true)
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectTheme(preset) },
                        label = { Text(stringResource(preset.labelRes)) }
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.style_section_font),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MemoryFontOption.entries.forEach { fontOption ->
                    val selected = fontOption.id.equals(selectedFontId, ignoreCase = true)
                    Surface(
                        onClick = { onSelectFont(fontOption) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.style_sample_aa),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = fontOption.fontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(fontOption.labelRes),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.style_section_paper_color),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(memoryBgSwatches, key = { it.hex }) { swatch ->
                    val color = parseHexColorOrNull(swatch.hex) ?: Color.White
                    val isSelected = selectedBgHex.equals(swatch.hex, ignoreCase = true)
                    val checkTint = if (color.luminance() < 0.4f) Color.White else Color.Black

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                    shape = CircleShape
                                )
                                .clickable { onSelectBgHex(swatch.hex) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = stringResource(swatch.labelRes),
                                    tint = checkTint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = stringResource(swatch.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
