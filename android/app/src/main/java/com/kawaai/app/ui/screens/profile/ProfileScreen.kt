package com.kawaai.app.ui.screens.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kawaai.app.R
import com.kawaai.app.domain.model.FarmProfile
import com.kawaai.app.ui.MainViewModel
import com.kawaai.app.ui.components.*
import com.kawaai.app.ui.theme.*

private val DISTRICTS = listOf(
    "Mbale", "Bugisu", "Kasese", "Mbarara", "Masaka", "Luwero", "Mukono",
    "Kabale", "Rukungiri", "Bushenyi", "Nebbi", "Zombo", "Kapchorwa",
    "Sironko", "Bududa", "Manafwa", "Kampala", "Jinja", "Gulu", "Lira",
    "Fort Portal", "Hoima", "Soroti", "Tororo", "Iganga", "Wakiso", "Other",
)
private val VARIETIES = listOf("Robusta", "Arabica", "Mixed")

@Composable
fun ProfileScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    val user = state.user

    if (user == null) {
        Scaffold(
            containerColor = ScreenBg,
            topBar = { KawaTopBar(title = stringResource(R.string.profile_title), onBack = onBack) },
        ) { padding ->
            EmptyState(
                title = stringResource(R.string.login_no_saved_account),
                subtitle = "",
                modifier = Modifier.padding(padding),
            )
        }
        return
    }

    var fullName by remember(user.id) { mutableStateOf(user.fullName) }
    var district by remember(user.id) { mutableStateOf(user.district) }
    var variety by remember(user.id) { mutableStateOf(user.coffeeVariety) }
    var farmSize by remember(user.id) {
        mutableStateOf(if (user.farmSizeAcres > 0f) user.farmSizeAcres.toString() else "")
    }

    Scaffold(
        containerColor = ScreenBg,
        topBar = { KawaTopBar(title = stringResource(R.string.profile_title), onBack = onBack) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            KawaTextField(
                label = stringResource(R.string.label_full_name),
                value = fullName,
                onValueChange = { fullName = it },
                placeholder = stringResource(R.string.placeholder_full_name),
            )

            Column {
                Text(
                    stringResource(R.string.label_phone_number),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Text(
                    "+256 ${user.phone}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Text(
                    stringResource(R.string.profile_phone_readonly),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }

            KawaDropdownField(
                label = stringResource(R.string.label_district),
                placeholder = stringResource(R.string.placeholder_district_search),
                options = DISTRICTS,
                selected = district.ifBlank { null },
                onSelect = { district = it },
            )

            KawaTextField(
                label = stringResource(R.string.label_farm_size),
                value = farmSize,
                onValueChange = { farmSize = it.filter { ch -> ch.isDigit() || ch == '.' } },
                keyboardType = KeyboardType.Decimal,
            )

            Column {
                Text(
                    stringResource(R.string.label_coffee_variety),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                )
                Spacer(Modifier.height(8.dp))
                KawaChipRow(
                    options = VARIETIES,
                    selected = variety.ifBlank { null },
                    onSelect = { variety = it },
                )
            }

            Spacer(Modifier.height(8.dp))
            KawaPrimaryButton(
                text = stringResource(R.string.action_save),
                onClick = {
                    viewModel.saveFarmProfile(
                        FarmProfile(
                            userId = user.id,
                            fullName = fullName.trim(),
                            phone = user.phone,
                            district = district.trim(),
                            farmSizeAcres = farmSize.toFloatOrNull() ?: 0f,
                            coffeeVariety = variety,
                        )
                    )
                    onBack()
                },
                enabled = fullName.isNotBlank() && district.isNotBlank() && variety.isNotBlank(),
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}
