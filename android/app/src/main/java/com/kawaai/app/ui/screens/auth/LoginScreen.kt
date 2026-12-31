package com.kawaai.app.ui.screens.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kawaai.app.R
import com.kawaai.app.ui.MainViewModel
import com.kawaai.app.ui.components.AuthFieldLabel
import com.kawaai.app.ui.components.AuthHeader
import com.kawaai.app.ui.components.PhoneInput
import com.kawaai.app.ui.components.PinToggle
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
            AuthHeader(title = "KawaAI", subtitle = stringResource(R.string.login_tagline), onBack = onBack)

            // Form card, overlapping the header
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .offset(y = (-28).dp),
                shape = RoundedCornerShape(24.dp),
                color = CardWhite,
                shadowElevation = 6.dp,
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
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

                    Spacer(Modifier.height(16.dp))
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
                            Text(
                                stringResource(if (usePin) R.string.label_pin_4digit else R.string.label_password),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary,
                            )
                        }
                        PinToggle(usePin = usePin, onToggle = {
                            usePin = !usePin
                            secret = ""
                        })
                    }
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
                        Spacer(Modifier.height(12.dp))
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

        // Fixed footer: primary action and the way to register
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ScreenBg)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                        append(stringResource(R.string.login_no_account) + " ")
                        withStyle(
                            SpanStyle(
                                color = KawaGreen,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = TextDecoration.Underline,
                            )
                        ) { append(stringResource(R.string.login_register_link)) }
                    },
                    fontSize = 15.sp,
                    modifier = Modifier
                        .clickable { onRegister() }
                        .padding(vertical = 6.dp),
                )
            }
        }
    }
}
