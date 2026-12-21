package com.kawaai.app.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kawaai.app.R
import com.kawaai.app.core.UgandaDistricts
import com.kawaai.app.ui.MainViewModel
import com.kawaai.app.ui.components.FieldLabel
import com.kawaai.app.ui.components.KawaPrimaryButton
import com.kawaai.app.ui.components.StepProgress
import com.kawaai.app.ui.theme.*

private val VARIETIES = listOf("Robusta", "Arabica", "Mixed")

private fun isValidPhone(p: String) = p.filter(Char::isDigit).length in 9..10

@Composable
fun RegisterScreen(
    viewModel: MainViewModel,
    onSuccess: () -> Unit,
    onLogin: () -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    var step by remember { mutableIntStateOf(1) }

    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var phoneTouched by remember { mutableStateOf(false) }

    var district by remember { mutableStateOf("") }
    var districtSearch by remember { mutableStateOf("") }
    var farmSize by remember { mutableIntStateOf(1) }
    var variety by remember { mutableStateOf("") }

    var usePin by remember { mutableStateOf(false) }
    var secret by remember { mutableStateOf("") }
    var confirmSecret by remember { mutableStateOf("") }
    var secretVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.clearAuthError() }

    val step1Valid = fullName.isNotBlank() && isValidPhone(phone)
    val districtValue = UgandaDistricts.resolve(district, districtSearch)
    val step2Valid = districtValue.isNotBlank() && variety.isNotBlank()
    val step3Valid = if (usePin) secret.length == 4 else secret.length >= 8 && secret == confirmSecret

    Scaffold(
        containerColor = ScreenBg,
        topBar = {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { if (step > 1) step-- else onBack() },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = TextPrimary,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.register_title),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                    )
                }
                Spacer(Modifier.height(8.dp))
                StepProgress(currentStep = step, totalSteps = 3)
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when (step) {
                    1 -> Step1(
                        name = fullName,
                        onName = { fullName = it },
                        phone = phone,
                        onPhone = {
                            phone = it.filter(Char::isDigit).take(10)
                            phoneTouched = true
                        },
                        phoneTouched = phoneTouched,
                    )
                    2 -> Step2(
                        districtSearch = districtSearch,
                        onDistrictSearch = {
                            districtSearch = it
                            if (it != district) district = ""
                        },
                        district = district,
                        onDistrict = {
                            district = it
                            districtSearch = it
                        },
                        farmSize = farmSize,
                        onFarmSize = { farmSize = it },
                        variety = variety,
                        onVariety = { variety = it },
                    )
                    else -> Step3(
                        usePin = usePin,
                        onUsePin = {
                            usePin = it
                            secret = ""
                            confirmSecret = ""
                        },
                        secret = secret,
                        onSecret = {
                            secret = if (usePin) it.filter(Char::isDigit).take(4) else it
                        },
                        secretVisible = secretVisible,
                        onSecretVisible = { secretVisible = it },
                        confirmSecret = confirmSecret,
                        onConfirmSecret = { confirmSecret = it },
                    )
                }

                state.auth.error?.let { error ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SeverityRedBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            error,
                            modifier = Modifier.padding(12.dp),
                            fontSize = 14.sp,
                            color = SeverityRed,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                KawaPrimaryButton(
                    text = when {
                        state.auth.busy -> stringResource(R.string.register_busy)
                        step < 3 -> stringResource(R.string.action_next)
                        else -> stringResource(R.string.action_create_account)
                    },
                    onClick = {
                        if (step < 3) {
                            step++
                        } else {
                            viewModel.register(
                                fullName = fullName,
                                phone = phone,
                                district = districtValue,
                                farmSizeAcres = farmSize.toFloat(),
                                coffeeVariety = variety,
                                secret = secret,
                            ) { onSuccess() }
                        }
                    },
                    enabled = when (step) {
                        1 -> step1Valid
                        2 -> step2Valid
                        else -> step3Valid
                    } && !state.auth.busy,
                )
                if (step == 1) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            buildAnnotatedString {
                                append(stringResource(R.string.register_have_account))
                                withStyle(
                                    SpanStyle(
                                        color = KawaGreen,
                                        fontWeight = FontWeight.SemiBold,
                                        textDecoration = TextDecoration.Underline,
                                    )
                                ) { append(stringResource(R.string.register_login_link)) }
                            },
                            fontSize = 15.sp,
                            modifier = Modifier.clickable { onLogin() },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Step1(
    name: String,
    onName: (String) -> Unit,
    phone: String,
    onPhone: (String) -> Unit,
    phoneTouched: Boolean,
) {
    val phoneError = phoneTouched && !isValidPhone(phone)
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            stringResource(R.string.register_step1_heading),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
        )
        OutlinedTextField(
            value = name,
            onValueChange = onName,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.label_full_name)) },
            placeholder = { Text(stringResource(R.string.placeholder_full_name)) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = InputBorder,
                focusedBorderColor = KawaGreen,
            ),
            textStyle = LocalTextStyle.current.copy(fontSize = 16.sp),
        )
        Column {
            FieldLabel(stringResource(R.string.label_phone_number))
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp),
                    color = MintSurface,
                    border = BorderStroke(1.dp, InputBorder),
                ) {
                    Text(
                        "+256",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 18.dp),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                    )
                }
                OutlinedTextField(
                    value = phone,
                    onValueChange = onPhone,
                    modifier = Modifier.weight(1f),
                    placeholder = {
                        Text(
                            stringResource(R.string.label_phone_placeholder),
                            fontSize = 16.sp,
                            color = TextHint,
                        )
                    },
                    isError = phoneError,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = InputBorder,
                        focusedBorderColor = KawaGreen,
                        errorBorderColor = SeverityRed,
                    ),
                    textStyle = LocalTextStyle.current.copy(fontSize = 16.sp),
                )
            }
            if (phoneError) {
                Text(
                    stringResource(R.string.error_phone_digits),
                    fontSize = 13.sp,
                    color = SeverityRed,
                )
            }
        }
    }
}

@Composable
private fun Step2(
    districtSearch: String,
    onDistrictSearch: (String) -> Unit,
    district: String,
    onDistrict: (String) -> Unit,
    farmSize: Int,
    onFarmSize: (Int) -> Unit,
    variety: String,
    onVariety: (String) -> Unit,
) {
    val filtered = UgandaDistricts.matches(districtSearch)
    val selectedDistrict = UgandaDistricts.resolve(district, districtSearch)
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            stringResource(R.string.register_step2_heading),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
        )
        Column {
            FieldLabel(stringResource(R.string.label_district))
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(
                value = districtSearch,
                onValueChange = onDistrictSearch,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        stringResource(R.string.placeholder_district_search),
                        fontSize = 16.sp,
                        color = TextHint,
                    )
                },
                leadingIcon = {
                    Icon(Icons.Outlined.Search, contentDescription = null, tint = TextSecondary)
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = InputBorder,
                    focusedBorderColor = KawaGreen,
                ),
                textStyle = LocalTextStyle.current.copy(fontSize = 16.sp),
            )
            if (districtSearch.isNotBlank()) {
                Surface(shape = RoundedCornerShape(12.dp), shadowElevation = 4.dp) {
                    Column {
                        filtered.forEach { item ->
                            Text(
                                item,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onDistrict(item) }
                                    .padding(14.dp),
                                fontSize = 16.sp,
                                color = if (item.equals(selectedDistrict, ignoreCase = true)) {
                                    KawaGreen
                                } else {
                                    TextPrimary
                                },
                                fontWeight = if (item.equals(selectedDistrict, ignoreCase = true)) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.Normal
                                },
                            )
                            HorizontalDivider(color = MintBorder)
                        }
                        if (!UgandaDistricts.hasExact(districtSearch)) {
                            Text(
                                stringResource(
                                    R.string.district_use_typed,
                                    districtSearch.trim(),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onDistrict(districtSearch.trim()) }
                                    .padding(14.dp),
                                fontSize = 16.sp,
                                color = KawaGreen,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
            if (selectedDistrict.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = KawaGreen,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        selectedDistrict,
                        fontSize = 15.sp,
                        color = KawaGreen,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        Column {
            FieldLabel(stringResource(R.string.label_farm_size))
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                FilledIconButton(
                    onClick = { if (farmSize > 1) onFarmSize(farmSize - 1) },
                    modifier = Modifier.size(48.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = MintSurface),
                ) {
                    Icon(Icons.Outlined.Remove, contentDescription = null, tint = KawaGreen)
                }
                Text("$farmSize", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                FilledIconButton(
                    onClick = { onFarmSize(farmSize + 1) },
                    modifier = Modifier.size(48.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = KawaGreen),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = CardWhite)
                }
            }
        }

        Column {
            FieldLabel(stringResource(R.string.label_coffee_variety))
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VARIETIES.forEach { item ->
                    val selected = item == variety
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) KawaGreen else MintSurface,
                        border = if (selected) null else BorderStroke(1.dp, MintBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clickable { onVariety(item) },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                item,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) CardWhite else TextPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Step3(
    usePin: Boolean,
    onUsePin: (Boolean) -> Unit,
    secret: String,
    onSecret: (String) -> Unit,
    secretVisible: Boolean,
    onSecretVisible: (Boolean) -> Unit,
    confirmSecret: String,
    onConfirmSecret: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            stringResource(R.string.register_step3_heading),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            FieldLabel(
                stringResource(if (usePin) R.string.label_pin_faster else R.string.label_password),
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { onUsePin(!usePin) }) {
                Text(
                    stringResource(if (usePin) R.string.label_use_password else R.string.label_use_pin),
                    fontSize = 13.sp,
                    color = KawaGreen,
                )
            }
        }
        if (usePin) {
            OutlinedTextField(
                value = secret,
                onValueChange = onSecret,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("• • • •", fontSize = 20.sp, color = TextHint) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                visualTransformation = PasswordVisualTransformation(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = InputBorder,
                    focusedBorderColor = KawaGreen,
                ),
                textStyle = LocalTextStyle.current.copy(fontSize = 20.sp),
            )
        } else {
            OutlinedTextField(
                value = secret,
                onValueChange = onSecret,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        stringResource(R.string.placeholder_create_password),
                        fontSize = 16.sp,
                        color = TextHint,
                    )
                },
                singleLine = true,
                visualTransformation = if (secretVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                shape = RoundedCornerShape(12.dp),
                isError = secret.isNotBlank() && secret.length < 8,
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = InputBorder,
                    focusedBorderColor = KawaGreen,
                    errorBorderColor = SeverityRed,
                ),
                textStyle = LocalTextStyle.current.copy(fontSize = 16.sp),
                trailingIcon = {
                    IconButton(onClick = { onSecretVisible(!secretVisible) }) {
                        Icon(
                            if (secretVisible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                            contentDescription = null,
                            tint = TextSecondary,
                        )
                    }
                },
            )
            if (secret.isNotBlank() && secret.length < 8) {
                Text(
                    stringResource(R.string.error_password_length),
                    fontSize = 13.sp,
                    color = SeverityRed,
                )
            }
            OutlinedTextField(
                value = confirmSecret,
                onValueChange = onConfirmSecret,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        stringResource(R.string.placeholder_confirm_password),
                        fontSize = 16.sp,
                        color = TextHint,
                    )
                },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                shape = RoundedCornerShape(12.dp),
                isError = confirmSecret.isNotBlank() && secret != confirmSecret,
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = InputBorder,
                    focusedBorderColor = KawaGreen,
                    errorBorderColor = SeverityRed,
                ),
                textStyle = LocalTextStyle.current.copy(fontSize = 16.sp),
            )
            if (confirmSecret.isNotBlank() && secret != confirmSecret) {
                Text(
                    stringResource(R.string.error_passwords_no_match),
                    fontSize = 13.sp,
                    color = SeverityRed,
                )
            }
        }
    }
}
