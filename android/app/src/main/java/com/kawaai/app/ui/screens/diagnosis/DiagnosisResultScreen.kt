package com.kawaai.app.ui.screens.diagnosis

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kawaai.app.R
import com.kawaai.app.domain.model.ConfidenceBand
import com.kawaai.app.domain.model.DiseaseCatalog
import com.kawaai.app.domain.model.Treatment
import com.kawaai.app.domain.model.TreatmentType
import com.kawaai.app.ui.MainViewModel
import com.kawaai.app.ui.components.*
import com.kawaai.app.ui.theme.*
import java.io.File
import java.text.NumberFormat
import java.util.Locale

@Composable
fun DiagnosisResultScreen(
    scanId: String,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onViewHistory: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    val scan = state.scans.firstOrNull { it.id == scanId }
    var selectedTab by remember(scanId) { mutableIntStateOf(0) }

    if (scan == null) {
        Scaffold(
            containerColor = ScreenBg,
            topBar = { KawaTopBar(title = stringResource(R.string.diagnosis_title), onBack = onBack) },
        ) { padding ->
            EmptyState(
                title = stringResource(R.string.diagnosis_not_found),
                subtitle = stringResource(R.string.history_empty_body),
                actionLabel = stringResource(R.string.action_view_history),
                onAction = onViewHistory,
                modifier = Modifier.padding(padding),
            )
        }
        return
    }

    val disease = DiseaseCatalog.forClassName(scan.predictedClass)
    val treatments by produceState(initialValue = emptyList<Treatment>(), scan.predictedClass) {
        value = viewModel.treatmentsFor(disease?.diseaseCode ?: scan.predictedClass)
    }
    val type = when (selectedTab) {
        0 -> TreatmentType.BIOLOGICAL
        1 -> TreatmentType.CHEMICAL
        else -> TreatmentType.CULTURAL
    }
    val visibleTreatments = treatments.filter { it.type == type }
    val bandTint = when (scan.confidenceBand) {
        ConfidenceBand.HIGH -> KawaGreen
        ConfidenceBand.MODERATE -> AdvisorMed
        ConfidenceBand.INCONCLUSIVE -> SeverityRed
    }

    Scaffold(
        containerColor = ScreenBg,
        topBar = { KawaTopBar(title = stringResource(R.string.diagnosis_title), onBack = onBack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MintSurface),
                ) {
                    if (File(scan.imageUri).exists()) {
                        AsyncImage(
                            model = File(scan.imageUri),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            Icons.Outlined.Eco,
                            contentDescription = null,
                            tint = KawaGreen,
                            modifier = Modifier.align(Alignment.Center).size(64.dp),
                        )
                    }
                    val bandColor = when (scan.confidenceBand) {
                        ConfidenceBand.HIGH -> KawaGreen
                        ConfidenceBand.MODERATE -> AdvisorMed
                        ConfidenceBand.INCONCLUSIVE -> SeverityRed
                    }
                    StatusPill(
                        text = stringResource(
                            when (scan.confidenceBand) {
                                ConfidenceBand.HIGH -> R.string.band_high
                                ConfidenceBand.MODERATE -> R.string.band_moderate
                                ConfidenceBand.INCONCLUSIVE -> R.string.band_inconclusive
                            }
                        ),
                        color = bandColor,
                        modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                    )
                }
            }

            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        scan.displayName,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                    )
                    disease?.scientificName?.takeIf { it.isNotBlank() && it != "—" }?.let { scientific ->
                        Text(
                            scientific,
                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                            color = TextSecondary,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.label_confidence_band, "${(scan.confidence * 100).toInt()}%"),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = bandTint,
                    )
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { scan.confidence.toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = bandTint,
                        trackColor = MintSurface,
                    )
                    if (scan.confidenceBand == ConfidenceBand.INCONCLUSIVE) {
                        Spacer(Modifier.height(10.dp))
                        Surface(shape = RoundedCornerShape(10.dp), color = WarnBannerBg) {
                            Text(
                                stringResource(R.string.diagnosis_inconclusive_hint),
                                modifier = Modifier.padding(12.dp),
                                fontSize = 14.sp,
                                color = TextPrimary,
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        scan.explanation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                    disease?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            stringResource(R.string.diagnosis_severity, it.severity),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.diagnosis_model, scan.modelVersion),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }

            if (scan.topK.isNotEmpty()) {
                item {
                    Text(
                        stringResource(R.string.diagnosis_top_predictions),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                }
                item {
                    KawaCard(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            scan.topK.take(4).forEach { prediction ->
                                val name = DiseaseCatalog.forClassName(prediction.className)?.displayName
                                    ?: prediction.className
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(name, fontSize = 13.sp, color = TextPrimary, modifier = Modifier.weight(1f))
                                    Text(
                                        "${(prediction.probability * 100).toInt()}%",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextSecondary,
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { prediction.probability },
                                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                                    color = KawaGreen,
                                    trackColor = MintSurface,
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(16.dp))
                Text(
                    stringResource(R.string.diagnosis_ranked_treatments),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(Modifier.height(10.dp))
            }

            item {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(DisabledGrey),
                ) {
                    listOf(
                        stringResource(R.string.diagnosis_tab_biological),
                        stringResource(R.string.diagnosis_tab_chemical),
                        stringResource(R.string.diagnosis_tab_cultural),
                    ).forEachIndexed { index, label ->
                        val isSelected = selectedTab == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(24.dp))
                                .background(if (isSelected) KawaGreen else Color.Transparent)
                                .clickable { selectedTab = index }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) CardWhite else TextSecondary,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            if (visibleTreatments.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.diagnosis_no_treatment),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            } else {
                items(visibleTreatments.size) { i ->
                    TreatmentCard(
                        treatment = visibleTreatments[i],
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }
            }

            item {
                Spacer(Modifier.height(10.dp))
                TextButton(
                    onClick = onViewHistory,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.action_view_history), color = KawaGreen)
                }
            }
        }
    }
}

@Composable
private fun TreatmentCard(treatment: Treatment, modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    val numberFormat = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }
    val typeLabel = stringResource(
        when (treatment.type) {
            TreatmentType.BIOLOGICAL -> R.string.treatment_biological
            TreatmentType.CHEMICAL -> R.string.treatment_chemical
            TreatmentType.CULTURAL -> R.string.treatment_cultural
        }
    )
    val typeColor = when (treatment.type) {
        TreatmentType.BIOLOGICAL -> KawaGreen
        TreatmentType.CHEMICAL -> KawaGreenDark
        TreatmentType.CULTURAL -> AdvisorMed
    }

    KawaCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RankBadge(treatment.rank)
                Spacer(Modifier.width(8.dp))
                Text(
                    treatment.name,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(typeLabel, typeColor)
            }

            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                MetricCell(
                    stringResource(R.string.diagnosis_effectiveness),
                    stringResource(R.string.diagnosis_effectiveness_value, treatment.effectiveness),
                    Modifier.weight(1f),
                )
                MetricCell(
                    stringResource(R.string.diagnosis_cost),
                    stringResource(
                        R.string.diagnosis_cost_value,
                        numberFormat.format(treatment.costUgxMin),
                        numberFormat.format(treatment.costUgxMax),
                    ),
                    Modifier.weight(1.2f),
                )
                MetricCell(
                    stringResource(R.string.diagnosis_env_impact),
                    treatment.environmentalImpact.replaceFirstChar { it.uppercase() },
                    Modifier.weight(1f),
                    if (treatment.environmentalImpact == "low") ImpactLow else ImpactMedium,
                )
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                MetricCell(
                    stringResource(R.string.diagnosis_method),
                    treatment.applicationMethod,
                    Modifier.weight(1f),
                )
                MetricCell(
                    stringResource(R.string.diagnosis_duration),
                    treatment.dosage,
                    Modifier.weight(1f),
                )
                Spacer(Modifier.weight(0.6f))
            }

            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.diagnosis_precautions),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
            Text(treatment.precautions, style = MaterialTheme.typography.bodySmall, color = TextPrimary)

            if (treatment.withdrawalDays > 0) {
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.diagnosis_withdrawal, treatment.withdrawalDays),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }

            Spacer(Modifier.height(6.dp))
            Row {
                Text(
                    stringResource(R.string.diagnosis_tradeoffs) + ": ",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = RankBronze,
                )
                Text(treatment.tradeoff, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MintBorder)

            Row(
                modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.diagnosis_view_details),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = KawaGreen,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    if (expanded) Icons.Outlined.ExpandMore else Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = KawaGreen,
                    modifier = Modifier.size(18.dp),
                )
            }

            if (expanded) {
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.diagnosis_apply_details),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
                Text(treatment.instructions, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.diagnosis_source) + ": " + treatment.sourceCitation,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun MetricCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = TextPrimary,
) {
    Column(modifier = modifier.padding(vertical = 2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text(
            value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
        )
    }
}
