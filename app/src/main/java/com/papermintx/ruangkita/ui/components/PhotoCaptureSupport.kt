package com.papermintx.ruangkita.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.papermintx.ruangkita.R
import com.papermintx.ruangkita.ui.chat.ChatMediaHelper
import com.papermintx.ruangkita.ui.common.UiText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Coordinates picking an image from gallery or capturing a new photo via device camera.
 */
@Stable
class PhotoCaptureController internal constructor(
    private val onLaunchGallery: () -> Unit,
    private val onLaunchCamera: () -> Unit,
    private val onShowSheetChanged: (Boolean) -> Unit
) {
    fun openSourcePicker() {
        onShowSheetChanged(true)
    }

    fun dismissSourcePicker() {
        onShowSheetChanged(false)
    }

    fun launchGallery() {
        onShowSheetChanged(false)
        onLaunchGallery()
    }

    fun launchCamera() {
        onShowSheetChanged(false)
        onLaunchCamera()
    }
}

@Composable
fun rememberPhotoCaptureController(
    onPhotoCaptured: (uri: Uri, bytes: ByteArray) -> Unit,
    onError: (UiText) -> Unit
): Pair<PhotoCaptureController, Boolean> {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val currentOnPhotoCaptured by rememberUpdatedState(onPhotoCaptured)
    val currentOnError by rememberUpdatedState(onError)

    var showSourcePicker by remember { mutableStateOf(false) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                ChatMediaHelper.readImageBytes(context, uri)
            }
            if (bytes != null && bytes.isNotEmpty()) {
                currentOnPhotoCaptured(uri, bytes)
            } else {
                currentOnError(UiText.StringResource(R.string.error_read_gallery_image))
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        val file = pendingCameraFile
        val uri = pendingCameraUri
        pendingCameraFile = null
        pendingCameraUri = null

        if (!success || uri == null) {
            file?.delete()
            return@rememberLauncherForActivityResult
        }

        coroutineScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                try {
                    ChatMediaHelper.readImageBytes(context, uri)
                } finally {
                    file?.delete()
                }
            }
            if (bytes != null && bytes.isNotEmpty()) {
                currentOnPhotoCaptured(uri, bytes)
            } else {
                currentOnError(UiText.StringResource(R.string.error_camera_capture_failed))
            }
        }
    }

    val launchCameraIntent: () -> Unit = {
        runCatching {
            val (file, uri) = ChatMediaHelper.createCameraPhotoFile(context)
            pendingCameraFile = file
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        }.onFailure {
            pendingCameraFile?.delete()
            pendingCameraFile = null
            pendingCameraUri = null
            currentOnError(UiText.StringResource(R.string.error_camera_unavailable))
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        if (granted) {
            launchCameraIntent()
        } else {
            currentOnError(UiText.StringResource(R.string.error_camera_permission_denied))
        }
    }

    val requestAndLaunchCamera: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchCameraIntent()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val controller = remember {
        PhotoCaptureController(
            onLaunchGallery = {
                galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onLaunchCamera = requestAndLaunchCamera,
            onShowSheetChanged = { showSourcePicker = it }
        )
    }

    return controller to showSourcePicker
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageSourcePickerSheet(
    onDismiss: () -> Unit,
    onTakePhoto: () -> Unit,
    onChooseGallery: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.sheet_photo_source_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.sheet_photo_source_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            PhotoSourceOptionCard(
                icon = Icons.Default.CameraAlt,
                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                title = stringResource(R.string.sheet_photo_camera_title),
                subtitle = stringResource(R.string.sheet_photo_camera_desc),
                onClick = {
                    onDismiss()
                    onTakePhoto()
                }
            )

            PhotoSourceOptionCard(
                icon = Icons.Default.PhotoLibrary,
                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                title = stringResource(R.string.sheet_photo_gallery_title),
                subtitle = stringResource(R.string.sheet_photo_gallery_desc),
                onClick = {
                    onDismiss()
                    onChooseGallery()
                }
            )
        }
    }
}

@Composable
private fun PhotoSourceOptionCard(
    icon: ImageVector,
    iconContainerColor: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = iconContainerColor,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
            )
        }
    }
}
