package com.kawaai.app.ui.screens.scan

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.kawaai.app.R
import com.kawaai.app.ui.MainViewModel
import com.kawaai.app.ui.components.*
import com.kawaai.app.ui.theme.*
import java.io.File

@Composable
fun ScanEntryScreen(
    viewModel: MainViewModel,
    onScanComplete: (String) -> Unit,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    val scanState = state.scan
    var pendingFile by remember { mutableStateOf<File?>(null) }
    var launchError by remember { mutableStateOf<String?>(null) }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val file = pendingFile
        pendingFile = null
        if (success && file != null) {
            viewModel.analyzeCapturedFile(file.absolutePath)
        } else {
            file?.delete()
        }
    }

    val onPicked: (Uri?) -> Unit = { uri -> uri?.let(viewModel::importFromGallery) }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia(), onPicked)
    val pickImageLegacy = rememberLauncherForActivityResult(ActivityResultContracts.GetContent(), onPicked)

    val openGallery: () -> Unit = {
        runCatching {
            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }.recoverCatching {
            pickImageLegacy.launch("image/*")
        }.onFailure {
            launchError = context.getString(R.string.scan_gallery_unavailable)
        }
    }

    val onlineConsentAsked by viewModel.onlineConsentAsked.collectAsState()
    if (onlineConsentAsked == false) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.online_consent_title)) },
            text = { Text(stringResource(R.string.online_consent_body)) },
            confirmButton = {
                TextButton(onClick = { viewModel.answerOnlineConsent(true) }) {
                    Text(stringResource(R.string.online_consent_yes))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.answerOnlineConsent(false) }) {
                    Text(stringResource(R.string.online_consent_no))
                }
            },
        )
    }

    LaunchedEffect(scanState.completedScanId) {
        val id = scanState.completedScanId
        if (id != null) {
            viewModel.consumeScanNavigation()
            onScanComplete(id)
        }
    }

    Scaffold(
        containerColor = ScreenBg,
        topBar = { KawaTopBar(title = stringResource(R.string.scan_title), onBack = onBack) },
        bottomBar = { KawaBottomBar(selected = "scan", onNavigate = onNavigate) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(12.dp))

            Surface(shape = RoundedCornerShape(12.dp), color = MintSurface) {
                Column(
                    Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        stringResource(R.string.scan_photo_tips),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                    )
                    TipRow(Icons.Outlined.CheckCircle, KawaGreen, stringResource(R.string.scan_tip_fill_frame))
                    TipRow(Icons.Outlined.CheckCircle, KawaGreen, stringResource(R.string.scan_tip_light))
                    TipRow(Icons.Outlined.Cancel, SeverityRed, stringResource(R.string.scan_tip_avoid_blur))
                    TipRow(Icons.Outlined.Cancel, SeverityRed, stringResource(R.string.scan_tip_avoid_wet))
                }
            }

            Spacer(Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF1A1A1A))
                    .clickable(onClickLabel = stringResource(R.string.scan_upload_gallery)) { openGallery() },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.radialGradient(listOf(Color(0xFF2A3A2A), Color(0xFF0D1A0D)))
                    )
                )
                Box(
                    modifier = Modifier
                        .width(190.dp)
                        .height(230.dp)
                        .clip(RoundedCornerShape(80.dp))
                        .border(2.dp, KawaGreen.copy(alpha = 0.8f), RoundedCornerShape(80.dp)),
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Outlined.CameraAlt,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.35f),
                        modifier = Modifier.size(48.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.scan_tip),
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.16f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.Outlined.PhotoLibrary,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                stringResource(R.string.scan_upload_gallery),
                                fontSize = 12.sp,
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            if (scanState.running) {
                CircularProgressIndicator(color = KawaGreen, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.scan_analysing),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )
                Spacer(Modifier.height(16.dp))
            } else {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier.size(80.dp).clip(CircleShape).background(KawaGreen.copy(alpha = 0.2f)),
                    )
                    Button(
                        onClick = {
                            runCatching {
                                val file = viewModel.createCaptureFile()
                                pendingFile = file
                                val uri = FileProvider.getUriForFile(context, viewModel.captureAuthority, file)
                                takePicture.launch(uri)
                            }.onFailure {
                                pendingFile?.delete()
                                pendingFile = null
                                launchError = context.getString(R.string.scan_camera_unavailable)
                            }
                        },
                        modifier = Modifier.size(64.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = KawaGreen),
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Icon(Icons.Outlined.CameraAlt, stringResource(R.string.scan_take_photo), modifier = Modifier.size(28.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.scan_take_photo), fontSize = 14.sp, color = TextSecondary)

                Spacer(Modifier.height(12.dp))
                KawaOutlinedButton(
                    text = stringResource(R.string.scan_upload_gallery),
                    onClick = openGallery,
                    leadingIcon = Icons.Outlined.PhotoLibrary,
                    modifier = Modifier.fillMaxWidth(0.8f),
                )
            }

            val error = launchError ?: scanState.error
            if (error != null) {
                Spacer(Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SeverityRedBg,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.ErrorOutline, null, tint = SeverityRed, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.scan_error_title),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = SeverityRed,
                            )
                            Text(error, fontSize = 13.sp, color = TextPrimary)
                        }
                        TextButton(onClick = {
                            launchError = null
                            viewModel.clearScanError()
                        }) {
                            Text(stringResource(R.string.action_ok), color = KawaGreen)
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                stringResource(R.string.scan_examples),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                modifier = Modifier.align(Alignment.Start),
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PhotoExample(
                    modifier = Modifier.weight(1f),
                    isGood = true,
                    label = stringResource(R.string.scan_good_example),
                    rule = stringResource(R.string.scan_good_rule),
                    bgColor = MintSurface,
                )
                PhotoExample(
                    modifier = Modifier.weight(1f),
                    isGood = false,
                    label = stringResource(R.string.scan_bad_example),
                    rule = stringResource(R.string.scan_bad_rule),
                    bgColor = SeverityRedBg,
                )
            }

            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.scan_privacy_note),
                fontSize = 12.sp,
                color = TextSecondary,
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TipRow(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        Text(text, fontSize = 14.sp, color = TextPrimary)
    }
}

@Composable
private fun PhotoExample(
    modifier: Modifier,
    isGood: Boolean,
    label: String,
    rule: String,
    bgColor: Color,
) {
    Surface(modifier = modifier, shape = RoundedCornerShape(12.dp), color = bgColor) {
        Column(
            Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isGood) KawaGreen.copy(alpha = 0.15f) else SeverityRed.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (isGood) Icons.Outlined.Yard else Icons.Outlined.HideImage,
                    null,
                    tint = if (isGood) KawaGreen else SeverityRed,
                    modifier = Modifier.size(34.dp),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(
                    if (isGood) Icons.Outlined.CheckCircle else Icons.Outlined.Cancel,
                    null,
                    tint = if (isGood) KawaGreen else SeverityRed,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    label,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isGood) KawaGreen else SeverityRed,
                )
            }
            Text(rule, fontSize = 12.sp, color = TextSecondary)
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun ScanPreview() {
    KawaAITheme { }
}
