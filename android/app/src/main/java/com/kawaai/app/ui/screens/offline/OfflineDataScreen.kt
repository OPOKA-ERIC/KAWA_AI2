package com.kawaai.app.ui.screens.offline

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kawaai.app.R
import com.kawaai.app.data.treatment.TreatmentCatalog
import com.kawaai.app.domain.model.WeatherBundle
import com.kawaai.app.ui.MainViewModel
import com.kawaai.app.ui.components.*
import com.kawaai.app.ui.theme.*
import java.text.DateFormat
import java.util.Date

@Composable
fun OfflineDataScreen(
    viewModel: MainViewModel,
    weather: WeatherBundle?,
    onBack: () -> Unit,
    onHistory: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    var confirmClear by remember { mutableStateOf(false) }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.offline_clear_title), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.offline_clear_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAllScans()
                        confirmClear = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SeverityRed),
                ) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    val weatherUpdated = weather?.summary?.fetchedAt?.let {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it))
    }

    Scaffold(
        containerColor = ScreenBg,
        topBar = { KawaTopBar(title = stringResource(R.string.offline_title), onBack = onBack) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OfflineItem(
                icon = Icons.Outlined.Memory,
                title = stringResource(R.string.offline_model_title),
                body = stringResource(R.string.offline_model_body),
            )
            OfflineItem(
                icon = Icons.Outlined.MedicalServices,
                title = stringResource(R.string.offline_treatments_title),
                body = stringResource(R.string.offline_treatments_body, TreatmentCatalog.all.size),
            )
            OfflineItem(
                icon = Icons.Outlined.History,
                title = stringResource(R.string.offline_scans_title),
                body = stringResource(R.string.offline_scans_body, state.scans.size),
            )
            OfflineItem(
                icon = Icons.Outlined.Cloud,
                title = stringResource(R.string.offline_weather_title),
                body = if (weatherUpdated != null) {
                    stringResource(R.string.offline_weather_body, weatherUpdated)
                } else {
                    stringResource(R.string.offline_weather_none)
                },
            )

            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.offline_note),
                fontSize = 13.sp,
                color = TextSecondary,
            )

            Spacer(Modifier.height(8.dp))
            KawaPrimaryButton(
                text = if (state.weatherLoading) {
                    stringResource(R.string.label_loading)
                } else {
                    stringResource(R.string.action_refresh)
                },
                onClick = viewModel::refreshWeather,
                enabled = !state.weatherLoading && !state.farm.isOffline,
                leadingIcon = Icons.Outlined.Refresh,
            )
            KawaOutlinedButton(
                text = stringResource(R.string.action_view_history),
                onClick = onHistory,
                leadingIcon = Icons.Outlined.History,
            )
            TextButton(
                onClick = { confirmClear = true },
                modifier = Modifier.fillMaxWidth(),
                enabled = state.scans.isNotEmpty(),
            ) {
                Text(stringResource(R.string.offline_clear_title), color = SeverityRed)
            }
        }
    }
}

@Composable
private fun OfflineItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
) {
    Surface(shape = RoundedCornerShape(14.dp), color = CardWhite, shadowElevation = 1.dp) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(44.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = KawaGreen, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(body, fontSize = 13.sp, color = TextSecondary)
            }
        }
    }
}
