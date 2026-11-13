package com.kawaai.app.ui.screens.help

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kawaai.app.R
import com.kawaai.app.ui.components.KawaCard
import com.kawaai.app.ui.components.KawaTopBar
import com.kawaai.app.ui.theme.*

private data class Faq(val question: Int, val answer: Int)

private val FAQS = listOf(
    Faq(R.string.help_q1, R.string.help_a1),
    Faq(R.string.help_q2, R.string.help_a2),
    Faq(R.string.help_q3, R.string.help_a3),
    Faq(R.string.help_q4, R.string.help_a4),
    Faq(R.string.help_q5, R.string.help_a5),
)

@Composable
fun HelpScreen(onBack: () -> Unit) {
    val expanded = remember { mutableStateListOf<Int>() }

    Scaffold(
        containerColor = ScreenBg,
        topBar = { KawaTopBar(title = stringResource(R.string.help_title), onBack = onBack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
        ) {
            items(FAQS.size) { index ->
                val faq = FAQS[index]
                val isOpen = index in expanded
                KawaCard(
                    Modifier.fillMaxWidth().clickable {
                        if (isOpen) expanded.remove(index) else expanded.add(index)
                    }
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                stringResource(faq.question),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                if (isOpen) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = KawaGreen,
                            )
                        }
                        if (isOpen) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                stringResource(faq.answer),
                                fontSize = 14.sp,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }

            item {
                Surface(shape = RoundedCornerShape(14.dp), color = MintSurface) {
                    Text(
                        stringResource(R.string.more_support_body),
                        modifier = Modifier.padding(14.dp),
                        fontSize = 14.sp,
                        color = TextPrimary,
                    )
                }
            }
        }
    }
}
