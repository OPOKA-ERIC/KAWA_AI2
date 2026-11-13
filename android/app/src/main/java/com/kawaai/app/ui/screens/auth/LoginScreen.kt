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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kawaai.app.R
import com.kawaai.app.ui.MainViewModel
import com.kawaai.app.ui.components.KawaLogo
import com.kawaai.app.ui.components.KawaPrimaryButton
import com.kawaai.app.ui.theme.*

@Composable
fun LoginScreen(
    viewModel: MainViewModel,
    onSuccess: () -> Unit,
    onRegister: () -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    var phone by remember { mutableStateOf("") }
    var phoneTouched by remember { mutableStateOf(false) }
    var secret by remember { mutableStateOf("") }
    var secretVisible by remember { mutableStateOf(false) }
    var usePin by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.clearAuthError() }

    val phoneDigits = phone.filter(Char::isDigit)
    val phoneError = phoneTouched && phoneDigits.length !in 9..10
    val isValid = phoneDigits.length in 9..10 &&
        if (usePin) secret.length == 4 else secret.length >= 8

    Scaffold(containerColor = ScreenBg) { padding ->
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
                    .padding(horizontal = 20.dp),
            ) {
                Spacer(Modifier.height(12.dp))
                IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = TextPrimary,
                    )
                }
                Spacer(Modifier.height(20.dp))

                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    KawaLogo(size = 44.dp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.login_tagline),
                        fontSize = 16.sp,
                        color = TextSecondary,
                    )
                }

                Spacer(Modifier.height(28.dp))
                Text(
                    stringResource(R.string.login_local_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 18.dp),
                )

                Text(
                    stringResource(R.string.label_phone_number),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )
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
                        onValueChange = {
                            phone = it.filter(Char::isDigit).take(10)
                            phoneTouched = true
                        },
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
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }

                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(if (usePin) R.string.label_pin_4digit else R.string.label_password),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = {
                        usePin = !usePin
                        secret = ""
                    }) {
                        Text(
                            stringResource(if (usePin) R.string.label_use_password else R.string.label_use_pin),
                            fontSize = 13.sp,
                            color = KawaGreen,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = secret,
                    onValueChange = {
                        secret = if (usePin) it.filter(Char::isDigit).take(4) else it
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            if (usePin) "• • • •" else stringResource(R.string.label_password),
                            fontSize = 16.sp,
                            color = TextHint,
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (usePin) KeyboardType.NumberPassword else KeyboardType.Password,
                    ),
                    visualTransformation = if (secretVisible && !usePin) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = InputBorder,
                        focusedBorderColor = KawaGreen,
                    ),
                    textStyle = LocalTextStyle.current.copy(fontSize = 16.sp),
                    trailingIcon = {
                        if (!usePin) {
                            IconButton(onClick = { secretVisible = !secretVisible }) {
                                Icon(
                                    if (secretVisible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                )
                            }
                        }
                    },
                )

                state.auth.error?.let { error ->
                    Spacer(Modifier.height(10.dp))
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
                    text = stringResource(
                        if (state.auth.busy) R.string.login_busy else R.string.login_button
                    ),
                    onClick = {
                        viewModel.login(phoneDigits, secret) { onSuccess() }
                    },
                    enabled = isValid && !state.auth.busy,
                )
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        buildAnnotatedString {
                            append(stringResource(R.string.login_no_account))
                            withStyle(
                                SpanStyle(
                                    color = KawaGreen,
                                    fontWeight = FontWeight.SemiBold,
                                    textDecoration = TextDecoration.Underline,
                                )
                            ) { append(stringResource(R.string.login_register_link)) }
                        },
                        fontSize = 15.sp,
                        modifier = Modifier.clickable { onRegister() },
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun LoginPreview() {
    KawaAITheme {
        com.kawaai.app.ui.components.KawaLogo(size = 44.dp)
    }
}
