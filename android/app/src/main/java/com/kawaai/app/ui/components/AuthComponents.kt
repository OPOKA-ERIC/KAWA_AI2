package com.kawaai.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kawaai.app.R
import com.kawaai.app.ui.theme.*

/** Field label used on the login and registration screens. */
@Composable
fun AuthFieldLabel(text: String) {
    Text(
        text,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = TextPrimary,
    )
}

/** Phone input: +256 prefix and a number field, joined. */
@Composable
fun PhoneInput(
    phone: String,
    onPhone: (String) -> Unit,
    isError: Boolean,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp),
            color = MintSurface,
            border = BorderStroke(1.dp, InputBorder),
        ) {
            Text(
                "+256",
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp),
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
            isError = isError,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = InputBorder,
                focusedBorderColor = KawaGreen,
                errorBorderColor = SeverityRed,
            ),
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 16.sp),
        )
    }
}

/** Single-line text field with the shared look. */
@Composable
fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = {
            Text(placeholder, fontSize = 16.sp, color = TextHint)
        },
        singleLine = true,
        isError = isError,
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = InputBorder,
            focusedBorderColor = KawaGreen,
            errorBorderColor = SeverityRed,
        ),
        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 16.sp),
        trailingIcon = trailingIcon,
    )
}

/** Switch between password and 4-digit PIN. */
@Composable
fun PinToggle(usePin: Boolean, onToggle: () -> Unit) {
    TextButton(onClick = onToggle) {
        Text(
            stringResource(if (usePin) R.string.label_use_password else R.string.label_use_pin),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = KawaGreen,
        )
    }
}
