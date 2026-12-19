package net.luis.sudoku.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import net.luis.sudoku.R
import net.luis.sudoku.data.local.ServerConfig
import net.luis.sudoku.ui.common.ActionTile
import net.luis.sudoku.ui.common.AppDialog
import net.luis.sudoku.ui.common.AppPanel
import net.luis.sudoku.ui.common.AppTextButton
import net.luis.sudoku.ui.common.GradientButton
import net.luis.sudoku.ui.common.IconBadge
import net.luis.sudoku.ui.common.OutlinedActionButton
import net.luis.sudoku.ui.common.RowChevron
import net.luis.sudoku.ui.common.SectionHeader
import net.luis.sudoku.ui.common.StreakRestoreDialog
import net.luis.sudoku.ui.common.cardBorder
import net.luis.sudoku.ui.common.friendlyErrorMessage
import net.luis.sudoku.ui.theme.LocalAppShapes

/**
 * The home tab: a dashboard rather than a list of buttons.
 *
 * Top to bottom it answers the three questions a player opens the app with: is there a daily to do (the
 * daily card, which holds the screen's one filled button), was I in the middle of something (continue), and
 * what else is there (the tile grid). Statistics, the players and settings are tabs of their own.
 *
 * The daily card is still the streak-restore home (UI item 11): the restore is a daily-streak concern, so it
 * belongs next to the streak it repairs.
 */
@Composable
fun HomeScreen(
	serverConfig: ServerConfig,
	onOpenDaily: () -> Unit,
	onOpenGenerator: () -> Unit,
	onOpenEnterCode: () -> Unit,
	onOpenShop: () -> Unit,
	onOpenMultiplayer: () -> Unit,
	onOpenLearn: () -> Unit,
	onContinue: () -> Unit,
	modifier: Modifier = Modifier,
	viewModel: HomeViewModel = hiltViewModel()
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 16.dp, vertical = 8.dp),
		verticalArrangement = Arrangement.spacedBy(12.dp)
	) {
		DailyCard(
			streak = viewModel.streak,
			balance = viewModel.currencyBalance,
			solvedToday = viewModel.dailySolvedToday,
			restoreAvailable = viewModel.restoreAvailable,
			restorableMissedDays = viewModel.restorableMissedDays,
			restoreDaysLeft = viewModel.restoreDaysLeft,
			onPlay = onOpenDaily,
			onRestore = viewModel::openStreakRestore
		)

		WideRowCard(
			title = stringResource(R.string.home_continue),
			subtitle = stringResource(R.string.home_continue_sub),
			icon = Icons.Filled.PlayArrow,
			onClick = onContinue,
			badgeContainer = MaterialTheme.colorScheme.primary,
			badgeContent = MaterialTheme.colorScheme.onPrimary
		)

		SectionHeader(stringResource(R.string.home_section_play), modifier = Modifier.padding(top = 8.dp))
		TilePair { tile ->
			ActionTile(
				title = stringResource(R.string.home_tile_generator),
				subtitle = stringResource(R.string.home_tile_generator_sub),
				iconPainter = painterResource(R.drawable.ic_generator),
				onClick = onOpenGenerator,
				modifier = tile
			)
			ActionTile(
				title = stringResource(R.string.home_tile_code),
				subtitle = stringResource(R.string.home_tile_code_sub),
				iconPainter = painterResource(R.drawable.ic_import),
				onClick = onOpenEnterCode,
				modifier = tile
			)
		}
		TilePair { tile ->
			ActionTile(
				title = stringResource(R.string.home_tile_learn),
				subtitle = stringResource(R.string.home_tile_learn_sub),
				iconPainter = painterResource(R.drawable.ic_learn),
				onClick = onOpenLearn,
				badgeContainer = MaterialTheme.colorScheme.tertiaryContainer,
				badgeContent = MaterialTheme.colorScheme.onTertiaryContainer,
				modifier = tile
			)
			ActionTile(
				title = stringResource(R.string.home_tile_shop),
				subtitle = stringResource(R.string.home_tile_shop_sub),
				iconPainter = painterResource(R.drawable.ic_shop),
				onClick = onOpenShop,
				badgeContainer = MaterialTheme.colorScheme.tertiaryContainer,
				badgeContent = MaterialTheme.colorScheme.onTertiaryContainer,
				modifier = tile
			)
		}
		// Feature-spec 9.1: no multiplayer UI anywhere until a server is configured and signed in.
		if (serverConfig.isConfigured && serverConfig.isAuthenticated) {
			WideRowCard(
				title = stringResource(R.string.home_multiplayer),
				subtitle = stringResource(R.string.home_multiplayer_sub),
				iconPainter = painterResource(R.drawable.ic_multiplayer),
				onClick = onOpenMultiplayer
			)
		}
		Box(modifier = Modifier.padding(bottom = 8.dp))
	}

	viewModel.restorePreview?.let { preview ->
		StreakRestoreDialog(
			preview = preview,
			onDismiss = viewModel::dismissRestorePreview,
			onConfirm = viewModel::restoreStreak
		)
	}

	if (viewModel.restoreOffline) {
		AppDialog(
			onDismissRequest = viewModel::dismissRestoreOffline,
			title = { Text(stringResource(R.string.dialog_streak_restore_offline_title)) },
			text = { Text(stringResource(R.string.dialog_streak_restore_offline_body)) },
			confirmButton = { AppTextButton(text = stringResource(R.string.action_ok), onClick = viewModel::dismissRestoreOffline) }
		)
	}

	viewModel.errorMessage?.let { message ->
		AppDialog(
			onDismissRequest = viewModel::dismissError,
			title = { Text(stringResource(R.string.dialog_error_title)) },
			text = { Text(friendlyErrorMessage(viewModel.errorCode ?: "", message)) },
			confirmButton = { AppTextButton(text = stringResource(R.string.action_ok), onClick = viewModel::dismissError) }
		)
	}
}

/** The Rhubarb balance as a small pill: the currency artwork and the number. */
@Composable
private fun BalancePill(balance: Long, modifier: Modifier = Modifier) {
	Row(
		modifier = modifier
			.clip(CircleShape)
			.background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.7f))
			.padding(horizontal = 10.dp, vertical = 4.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		// Image, not Icon: full-colour artwork, which Icon would flatten to a silhouette.
		Image(
			painter = painterResource(R.drawable.ic_currency),
			contentDescription = stringResource(R.string.currency_amount, balance),
			modifier = Modifier.size(18.dp)
		)
		Text(
			text = stringResource(R.string.currency_amount_short, balance),
			style = MaterialTheme.typography.labelLarge,
			color = MaterialTheme.colorScheme.onSurface,
			modifier = Modifier.padding(start = 6.dp)
		)
	}
}

/** Under this much width per unit of font scale, a tile is too narrow for its own title. */
private const val TILE_PAIR_MIN_WIDTH_DP = 290

/** Two home tiles side by side at one height, or under each other where half the screen is too narrow. */
@Composable
private fun TilePair(content: @Composable (Modifier) -> Unit) {
	if (LocalConfiguration.current.screenWidthDp / LocalDensity.current.fontScale < TILE_PAIR_MIN_WIDTH_DP) {
		Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { content(Modifier.fillMaxWidth()) }
	} else {
		Row(
			modifier = Modifier.height(IntrinsicSize.Min),
			horizontalArrangement = Arrangement.spacedBy(12.dp)
		) { content(Modifier.weight(1f).fillMaxHeight()) }
	}
}

/** The daily: the one card on home in the accent's container tone, with the streak as a large number. */
@Composable
private fun DailyCard(
	streak: Int,
	balance: Long,
	solvedToday: Boolean,
	restoreAvailable: Boolean,
	restorableMissedDays: Int,
	restoreDaysLeft: Int?,
	onPlay: () -> Unit,
	onRestore: () -> Unit,
	modifier: Modifier = Modifier
) {
	AppPanel(
		modifier = modifier.fillMaxWidth(),
		color = MaterialTheme.colorScheme.primaryContainer,
		contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
		outlined = false
	) {
		Column(modifier = Modifier.padding(20.dp)) {
			Row(verticalAlignment = Alignment.CenterVertically) {
				Icon(painter = painterResource(R.drawable.ic_daily), contentDescription = null, modifier = Modifier.size(20.dp))
				Text(
					text = stringResource(R.string.home_daily_title),
					style = MaterialTheme.typography.titleMedium,
					modifier = Modifier.padding(start = 8.dp).weight(1f)
				)
				BalancePill(balance)
			}

			Row(modifier = Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
				Text(text = streak.toString(), style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.SemiBold)
				Column(modifier = Modifier.padding(start = 14.dp)) {
					Text(text = stringResource(R.string.home_streak_label), style = MaterialTheme.typography.labelLarge)
					Text(
						text = stringResource(if (solvedToday) R.string.home_daily_solved_today else R.string.home_daily_open),
						style = MaterialTheme.typography.bodyMedium,
						color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
					)
				}
			}

			Box(modifier = Modifier.padding(top = 16.dp)) {
				GradientButton(
					text = stringResource(if (solvedToday) R.string.home_daily_review else R.string.home_daily_play),
					onClick = onPlay,
					icon = if (solvedToday) null else Icons.Filled.PlayArrow
				)
			}

			if (restoreAvailable) {
				if (restorableMissedDays > 0) {
					Text(
						text = stringResource(R.string.daily_streak_break_notice, restorableMissedDays),
						style = MaterialTheme.typography.bodyMedium,
						modifier = Modifier.padding(top = 12.dp)
					)
					restoreDaysLeft?.let { daysLeft ->
						Text(
							text = if (daysLeft <= 1) {
								stringResource(R.string.daily_streak_break_last_day)
							} else {
								stringResource(R.string.daily_streak_break_window, daysLeft)
							},
							style = MaterialTheme.typography.bodyMedium,
							color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
							modifier = Modifier.padding(top = 2.dp)
						)
					}
				}
				OutlinedActionButton(
					text = stringResource(R.string.daily_streak_restore_button),
					onClick = onRestore,
					modifier = Modifier.padding(top = 8.dp)
				)
			}
		}
	}
}

/** A full-width pressable row card: a badge, a title, a line of detail and a chevron. */
@Composable
private fun WideRowCard(
	title: String,
	subtitle: String,
	onClick: () -> Unit,
	icon: ImageVector? = null,
	iconPainter: Painter? = null,
	badgeContainer: Color = MaterialTheme.colorScheme.secondaryContainer,
	badgeContent: Color = MaterialTheme.colorScheme.onSecondaryContainer
) {
	val shapes = LocalAppShapes.current
	Surface(
		onClick = onClick,
		shape = RoundedCornerShape(shapes.containerCorner),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
		contentColor = MaterialTheme.colorScheme.onSurface,
		border = cardBorder(),
		modifier = Modifier.fillMaxWidth()
	) {
		Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
			IconBadge(icon = icon, iconPainter = iconPainter, container = badgeContainer, content = badgeContent, size = 44.dp)
			Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
				Text(title, style = MaterialTheme.typography.titleMedium)
				Text(
					subtitle,
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					modifier = Modifier.padding(top = 2.dp)
				)
			}
			RowChevron()
		}
	}
}
