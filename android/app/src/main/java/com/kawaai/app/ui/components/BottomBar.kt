package com.kawaai.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.annotation.StringRes
import com.kawaai.app.R
import com.kawaai.app.ui.theme.*

enum class BottomNavItem(
    @StringRes val labelRes: Int,
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    Home(R.string.nav_home, "home", Icons.Filled.Home, Icons.Outlined.Home),
    Scan(R.string.nav_scan, "scan", Icons.Filled.CenterFocusStrong, Icons.Outlined.CenterFocusWeak),
    Weather(R.string.nav_weather, "weather", Icons.Filled.Cloud, Icons.Outlined.CloudQueue),
    More(R.string.nav_more, "more", Icons.Filled.GridView, Icons.Outlined.GridView),
}

@Composable
fun KawaBottomBar(
    selected: String,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationBar(
        modifier = modifier,
        containerColor = CardWhite,
        tonalElevation = 0.dp,
    ) {
        BottomNavItem.entries.forEach { item ->
            val isSelected = selected == item.route
            NavigationBarItem(
                selected = isSelected,
                onClick = { onNavigate(item.route) },
                icon = {
                    Icon(
                        if (isSelected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = stringResource(item.labelRes),
                    )
                },
                label = { Text(stringResource(item.labelRes), style = MaterialTheme.typography.labelSmall) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = KawaGreen,
                    selectedTextColor = KawaGreen,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary,
                    indicatorColor = MintSurface,
                ),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun BottomBarPreview() {
    KawaAITheme {
        KawaBottomBar(selected = "home", onNavigate = {})
    }
}
