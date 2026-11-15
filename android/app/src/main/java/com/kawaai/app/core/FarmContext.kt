package com.kawaai.app.core

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.annotation.StringRes
import com.kawaai.app.R
import com.kawaai.app.domain.model.DayWeather

/**
 * Runtime farm state. It starts empty and is filled from the signed-in farmer's
 * profile and cached weather. Nothing here is demo data.
 */
data class FarmContext(
    val farmerName: String = "",
    val district: String = "",
    val variety: String = "",
    val cropStage: String = "",
    val language: String = "English",
    val isOffline: Boolean = false,
    val alertsEnabled: Boolean = true,
    val darkMode: Boolean = false,
    val latestDiagnosis: DiagnosisSummary? = null,
    val forecast: List<DayWeather> = emptyList(),
) {
    val hasProfile: Boolean get() = farmerName.isNotBlank() && district.isNotBlank()
    val hasWeather: Boolean get() = forecast.isNotEmpty()
}

data class DiagnosisSummary(
    val id: String,
    val diseaseName: String,
    val confidence: Int,
    val daysAgo: Int,
    val status: String,                    // Treating | Recovered | Healthy
    val nextTreatmentStep: String = "",
)

data class FarmAdvice(
    @StringRes val titleRes: Int,
    val titleArgs: List<Any> = emptyList(),
    @StringRes val reasonRes: Int,
    val reasonArgs: List<Any> = emptyList(),
    val priority: Priority,
    val isActionable: Boolean = true,      // false = informational, no checkbox
)

enum class Priority { DO_TODAY, THIS_WEEK, CAN_WAIT, AVOID }

/**
 * Single rules engine for the activity advisor. It returns no advice when there
 * is no weather data — the app must never invent a forecast or a treatment.
 */
fun deriveAdvice(ctx: FarmContext): List<FarmAdvice> {
    val forecast = ctx.forecast
    if (forecast.isEmpty()) return emptyList()

    val rainToday = (forecast.firstOrNull()?.rainPct ?: 0) >= 50
    val rainNext3 = forecast.take(3).any { it.rainPct >= 50 }
    // First dry day index (0-based)
    val firstDryIdx = forecast.indexOfFirst { it.rainPct < 50 }
    val firstDryDay = if (firstDryIdx >= 0) forecast[firstDryIdx].day else "later"
    val dryDaysCount = forecast.count { it.rainPct < 50 }
    val isFlowering = ctx.cropStage == "Flowering"
    val isSeedling = ctx.cropStage == "Seedling"
    val hasDiagnosis = ctx.latestDiagnosis?.status == "Treating"

    return buildList {
        // Mulching — only suggest on dry ground
        if (rainToday) {
            add(
                FarmAdvice(
                    titleRes = R.string.advice_mulch_later_title,
                    reasonRes = R.string.advice_mulch_later_reason,
                    titleArgs = listOf(firstDryDay),
                    priority = Priority.THIS_WEEK,
                    isActionable = false,
                )
            )
        } else {
            add(
                FarmAdvice(
                    titleRes = R.string.advice_mulch_now_title,
                    reasonRes = R.string.advice_mulch_now_reason,
                    priority = Priority.DO_TODAY,
                )
            )
        }

        // Watering — only for seedlings
        if (isSeedling && dryDaysCount >= 3) {
            add(
                FarmAdvice(
                    titleRes = R.string.advice_water_title,
                    reasonRes = R.string.advice_water_reason,
                    reasonArgs = listOf(dryDaysCount),
                    priority = Priority.DO_TODAY,
                )
            )
        }

        // Spraying — link to active diagnosis, avoid rain and flowering bloom
        if (hasDiagnosis) {
            val treatment = ctx.latestDiagnosis?.nextTreatmentStep?.takeIf { it.isNotBlank() } ?: "treatment"
            if (rainToday || rainNext3) {
                add(
                    FarmAdvice(
                        titleRes = R.string.advice_spray_later_title,
                        reasonRes = R.string.advice_spray_later_reason,
                        titleArgs = listOf(firstDryDay),
                        reasonArgs = listOf(treatment, firstDryDay),
                        priority = Priority.CAN_WAIT,
                        isActionable = false,
                    )
                )
            } else if (isFlowering) {
                add(
                    FarmAdvice(
                        titleRes = R.string.advice_spray_flowering_title,
                        reasonRes = R.string.advice_spray_flowering_reason,
                        reasonArgs = listOf(treatment),
                        priority = Priority.THIS_WEEK,
                    )
                )
            } else {
                add(
                    FarmAdvice(
                        titleRes = R.string.advice_spray_now_title,
                        reasonRes = R.string.advice_spray_now_reason,
                        titleArgs = listOf(treatment),
                        reasonArgs = listOf(treatment),
                        priority = Priority.DO_TODAY,
                    )
                )
            }
        }

        // Weeding — always useful, not urgent
        add(
            FarmAdvice(
                titleRes = R.string.advice_weed_title,
                reasonRes = R.string.advice_weed_reason,
                priority = Priority.THIS_WEEK,
            )
        )

        // Dry-spell alert
        if (dryDaysCount >= 4 && !rainToday) {
            add(
                FarmAdvice(
                    titleRes = R.string.advice_dry_title,
                    reasonRes = R.string.advice_dry_reason,
                    reasonArgs = listOf(dryDaysCount),
                    priority = Priority.DO_TODAY,
                )
            )
        }
    }
}

/** Best spray day from forecast (first dry day), or null when no dry day is known. */
fun bestSprayDay(forecast: List<DayWeather>): String? =
    forecast.firstOrNull { it.rainPct < 50 }?.day

class FarmContextState {
    var context by mutableStateOf(FarmContext())
    fun update(block: FarmContext.() -> FarmContext) { context = context.block() }
}

val LocalFarmContext = compositionLocalOf { FarmContextState() }
