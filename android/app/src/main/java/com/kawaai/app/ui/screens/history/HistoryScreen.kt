package com.kawaai.app.ui.screens.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Yard
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kawaai.app.R
import com.kawaai.app.domain.model.ConfidenceBand
import com.kawaai.app.domain.model.ScanResult
import com.kawaai.app.ui.MainViewModel
import com.kawaai.app.ui.components.*
import com.kawaai.app.ui.theme.*
import java.io.File
import java.text.DateFormat
import java.util.Date

@Composable
fun HistoryScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenScan: (String) -> Unit,
) {
    val state by viewModel.state.collectAsState()
    var pendingDelete by remember { mutableStateOf<ScanResult?>(null) }

    pendingDelete?.let { scan ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.history_delete_title), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.history_delete_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteScan(scan.id)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SeverityRed),
                ) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    Scaffold(
        containerColor = ScreenBg,
        topBar = { KawaTopBar(title = stringResource(R.string.history_title), onBack = onBack) },
    ) { padding ->
        if (state.scans.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.history_empty_title),
                subtitle = stringResource(R.string.history_empty_body),
                modifier = Modifier.padding(padding),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
            ) {
                items(state.scans, key = { it.id }) { scan ->
                    HistoryRow(
                        scan = scan,
                        onClick = { onOpenScan(scan.id) },
                        onDelete = { pendingDelete = scan },
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(
    scan: ScanResult,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val bandColor = when (scan.confidenceBand) {
        ConfidenceBand.HIGH -> KawaGreen
        ConfidenceBand.MODERATE -> AdvisorMed
        ConfidenceBand.INCONCLUSIVE -> SeverityRed
    }
    val bandLabel = stringResource(
        when (scan.confidenceBand) {
            ConfidenceBand.HIGH -> R.string.band_high
            ConfidenceBand.MODERATE -> R.string.band_moderate
            ConfidenceBand.INCONCLUSIVE -> R.string.band_inconclusive
        }
    )
    val date = remember(scan.createdAt) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(scan.createdAt))
    }

    KawaCard(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MintSurface),
                contentAlignment = Alignment.Center,
            ) {
                if (File(scan.imageUri).exists()) {
                    AsyncImage(
                        model = File(scan.imageUri),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(Icons.Outlined.Yard, null, tint = KawaGreen, modifier = Modifier.size(28.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    scan.displayName,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                )
                Text(
                    stringResource(R.string.diagnosis_score, bandLabel, (scan.confidence * 100).toInt()),
                    fontSize = 13.sp,
                    color = bandColor,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(date, fontSize = 12.sp, color = TextSecondary)
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = SeverityRed,
                )
            }
        }
    }
}
