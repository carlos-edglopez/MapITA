package com.roblex.mapita.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.roblex.mapita.R
import com.roblex.mapita.util.Routes

data class BottomNavItem(
    val route: String,
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
)

val bottomNavItems = listOf(
    BottomNavItem(Routes.MAP, R.string.nav_map, R.drawable.ic_map),
    BottomNavItem(Routes.SCHEDULE, R.string.nav_schedule, R.drawable.ic_schedule),
    BottomNavItem(Routes.PROFILE, R.string.nav_profile, R.drawable.ic_person),
)

@Composable
fun BottomNavBar(
    currentRoute: String?,
    onItemClick: (String) -> Unit,
    items: List<BottomNavItem> = bottomNavItems,
) {
    NavigationBar {
        items.forEach { item ->
            NavigationBarItem(
                selected = currentRoute == item.route,
                onClick = { onItemClick(item.route) },
                // The visible label already describes the icon (accessibility)
                icon = { Icon(painterResource(item.iconRes), contentDescription = null) },
                label = { Text(stringResource(item.labelRes)) },
            )
        }
    }
}
