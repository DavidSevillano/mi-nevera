package com.burixer85.minevera.scan.presentation

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import com.burixer85.minevera.scan.presentation.component.KnownProductsSheet
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Check
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.clickable
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.burixer85.minevera.R
import com.burixer85.minevera.core.domain.model.KnownProduct
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.core.presentation.component.ExpiryDatePickerDialog
import com.burixer85.minevera.core.presentation.component.PrimaryButton
import com.burixer85.minevera.core.presentation.theme.AppColors
import com.burixer85.minevera.core.presentation.theme.AppType
import com.burixer85.minevera.core.presentation.theme.LightPalette
import com.burixer85.minevera.core.presentation.theme.bold
import com.burixer85.minevera.core.presentation.theme.tabular
import com.burixer85.minevera.scan.presentation.camera.CameraPreview
import com.burixer85.minevera.scan.presentation.camera.ScanAnalyzer
import com.burixer85.minevera.scan.presentation.component.CreateProductSheet
import com.burixer85.minevera.scan.presentation.component.ImagePickerSlot
import com.burixer85.minevera.scan.presentation.component.NoCodeSheet
import com.burixer85.minevera.image.presentation.ProductImagePicker
import com.burixer85.minevera.scan.presentation.component.ManualEntrySheet
import com.burixer85.minevera.scan.presentation.component.ScanTray
import com.burixer85.minevera.scan.presentation.component.StepIndicator
import java.time.Clock
import java.time.LocalDate

private val CameraBackground = Color(0xFF101311)

@Composable
fun ScanRoute(
    onClose: () -> Unit,
    onReview: () -> Unit,
    clock: Clock,
    viewModel: ScanViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = LocalActivity.current
    val haptic = LocalHapticFeedback.current

    fun hasCamera() =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    var granted by remember { mutableStateOf(hasCamera()) }
    var canAsk by rememberSaveable { mutableStateOf(true) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        if (!ok) {
            canAsk = activity != null &&
                ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
        }
    }
    LaunchedEffect(Unit) { if (!granted) permissionLauncher.launch(Manifest.permission.CAMERA) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { granted = hasCamera() }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ScanEffect.Haptic -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                ScanEffect.GoToReview -> onReview()
            }
        }
    }

    val analyzer = remember(viewModel) {
        ScanAnalyzer(
            stepProvider = { viewModel.state.value.step },
            onBarcodes = viewModel::onBarcodes,
            onTextLines = viewModel::onTextLines,
        )
    }
    DisposableEffect(analyzer) { onDispose { analyzer.close() } }

    ScanScreen(
        state = state,
        today = LocalDate.now(clock),
        permissionGranted = granted,
        canAskPermission = canAsk,
        onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
        onOpenSettings = {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
            )
        },
        onClose = onClose,
        onToggleTorch = viewModel::onToggleTorch,
        onManualName = viewModel::onManualName,
        onManualDate = viewModel::onManualDate,
        onManualEntry = viewModel::onManualEntry,
        onPlusOne = viewModel::onPlusOne,
        onMinusOne = viewModel::onMinusOne,
        onOtherDate = viewModel::onOtherDate,
        onGoOnWithLastTime = viewModel::onGoOnWithLastTime,
        onStartOver = viewModel::onStartOver,
        onCancelProduct = viewModel::onCancelProduct,
        onAcceptDetectedDate = viewModel::onAcceptDetectedDate,
        onKnownProductPicked = viewModel::onKnownProductPicked,
        onChangeLastDate = viewModel::onChangeLastDate,
        onOwnProductPicked = viewModel::onOwnProductPicked,
        onCreateProduct = viewModel::onCreateProduct,
        imagePicker = { name, emoji, hasPhoto, onPick, onDismiss -> ProductImagePicker(name, emoji, hasPhoto, onPick, onDismiss) },
        onPaused = viewModel::onPaused,
        onFinish = viewModel::onFinish,
        cameraContent = { CameraPreview(analyzer, state.torchOn, Modifier.fillMaxSize()) },
    )
}

@Composable
fun ScanScreen(
    state: ScanUiState,
    today: LocalDate,
    permissionGranted: Boolean,
    canAskPermission: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
    onToggleTorch: () -> Unit,
    onManualName: (String) -> Unit,
    onManualDate: (LocalDate) -> Unit,
    onManualEntry: (String, LocalDate, StorageLocation) -> Unit,
    onPlusOne: () -> Unit,
    onMinusOne: () -> Unit,
    onOtherDate: () -> Unit,
    onGoOnWithLastTime: () -> Unit,
    onStartOver: () -> Unit,
    onCancelProduct: () -> Unit,
    onAcceptDetectedDate: () -> Unit,
    onKnownProductPicked: (KnownProduct) -> Unit,
    onChangeLastDate: (LocalDate) -> Unit,
    onOwnProductPicked: (KnownProduct) -> Unit,
    onCreateProduct: (KnownProduct) -> Unit,
    imagePicker: ImagePickerSlot,
    onPaused: (Boolean) -> Unit,
    onFinish: () -> Unit,
    cameraContent: @Composable () -> Unit,
) {
    var showFreshPicker by remember { mutableStateOf(false) }
    var showManualEntry by remember { mutableStateOf(false) }
    var pickingDate by remember { mutableStateOf(false) }
    var showKnownProducts by remember { mutableStateOf(false) }
    var changingLastDate by remember { mutableStateOf(false) }
    // Making a product by hand: false for any product, true for a tapper.
    var creating by remember { mutableStateOf<Boolean?>(null) }
    val dialogOpen = creating != null || showFreshPicker || showManualEntry || pickingDate || changingLastDate || showKnownProducts || state.leftFromLastTime > 0
    LaunchedEffect(dialogOpen) { onPaused(dialogOpen) }

    Box(Modifier.fillMaxSize().background(CameraBackground)) {
        if (permissionGranted) cameraContent()

        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                RoundIconButton(Icons.Rounded.Close, stringResource(R.string.scan_close), onClose)
                Text(
                    stringResource(R.string.scan_mode),
                    style = AppType.Body14.bold(),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                if (permissionGranted) {
                    RoundIconButton(
                        if (state.torchOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                        stringResource(R.string.scan_torch),
                        onToggleTorch,
                    )
                } else {
                    Spacer(Modifier.size(48.dp))
                }
            }

            if (permissionGranted) {
                StepIndicator(state.step, Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp))
                Viewfinder(
                    detectedDate = state.detectedDateText.takeIf { state.step == ScanStep.DATE },
                    onAcceptDate = onAcceptDetectedDate,
                    // It gives up height first when a large font leaves no room for the tray.
                    modifier = Modifier.weight(VIEWFINDER_WEIGHT, fill = false).padding(horizontal = 40.dp, vertical = 24.dp),
                )
                Text(
                    stringResource(if (state.step == ScanStep.PRODUCT) R.string.scan_hint_product else R.string.scan_hint_date),
                    style = AppType.Body14,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
                if (state.step == ScanStep.PRODUCT && state.knownProducts.isNotEmpty()) {
                    Surface(
                        onClick = { showKnownProducts = true },
                        shape = RoundedCornerShape(24.dp),
                        color = Color.White,
                        contentColor = LightPalette.ink, // always on the dark camera, in light and dark mode

                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 18.dp),
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(stringResource(R.string.scan_my_products), style = AppType.Body14.bold())
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
            } else {
                PermissionPanel(
                    canAsk = canAskPermission,
                    onRequest = onRequestPermission,
                    onOpenSettings = onOpenSettings,
                    onManualAdd = { showManualEntry = true },
                    modifier = Modifier.weight(1f),
                )
            }

            ScanTray(
                state = state,
                onManualName = onManualName,
                onPlusOne = onPlusOne,
                onMinusOne = onMinusOne,
                onOtherDate = onOtherDate,
                onCancelProduct = onCancelProduct,
                onNoCode = { showFreshPicker = true },
                onManualDate = { pickingDate = true },
                onChangeLastDate = { changingLastDate = true },
                onFinish = onFinish,
                modifier = Modifier.padding(12.dp),
            )
        }
    }

    if (showFreshPicker) {
        NoCodeSheet(
            ownProducts = state.ownProducts,
            onPickOwn = {
                showFreshPicker = false
                onOwnProductPicked(it)
            },
            onCreate = {
                showFreshPicker = false
                creating = false
            },
            onTapper = {
                showFreshPicker = false
                creating = true
            },
            onDismiss = { showFreshPicker = false },
        )
    }
    creating?.let { tapper ->
        CreateProductSheet(
            tapper = tapper,
            imagePicker = imagePicker,
            onCreate = {
                creating = null
                onCreateProduct(it)
            },
            onDismiss = { creating = null },
        )
    }
    if (showKnownProducts) {
        KnownProductsSheet(
            products = state.knownProducts,
            onPick = {
                showKnownProducts = false
                onKnownProductPicked(it)
            },
            onDismiss = { showKnownProducts = false },
        )
    }
    if (showManualEntry) {
        ManualEntrySheet(
            today = today,
            onAdd = { name, date, location ->
                showManualEntry = false
                onManualEntry(name, date, location)
            },
            onDismiss = { showManualEntry = false },
        )
    }
    if (pickingDate) {
        ExpiryDatePickerDialog(today, onPick = onManualDate, onDismiss = { pickingDate = false })
    }
    val lastAdded = state.lastAdded
    if (changingLastDate && lastAdded != null) {
        ExpiryDatePickerDialog(lastAdded.expiryDate, onPick = onChangeLastDate, onDismiss = { changingLastDate = false })
    }
    if (state.leftFromLastTime > 0) {
        // Closing the dialog any other way keeps them: nothing scanned is lost by accident.
        AlertDialog(
            onDismissRequest = onGoOnWithLastTime,
            title = {
                Text(
                    pluralStringResource(R.plurals.scan_left_title, state.leftFromLastTime, state.leftFromLastTime),
                    style = AppType.Title17,
                )
            },
            text = { Text(stringResource(R.string.scan_left_body), style = AppType.Body14) },
            confirmButton = {
                TextButton(onClick = onGoOnWithLastTime) { Text(stringResource(R.string.scan_left_go_on)) }
            },
            dismissButton = {
                TextButton(onClick = onStartOver) {
                    Text(stringResource(R.string.scan_left_start_over), color = AppColors.Danger)
                }
            },
        )
    }
}

@Composable
private fun RoundIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = CircleShape, color = Color.White.copy(alpha = 0.14f), modifier = Modifier.size(48.dp)) {
        Icon(icon, contentDescription = description, tint = Color.White, modifier = Modifier.padding(12.dp))
    }
}

// Against the spacer under it (weight 1), so the viewfinder keeps its full height whenever it fits.
private const val VIEWFINDER_WEIGHT = 4f

/** Rounded corner brackets; the date being read shows in the middle so the user sees what the camera sees. */
@Composable
private fun Viewfinder(detectedDate: String?, onAcceptDate: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().heightIn(max = 200.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val arm = 28.dp.toPx()
            val stroke = 4.dp.toPx()
            val corners = listOf(
                Offset(0f, 0f) to Offset(1f, 1f),
                Offset(size.width, 0f) to Offset(-1f, 1f),
                Offset(0f, size.height) to Offset(1f, -1f),
                Offset(size.width, size.height) to Offset(-1f, -1f),
            )
            corners.forEach { (corner, direction) ->
                drawLine(Color.White, corner, corner + Offset(arm * direction.x, 0f), stroke, StrokeCap.Round)
                drawLine(Color.White, corner, corner + Offset(0f, arm * direction.y), stroke, StrokeCap.Round)
            }
        }
        if (detectedDate != null) {
            // Tapping the date the camera is showing uses it straight away.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppColors.Accent)
                    .clickable(onClickLabel = stringResource(R.string.scan_use_date), onClick = onAcceptDate)
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 14.dp),
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                Spacer(Modifier.size(8.dp))
                Text(detectedDate, style = AppType.Title17.tabular(), color = Color.White)
            }
        }
    }
}

@Composable
private fun PermissionPanel(
    canAsk: Boolean,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    onManualAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.size(72.dp).background(Color.White.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.scan_permission_title), style = AppType.Title17, color = Color.White)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.scan_permission_body),
            style = AppType.Body14,
            color = Color.White.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        PrimaryButton(
            text = stringResource(if (canAsk) R.string.scan_permission_allow else R.string.scan_permission_settings),
            onClick = if (canAsk) onRequest else onOpenSettings,
        )
        TextButton(onClick = onManualAdd, modifier = Modifier.padding(top = 8.dp).height(48.dp)) {
            Text(stringResource(R.string.scan_manual_add), style = AppType.Body14.bold(), color = Color.White)
        }
    }
}
