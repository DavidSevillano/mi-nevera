package com.burixer85.minevera.image.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.burixer85.minevera.R
import com.burixer85.minevera.core.presentation.theme.AppColors
import com.burixer85.minevera.core.presentation.theme.AppType
import com.burixer85.minevera.core.presentation.theme.bold

/**
 * Lets the user change a product's picture: a photo found on the internet by the product's name,
 * one taken with the camera or picked from the gallery, or just an emoji.
 */
@Composable
fun ProductImagePicker(
    productName: String,
    emoji: String,
    hasPhoto: Boolean,
    onPick: (imageUrl: String?, emoji: String) -> Unit,
    onDismiss: () -> Unit,
    viewModel: ImagePickerViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(productName) { viewModel.open(productName) }

    // Kept across a configuration change while the camera app is open.
    var pendingPhoto by rememberSaveable { mutableStateOf<String?>(null) }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        val address = pendingPhoto ?: return@rememberLauncherForActivityResult
        pendingPhoto = null
        if (taken) onPick(address, emoji) else viewModel.discard(address)
    }
    fun openCamera() {
        val photo = viewModel.newPhoto()
        pendingPhoto = photo.address
        takePicture.launch(photo.uri)
    }
    val askCamera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) openCamera()
    }
    val pickFromGallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) viewModel.import(uri) { address -> onPick(address, emoji) }
    }

    ImagePickerSheet(
        state = state,
        emoji = emoji,
        hasPhoto = hasPhoto,
        onQueryChange = viewModel::onQueryChange,
        onSearch = viewModel::search,
        onPick = onPick,
        onCamera = {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            if (granted) openCamera() else askCamera.launch(Manifest.permission.CAMERA)
        },
        onGallery = {
            pickFromGallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onDismiss = onDismiss,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImagePickerSheet(
    state: ImagePickerState,
    emoji: String,
    hasPhoto: Boolean,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onPick: (imageUrl: String?, emoji: String) -> Unit,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = AppColors.Surface,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(stringResource(R.string.image_title), style = AppType.Title17)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
                ActionTile(Icons.Rounded.PhotoCamera, stringResource(R.string.image_camera), onCamera, Modifier.weight(1f))
                ActionTile(Icons.Rounded.PhotoLibrary, stringResource(R.string.image_gallery), onGallery, Modifier.weight(1f))
                if (hasPhoto) {
                    ActionTile(Icons.Rounded.Delete, stringResource(R.string.image_remove), { onPick(null, emoji) }, Modifier.weight(1f))
                }
            }

            Text(
                stringResource(R.string.image_internet),
                style = AppType.Body14.bold(),
                modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
            )
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                singleLine = true,
                placeholder = { Text(stringResource(R.string.image_search), style = AppType.Body14) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = AppColors.Ink60) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                textStyle = AppType.Body14,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AppColors.Accent,
                    unfocusedBorderColor = AppColors.Divider,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            when {
                state.loading -> CircularProgressIndicator(
                    color = AppColors.Accent,
                    modifier = Modifier.padding(vertical = 24.dp).size(28.dp).align(Alignment.CenterHorizontally),
                )
                state.nothingFound -> Text(
                    stringResource(R.string.image_nothing),
                    style = AppType.Body14,
                    color = AppColors.Ink60,
                    modifier = Modifier.padding(vertical = 24.dp).align(Alignment.CenterHorizontally),
                )
                else -> PhotoGrid(state.photos, onPick = { onPick(it, emoji) })
            }

            Text(
                stringResource(R.string.image_emoji),
                style = AppType.Body14.bold(),
                modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(FoodEmojis) { option ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (option == emoji && !hasPhoto) AppColors.AccentSoft else AppColors.Background)
                            .clickable(role = Role.Button) { onPick(null, option) },
                    ) {
                        Text(option, fontSize = 24.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoGrid(photos: List<String>, onPick: (String) -> Unit) {
    val description = stringResource(R.string.image_photo)
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 12.dp).heightIn(max = 260.dp),
    ) {
        itemsIndexed(photos, key = { _, url -> url }) { index, url ->
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(AppColors.Background)
                    .semantics { contentDescription = description.format(index + 1) }
                    .clickable(role = Role.Button) { onPick(url) },
            )
        }
    }
}

@Composable
private fun ActionTile(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = AppColors.Background,
        contentColor = AppColors.Ink,
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Text(
                label,
                style = AppType.Label12.bold(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

private val FoodEmojis = listOf(
    "🥛", "🧀", "🥚", "🧈", "🥩", "🍗", "🥓", "🐟", "🍤", "🥬", "🥦", "🥕", "🍅", "🥒", "🍎", "🍌",
    "🍓", "🍊", "🥑", "🍞", "🥖", "🍕", "🍝", "🍚", "🥣", "🍰", "🍫", "🧃", "🍺", "🍷", "🛒",
)
