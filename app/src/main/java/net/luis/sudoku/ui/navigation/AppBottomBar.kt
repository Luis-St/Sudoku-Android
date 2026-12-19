package net.luis.sudoku.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import net.luis.sudoku.R
import net.luis.sudoku.ui.common.cardBorder

/**
 * The app's top-level areas, one per bottom-bar tab.
 *
 * @param route the destination pattern the tab is *on*, compared against the back stack
 * @param target what a tap navigates to - the same as [route] except for the learn tab, whose pattern carries
 *   the reference-mode argument
 */
enum class AppTab(
	val route: String,
	val target: String,
	@StringRes val label: Int,
	val icon: ImageVector? = null,
	@DrawableRes val iconRes: Int? = null
) {

	HOME(Routes.HOME, Routes.HOME, R.string.tab_home, icon = Icons.Filled.Home),
	LEARN(Routes.LEARN, Routes.learn(), R.string.tab_learn, iconRes = R.drawable.ic_learn),
	STATS(Routes.STATS, Routes.STATS, R.string.tab_stats_short, iconRes = R.drawable.ic_stats),
	PLAYERS(Routes.FRIENDS, Routes.FRIENDS, R.string.tab_friends, iconRes = R.drawable.ic_multiplayer),
	SETTINGS(Routes.SETTINGS, Routes.SETTINGS, R.string.tab_settings_short, icon = Icons.Filled.Settings)
}

/** How far a tab's label follows the system font size. */
private const val MAX_LABEL_SCALE = 1.15f

/**
 * The bottom navigation bar.
 *
 * @param pendingInvites waiting match invitations, counted on the players tab. The popup that announced one
 *   is transient, so this count is what is left behind; it counts rather than dots because two waiting
 *   invites are a different situation from one
 */
@Composable
fun AppBottomBar(tabs: List<AppTab>, current: AppTab?, pendingInvites: Int, onSelect: (AppTab) -> Unit) {
	Column {
		// A theme that outlines its cards has no tone between the bar and the page either, so the bar gets a line.
		cardBorder()?.let { HorizontalDivider(thickness = it.width, color = MaterialTheme.colorScheme.outlineVariant) }
		NavigationBar(
			containerColor = MaterialTheme.colorScheme.surfaceContainer,
			contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
			tonalElevation = 0.dp
		) {
			for (tab in tabs) {
				val label = stringResource(tab.label)
				NavigationBarItem(
					selected = tab == current,
					onClick = { if (tab != current) onSelect(tab) },
					icon = {
						BadgedBox(
							badge = {
								if (tab == AppTab.PLAYERS && pendingInvites > 0) {
									Badge(
										containerColor = MaterialTheme.colorScheme.error,
										contentColor = MaterialTheme.colorScheme.onError
									) { Text(pendingInvites.toString()) }
								}
							}
						) {
							when {
								tab.icon != null -> Icon(tab.icon, contentDescription = null)
								tab.iconRes != null -> Icon(painterResource(tab.iconRes), contentDescription = null)
							}
						}
					},
					label = {
						// Five labels share the width, so they grow with the system font only as far as they fit.
						val density = LocalDensity.current
						CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(MAX_LABEL_SCALE))) {
							Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
						}
					},
					colors = NavigationBarItemDefaults.colors(
						selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
						selectedTextColor = MaterialTheme.colorScheme.onSurface,
						indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
						unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
						unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
					)
				)
			}
		}
	}
}
