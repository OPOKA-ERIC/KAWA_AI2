package com.kawaai.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.res.stringResource
import com.kawaai.app.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kawaai.app.ui.theme.*

@Composable
fun KawaLogo(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    showWordmark: Boolean = true,
    light: Boolean = false,
) {
    val textColor = if (light) Color.White else KawaGreenDark

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.kawa_emblem),
            contentDescription = stringResource(R.string.logo_desc),
            colorFilter = if (light) ColorFilter.tint(Color.White) else null,
            modifier = Modifier.size(size),
        )
        if (showWordmark) {
            Text(
                text = "KawaAI",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (size.value * 0.85f).sp,
                ),
                color = textColor,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LogoPreview() {
    KawaAITheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            KawaLogo()
            KawaLogo(size = 32.dp)
        }
    }
}
