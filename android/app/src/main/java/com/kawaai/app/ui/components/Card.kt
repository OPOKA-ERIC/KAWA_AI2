package com.kawaai.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kawaai.app.ui.theme.CardWhite
import com.kawaai.app.ui.theme.KawaAITheme
import com.kawaai.app.ui.theme.MintBorder

@Composable
fun KawaCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    OutlinedCard(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = CardWhite),
        border = BorderStroke(1.dp, MintBorder),
        elevation = CardDefaults.outlinedCardElevation(defaultElevation = 2.dp),
    ) {
        Box { content() }
    }
}

@Preview(showBackground = true)
@Composable
private fun KawaCardPreview() {
    KawaAITheme {
        KawaCard(modifier = Modifier.padding(16.dp)) {
            Text("Card content", modifier = Modifier.padding(16.dp))
        }
    }
}
