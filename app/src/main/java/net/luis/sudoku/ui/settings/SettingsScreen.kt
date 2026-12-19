package net.luis.sudoku.ui.settings

import android.Manifest
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import net.luis.sudoku.R
import net.luis.sudoku.data.local.ReminderKind
import net.luis.sudoku.data.local.ServerConfig
import net.luis.sudoku.data.local.ThemeMode
import net.luis.sudoku.domain.DifficultyOptions
import net.luis.sudoku.grid.GridSize
import net.luis.sudoku.grid.Variant
import net.luis.sudoku.notification.NotificationPermission
import net.luis.sudoku.ui.app.AppViewModel
import net.luis.sudoku.ui.common.dialogContainerColor
import net.luis.sudoku.ui.common.popupBorder
import net.luis.sudoku.ui.common.AppDialog
import net.luis.sudoku.ui.common.AppSwitch
import net.luis.sudoku.ui.common.AppTextButton
import net.luis.sudoku.ui.common.RowChevron
import net.luis.sudoku.ui.common.RowValue
import net.luis.sudoku.ui.common.SegmentedPicker
import net.luis.sudoku.ui.common.SettingsGroup
import net.luis.sudoku.ui.common.SettingsRow
import net.luis.sudoku.ui.common.difficultyLabel
import net.luis.sudoku.ui.theme.AppTheme
import net.luis.sudoku.ui.theme.AppThemeCatalog
import net.luis.sudoku.ui.theme.LocalAppShapes
import net.luis.sudoku.ui.theme.LocalDarkTheme
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Everything configurable, in one place (UI item 7): appearance (language + light/dark), the gameplay
 * preferences that used to live in a dialog on the game screen (item 2), and the server section.
 *
 * The gameplay preferences moved here wholesale - they were "call-site defaults, not yet backed by a
 * settings screen" (feature-spec §5.2/§5.6/§6b), and a settings screen now exists.
 *
 * Settings item 2: signing in is **not** here any more. It was four ways in sharing one form at the bottom
 * of a scroll, which is what "does not look and feel good" was about; it is a staged workflow on its own
 * destination now, and what is left here is the status line and the way to it.
 */
@Composable
fun SettingsScreen(
	appViewModel: AppViewModel,
	onOpenAccount: () -> Unit,
	onOpenLearnSettings: () -> Unit,
	modifier: Modifier = Modifier
) {
	val preferences = appViewModel.preferences

	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 16.dp, vertical = 8.dp),
		verticalArrangement = Arrangement.spacedBy(20.dp)
	) {
		// Settings item 2: the server section is a *status line and a door*, not the whole sign-in flow - see
		// [net.luis.sudoku.ui.settings.account.AccountScreen]. First on the screen since the redesign, as the
		// profile card a settings tab conventionally opens with. Read from `AppViewModel`, which collects the
		// store continuously, so coming back from that screen shows the new state.
		AccountCard(config = appViewModel.serverConfig, onClick = onOpenAccount)

		SettingsGroup(title = stringResource(R.string.settings_header_appearance)) {
			Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
				Row(verticalAlignment = Alignment.CenterVertically) {
					Text(
						stringResource(R.string.settings_theme_style_label),
						style = MaterialTheme.typography.bodyLarge,
						modifier = Modifier.weight(1f)
					)
					RowValue(AppThemeCatalog.byId(preferences.themeId).displayName)
				}
				ThemePicker(
					selected = preferences.themeId,
					onSelect = appViewModel::setThemeId,
					modifier = Modifier.padding(top = 12.dp)
				)
				Text(
					text = stringResource(R.string.settings_board_theme_note),
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					modifier = Modifier.padding(top = 8.dp)
				)
				Text(
					stringResource(R.string.settings_theme_label),
					style = MaterialTheme.typography.bodyLarge,
					modifier = Modifier.padding(top = 20.dp)
				)
				SegmentedPicker(
					options = ThemeMode.entries.toList(),
					selected = preferences.themeMode,
					// "System" rather than "Follow system": three segments share one row, and the long label was
					// the one that got cut off.
					optionLabel = { if (it == ThemeMode.SYSTEM) stringResource(R.string.settings_theme_system_short) else themeModeLabel(it) },
					onSelect = appViewModel::setThemeMode,
					modifier = Modifier.padding(top = 10.dp)
				)
			}
			MenuRow(
				title = stringResource(R.string.settings_language_label),
				valueLabel = languageLabel(preferences.languageTag),
				options = SUPPORTED_LANGUAGES,
				optionLabel = { languageLabel(it) },
				onSelect = appViewModel::setLanguageTag
			)
		}

		// Daily item 1: both daily settings live here rather than on the board - a reminder schedule and
		// tomorrow's difficulty are configuration, and configuring them meant opening today's puzzle first.
		SettingsGroup(title = stringResource(R.string.settings_header_daily)) {
			// The daily is played at the size the server configures (§8.1), and that size decides which bands
			// exist at all - so the picker offers the daily's own set rather than all fifteen.
			val dailySize = appViewModel.serverConfig.cachedDailySize?.let(GridSize::ofEdgeLength) ?: GridSize.NINE
			MenuRow(
				title = stringResource(R.string.settings_daily_difficulty_label),
				subtitle = stringResource(R.string.settings_daily_difficulty_note),
				// Shown snapped, because that is what the daily will actually be: a stored choice the configured
				// size cannot produce is snapped by the generator anyway. Classic, always: the daily variant is
				// fixed server-side and is not a setting (server-spec §3).
				valueLabel = difficultyLabel(DifficultyOptions.snap(dailySize, Variant.CLASSIC, appViewModel.pendingDailyDifficulty)),
				options = DifficultyOptions.supportedAt(dailySize, Variant.CLASSIC),
				optionLabel = { difficultyLabel(it) },
				onSelect = appViewModel::setDailyDifficulty
			)
			ReminderSetting(
				label = stringResource(R.string.daily_remind_me),
				enabled = preferences.dailyReminderEnabled,
				time = preferences.dailyReminderTime,
				onEnabledChange = { appViewModel.setReminderEnabled(ReminderKind.DAILY, it) },
				onTimeChange = { appViewModel.setReminderTime(ReminderKind.DAILY, it) }
			)
			ReminderSetting(
				label = stringResource(R.string.settings_end_of_day_reminder),
				enabled = preferences.endOfDayReminderEnabled,
				time = preferences.endOfDayReminderTime,
				onEnabledChange = { appViewModel.setReminderEnabled(ReminderKind.END_OF_DAY, it) },
				onTimeChange = { appViewModel.setReminderTime(ReminderKind.END_OF_DAY, it) }
			)
		}

		SettingsGroup(title = stringResource(R.string.settings_header_gameplay)) {
			SwitchRow(
				label = stringResource(R.string.pref_auto_candidate_mode),
				note = stringResource(R.string.pref_auto_candidate_unavailable_lisa),
				checked = preferences.autoCandidateMode,
				onCheckedChange = appViewModel::setAutoCandidateMode
			)
			SwitchRow(
				label = stringResource(R.string.pref_hex_display),
				checked = preferences.hexDisplay,
				onCheckedChange = appViewModel::setHexDisplay
			)
			SwitchRow(
				label = stringResource(R.string.pref_sound_enabled),
				checked = preferences.soundEnabled,
				onCheckedChange = appViewModel::setSoundEnabled
			)
			// Both started in a beta section of their own and left it in 2.3.0. Each keeps its own switch and its
			// own sentence, so turning one off does not turn off the other.
			SwitchRow(
				label = stringResource(R.string.pref_dual_ink),
				note = stringResource(R.string.pref_dual_ink_note),
				checked = preferences.dualInk,
				onCheckedChange = appViewModel::setDualInk
			)
			SwitchRow(
				label = stringResource(R.string.pref_every_occurrence_peers),
				note = stringResource(R.string.pref_every_occurrence_peers_note),
				checked = preferences.everyOccurrencePeers,
				onCheckedChange = appViewModel::setEveryOccurrencePeers
			)
		}

		// The learn area keeps its own preferences on their own screen, the way the account does: the training
		// lets a player switch a screen off from inside a lesson, and a choice made in passing needs somewhere
		// obvious to be taken back.
		SettingsGroup(title = stringResource(R.string.settings_header_learn)) {
			SettingsRow(
				title = stringResource(R.string.settings_open_learn),
				subtitle = stringResource(R.string.settings_learn_note),
				iconPainter = painterResource(R.drawable.ic_learn),
				onClick = onOpenLearnSettings,
				trailing = { RowChevron() }
			)
		}

		// Features that are still being tried out, each one off until the player asks for it. Its own group,
		// because what the group says about its contents is the point: they can still change.
		SettingsGroup(title = stringResource(R.string.settings_header_beta)) {
			Text(
				text = stringResource(R.string.settings_beta_note),
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
			)
			SwitchRow(
				label = stringResource(R.string.pref_beta_input_guard),
				note = stringResource(R.string.pref_beta_input_guard_note),
				checked = preferences.betaInputGuard,
				onCheckedChange = appViewModel::setBetaInputGuard
			)
		}
		Box(modifier = Modifier.padding(bottom = 4.dp))
	}
}

/**
 * The account door, drawn as a profile card: the signed-in name's initial in a circle, the status line, and
 * a chevron to the account screen.
 */
@Composable
private fun AccountCard(config: ServerConfig, onClick: () -> Unit) {
	val shapes = LocalAppShapes.current
	val signedIn = config.isConfigured && config.isAuthenticated
	Surface(
		onClick = onClick,
		shape = RoundedCornerShape(shapes.containerCorner),
		color = MaterialTheme.colorScheme.secondaryContainer,
		contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
		modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
	) {
		Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
			Box(
				modifier = Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
				contentAlignment = Alignment.Center
			) {
				val initial = config.displayName?.firstOrNull()?.uppercaseChar()
				if (signedIn && initial != null) {
					Text(initial.toString(), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimary)
				} else {
					Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
				}
			}
			Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
				Text(stringResource(R.string.settings_open_account), style = MaterialTheme.typography.titleMedium)
				Text(
					serverStatusLine(config),
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
					modifier = Modifier.padding(top = 2.dp)
				)
			}
			Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null)
		}
	}
}

/**
 * Which look the app is wearing, as a row of swatches - each a small preview of the theme's own page,
 * accent and contrast colour, in the light or dark variant that is showing.
 *
 * Here rather than in the shop because there is nothing to buy yet: every theme is owned by default until a
 * purchase can be recorded server side (see `ShopScreen`). The catalog supplies its own display names, which
 * is why nothing here is a string resource: a theme's name is closer to a product name than to app copy.
 */
@Composable
private fun ThemePicker(selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
	val dark = LocalDarkTheme.current
	val index = AppThemeCatalog.ALL.indexOfFirst { it.id == selected }.coerceAtLeast(0)
	// Opens on the theme in use, which is otherwise past the right edge for the later ones.
	val listState = rememberLazyListState(initialFirstVisibleItemIndex = (index - 1).coerceAtLeast(0))
	LazyRow(
		state = listState,
		modifier = modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.spacedBy(12.dp)
	) {
		items(AppThemeCatalog.ALL, key = { it.id }) { theme ->
			ThemeSwatch(theme = theme, dark = dark, selected = theme.id == selected, onClick = { onSelect(theme.id) })
		}
	}
}

@Composable
private fun ThemeSwatch(theme: AppTheme, dark: Boolean, selected: Boolean, onClick: () -> Unit) {
	val scheme = theme.chrome(dark).colorScheme
	val ring = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
	val description = if (selected) stringResource(R.string.settings_theme_selected, theme.displayName) else theme.displayName
	Column(
		horizontalAlignment = Alignment.CenterHorizontally,
		modifier = Modifier
			.clip(RoundedCornerShape(18.dp))
			.clickable(onClick = onClick)
			.semantics(mergeDescendants = true) { this.contentDescription = description }
			.padding(4.dp)
	) {
		Box(
			modifier = Modifier
				.size(width = 64.dp, height = 76.dp)
				.border(BorderStroke(2.5.dp, ring), RoundedCornerShape(16.dp))
				.padding(4.dp)
				.clip(RoundedCornerShape(12.dp))
				.background(scheme.surface)
		) {
			Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
				Box(modifier = Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp)).background(scheme.primary))
				Box(modifier = Modifier.fillMaxWidth(0.7f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(scheme.surfaceContainerHighest))
				Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
					Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(scheme.tertiary))
					Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(scheme.primaryContainer))
				}
			}
			if (selected) {
				Box(
					modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp).size(18.dp).clip(CircleShape).background(scheme.primary),
					contentAlignment = Alignment.Center
				) {
					Icon(Icons.Filled.Check, contentDescription = null, tint = scheme.onPrimary, modifier = Modifier.size(12.dp))
				}
			}
		}
		Text(
			theme.displayName,
			style = MaterialTheme.typography.labelMedium,
			color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
			modifier = Modifier.padding(top = 6.dp)
		)
	}
}

/** What the settings screen says about the server without asking it anything. */
@Composable
private fun serverStatusLine(config: ServerConfig): String = when {
	!config.isConfigured -> stringResource(R.string.settings_no_server_configured)
	!config.isAuthenticated -> stringResource(R.string.settings_connected_not_signed_in, config.serverUrl ?: "")
	else -> stringResource(R.string.settings_signed_in_as, config.displayName ?: "", config.role ?: "")
}

/**
 * A setting that is on or off: the row is the touch target, so tapping the label flips it too.
 *
 * @param note the sentence explaining the setting, under its label rather than in a paragraph of its own
 */
@Composable
private fun SwitchRow(
	label: String,
	checked: Boolean,
	onCheckedChange: (Boolean) -> Unit,
	note: String? = null,
	enabled: Boolean = true
) {
	SettingsRow(
		title = label,
		subtitle = note,
		enabled = enabled,
		onClick = { onCheckedChange(!checked) },
		trailing = { AppSwitch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled) }
	)
}

/** A setting with several values: the current one at the end of the row, the others in a menu under it. */
@Composable
private fun <T> MenuRow(
	title: String,
	valueLabel: String,
	options: List<T>,
	optionLabel: @Composable (T) -> String,
	onSelect: (T) -> Unit,
	subtitle: String? = null
) {
	var expanded by remember { mutableStateOf(false) }
	SettingsRow(
		title = title,
		subtitle = subtitle,
		onClick = { expanded = true },
		stackWhenLarge = true,
		trailing = {
			// The menu hangs off the value rather than off the row, so it opens where the player tapped to change.
			Box {
				Row(verticalAlignment = Alignment.CenterVertically) {
					RowValue(valueLabel)
					Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
				}
				DropdownMenu(
					expanded = expanded,
					onDismissRequest = { expanded = false },
					shape = RoundedCornerShape(LocalAppShapes.current.fieldCorner),
					containerColor = dialogContainerColor(),
					border = popupBorder()
				) {
					options.forEach { option ->
						val label = optionLabel(option)
						DropdownMenuItem(
							text = { Text(label) },
							trailingIcon = if (label == valueLabel) {
								{ Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
							} else null,
							onClick = {
								onSelect(option)
								expanded = false
							}
						)
					}
				}
			}
		}
	)
}

/**
 * The languages the app actually ships translations for, plus "follow the system". A fixed list rather
 * than every locale the device knows: an unlisted language would just fall back to English anyway.
 */
private val SUPPORTED_LANGUAGES = listOf<String?>(null, "en", "de")

@Composable
private fun languageLabel(tag: String?): String = when (tag) {
	null -> stringResource(R.string.settings_language_system)
	"de" -> stringResource(R.string.settings_language_german)
	else -> stringResource(R.string.settings_language_english)
}

@Composable
private fun themeModeLabel(mode: ThemeMode): String = when (mode) {
	ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_system)
	ThemeMode.LIGHT -> stringResource(R.string.settings_theme_light)
	ThemeMode.DARK -> stringResource(R.string.settings_theme_dark)
}

/**
 * One reminder opt-in (daily item 1, feature-spec §8.3.2) and, while it is on, the time it fires at. Where
 * `POST_NOTIFICATIONS` exists it is asked for at opt-in time, not on first launch, which is why the launcher
 * lives next to the switch rather than in the Activity. Below Android 13 there is no such permission and the
 * switch simply takes effect, which is what [NotificationPermission] decides.
 *
 * The time is hidden while the switch is off: a time for a notification that will not be sent is a setting
 * that does nothing, and the stored one is kept for when it is switched back on.
 */
@Composable
private fun ReminderSetting(
	label: String,
	enabled: Boolean,
	time: LocalTime,
	onEnabledChange: (Boolean) -> Unit,
	onTimeChange: (LocalTime) -> Unit,
	modifier: Modifier = Modifier
) {
	val context = LocalContext.current
	val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
		if (granted) onEnabledChange(true)
	}
	var picking by remember { mutableStateOf(false) }
	// The device's own 12/24 hour choice rather than the locale's, so the setting reads the way the status bar
	// clock does.
	val is24Hour = DateFormat.is24HourFormat(context)

	Column(modifier = modifier.fillMaxWidth()) {
		SwitchRow(
			label = label,
			checked = enabled,
			onCheckedChange = { enable ->
				when {
					!enable -> onEnabledChange(false)
					NotificationPermission.isGranted(context) -> onEnabledChange(true)
					else -> permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
				}
			}
		)
		if (enabled) {
			SettingsRow(
				title = stringResource(R.string.settings_reminder_time_row),
				onClick = { picking = true },
				modifier = Modifier.padding(start = 16.dp),
				trailing = { RowValue(formatTime(time, is24Hour)) }
			)
		}
	}

	if (picking) {
		ReminderTimeDialog(
			initial = time,
			is24Hour = is24Hour,
			onDismiss = { picking = false },
			onConfirm = {
				picking = false
				onTimeChange(it)
			}
		)
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(initial: LocalTime, is24Hour: Boolean, onDismiss: () -> Unit, onConfirm: (LocalTime) -> Unit) {
	val state = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = is24Hour)

	AppDialog(
		onDismissRequest = onDismiss,
		title = { Text(stringResource(R.string.settings_reminder_time_dialog_title)) },
		text = { TimePicker(state = state) },
		confirmButton = {
			AppTextButton(text = stringResource(R.string.action_ok), onClick = { onConfirm(LocalTime.of(state.hour, state.minute)) })
		},
		dismissButton = { AppTextButton(text = stringResource(R.string.action_cancel), onClick = onDismiss) }
	)
}

private fun formatTime(time: LocalTime, is24Hour: Boolean): String =
	time.format(DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a", Locale.getDefault()))

