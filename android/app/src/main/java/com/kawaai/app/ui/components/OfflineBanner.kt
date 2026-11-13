package com.kawaai.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.kawaai.app.R
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kawaai.app.ui.theme.*

@Composable
fun OfflineBanner(
    isOffline: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    useGreenVariant: Boolean = false,
) {
    if (!isOffline && !useGreenVariant) return

    val bg = if (useGreenVariant) OfflineBannerBg else WarnBannerBg
    val border = if (useGreenVariant) OfflineBannerBorder else WarnBannerBorder
    val iconTint = if (useGreenVariant) KawaGreen else WarnIcon

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .then(
                Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (useGreenVariant) Icons.Outlined.WifiOff else Icons.Outlined.Info,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                stringResource(R.string.offline_banner_title),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
            )
            Text(
                stringResource(R.string.offline_banner_body),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
        Switch(
            checked = isOffline,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(checkedThumbColor = KawaGreen, checkedTrackColor = MintSurface),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun OfflineBannerPreview() {
    KawaAITheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OfflineBanner(isOffline = true, onToggle = {}, useGreenVariant = false)
            OfflineBanner(isOffline = true, onToggle = {}, useGreenVariant = true)
        }
    }
}
