package com.kawaai.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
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

// Two-leaf sprout icon drawn as an ImageVector
val KawaSproutIcon: ImageVector
    get() = ImageVector.Builder(
        name = "KawaSprout",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        // Left leaf
        path(fill = androidx.compose.ui.graphics.SolidColor(Color(0xFF1F9D55))) {
            moveTo(12f, 20f)
            curveTo(12f, 20f, 4f, 14f, 4f, 8f)
            curveTo(4f, 5f, 7f, 3f, 10f, 4f)
            curveTo(11f, 4.5f, 12f, 6f, 12f, 8f)
            curveTo(12f, 6f, 13f, 4.5f, 14f, 4f)
            curveTo(17f, 3f, 20f, 5f, 20f, 8f)
            curveTo(20f, 14f, 12f, 20f, 12f, 20f)
            close()
        }
        // Stem
        path(fill = androidx.compose.ui.graphics.SolidColor(Color(0xFF146C3B))) {
            moveTo(11.5f, 20f)
            lineTo(12.5f, 20f)
            lineTo(12.5f, 10f)
            lineTo(11.5f, 10f)
            close()
        }
    }.build()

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
        Icon(
            imageVector = KawaSproutIcon,
            contentDescription = stringResource(R.string.logo_desc),
            tint = if (light) Color.White else KawaGreen,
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
