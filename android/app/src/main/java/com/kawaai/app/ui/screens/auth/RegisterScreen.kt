package com.kawaai.app.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import com.kawaai.app.ui.components.AuthFieldLabel
import com.kawaai.app.ui.components.AuthHeader
import com.kawaai.app.ui.components.AuthTextField
import com.kawaai.app.ui.components.KawaPrimaryButton
import com.kawaai.app.ui.components.PhoneInput
import com.kawaai.app.ui.components.PinToggle
import com.kawaai.app.ui.theme.*

private fun isValidPhone(p: String) = p.filter(Char::isDigit).length in 9..10

@Composable
fun RegisterScreen(
    viewModel: MainViewModel,
    onSuccess: () -> Unit,
    onLogin: () -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsState()

    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var phoneTouched by remember { mutableStateOf(false) }
    var district by remember { mutableStateOf("") }
    var districtSearch by remember { mutableStateOf("") }
    var usePin by remember { mutableStateOf(false) }
    var secret by remember { mutableStateOf("") }
    var confirmSecret by remember { mutableStateOf("") }
    var secretVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.clearAuthError() }

    val phoneError = phoneTouched && !isValidPhone(phone)
    val districtValue = UgandaDistricts.resolve(district, districtSearch)
    val detailsValid = fullName.isNotBlank() && isValidPhone(phone)
    val secretValid = if (usePin) secret.length == 4 else secret.length >= 8 && secret == confirmSecret
    val allValid = detailsValid && districtValue.isNotBlank() && secretValid

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBg)
            .imePadding(),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            AuthHeader(
                title = stringResource(R.string.register_title),
                subtitle = stringResource(R.string.login_tagline),
                onBack = onBack,
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .offset(y = (-28).dp),
                shape = RoundedCornerShape(24.dp),
                color = CardWhite,
                shadowElevation = 6.dp,
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    // Name and phone
                    Column {
                        AuthFieldLabel(stringResource(R.string.label_full_name))
                        Spacer(Modifier.height(6.dp))
                        AuthTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            placeholder = stringResource(R.string.placeholder_full_name),
                        )
                    }
                    Column {
                        AuthFieldLabel(stringResource(R.string.label_phone_number))
                        Spacer(Modifier.height(6.dp))
                        PhoneInput(
                            phone = phone,
                            onPhone = {
                                phone = it.filter(Char::isDigit).take(10)
                                phoneTouched = true
                            },
                            isError = phoneError,
                        )
                        if (phoneError) {
                            Text(
                                stringResource(R.string.error_phone_digits),
                                fontSize = 13.sp,
                                color = SeverityRed,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }

                    // District
                    Column {
                        AuthFieldLabel(stringResource(R.string.label_district))
                        Spacer(Modifier.height(6.dp))
                        AuthTextField(
                            value = districtSearch,
                            onValueChange = {
                                districtSearch = it
                                if (it != district) district = ""
                            },
                            placeholder = stringResource(R.string.placeholder_district_search),
                        )
                        if (districtSearch.isNotBlank() && district.isBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                shadowElevation = 2.dp,
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            ) {
                                Column {
                                    UgandaDistricts.matches(districtSearch).forEach { item ->
                                        Text(
                                            item,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    district = item
                                                    districtSearch = item
                                                }
                                                .padding(14.dp),
                                            fontSize = 16.sp,
                                            color = TextPrimary,
                                        )
                                        HorizontalDivider(color = MintBorder)
                                    }
                                    if (!UgandaDistricts.hasExact(districtSearch)) {
                                        Text(
                                            stringResource(R.string.district_use_typed, districtSearch.trim()),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    district = districtSearch.trim()
                                                    districtSearch = district
                                                }
                                                .padding(14.dp),
                                            fontSize = 16.sp,
                                            color = KawaGreen,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }
                        if (districtValue.isNotBlank()) {
                            Row(
                                modifier = Modifier.padding(top = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = KawaGreen,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    districtValue,
                                    fontSize = 15.sp,
                                    color = KawaGreen,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }

                    // Password or PIN
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = KawaGreen,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                AuthFieldLabel(
                                    stringResource(if (usePin) R.string.label_pin_faster else R.string.label_password),
                                )
                            }
                            PinToggle(usePin = usePin, onToggle = {
                                usePin = !usePin
                                secret = ""
                                confirmSecret = ""
                            })
                        }
                        Spacer(Modifier.height(6.dp))
                        if (usePin) {
                            AuthTextField(
                                value = secret,
                                onValueChange = { secret = it.filter(Char::isDigit).take(4) },
                                placeholder = "• • • •",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                visualTransformation = PasswordVisualTransformation(),
                            )
                        } else {
                            AuthTextField(
                                value = secret,
                                onValueChange = { secret = it },
                                placeholder = stringResource(R.string.placeholder_create_password),
                                isError = secret.isNotBlank() && secret.length < 8,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                visualTransformation = if (secretVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { secretVisible = !secretVisible }) {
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
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            AuthTextField(
                                value = confirmSecret,
                                onValueChange = { confirmSecret = it },
                                placeholder = stringResource(R.string.placeholder_confirm_password),
                                isError = confirmSecret.isNotBlank() && secret != confirmSecret,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                visualTransformation = PasswordVisualTransformation(),
                            )
                            if (confirmSecret.isNotBlank() && secret != confirmSecret) {
                                Text(
                                    stringResource(R.string.error_passwords_no_match),
                                    fontSize = 13.sp,
                                    color = SeverityRed,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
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
            }
        }

        // Fixed footer: create account and the way to log in
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ScreenBg)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KawaPrimaryButton(
                text = if (state.auth.busy) {
                    stringResource(R.string.register_busy)
                } else {
                    stringResource(R.string.action_create_account)
                },
                onClick = {
                    viewModel.register(
                        fullName = fullName,
                        phone = phone,
                        district = districtValue,
                        // Farm size and variety are set later on the Profile screen
                        farmSizeAcres = 0f,
                        coffeeVariety = "",
                        secret = secret,
                    ) { onSuccess() }
                },
                enabled = allValid && !state.auth.busy,
            )
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    buildAnnotatedString {
                        append(stringResource(R.string.register_have_account) + " ")
                        withStyle(
                            SpanStyle(
                                color = KawaGreen,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = TextDecoration.Underline,
                            )
                        ) { append(stringResource(R.string.register_login_link)) }
                    },
                    fontSize = 15.sp,
                    modifier = Modifier
                        .clickable { onLogin() }
                        .padding(vertical = 6.dp),
                )
            }
        }
    }
}
