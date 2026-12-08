package net.luis.sudoku

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import android.graphics.Color as AndroidColor
import androidx.compose.runtime.DisposableEffect
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import net.luis.sudoku.data.local.ThemeMode
import net.luis.sudoku.data.remote.SessionEndReason
import net.luis.sudoku.ui.app.AppViewModel
import net.luis.sudoku.ui.code.EnterCodeScreen
import net.luis.sudoku.ui.common.AppDialog
import net.luis.sudoku.ui.common.AppIconButton
import net.luis.sudoku.ui.common.AppTextButton
import net.luis.sudoku.ui.common.InfoDialog
import net.luis.sudoku.ui.game.GameScreen
import net.luis.sudoku.ui.game.GameTopBarActions
import net.luis.sudoku.ui.multiplayer.MatchStatusAction
import net.luis.sudoku.ui.multiplayer.MatchStatusHolder
import net.luis.sudoku.ui.generator.GeneratorScreen
import net.luis.sudoku.ui.home.HomeScreen
import net.luis.sudoku.ui.multiplayer.MultiplayerHubScreen
import net.luis.sudoku.ui.multiplayer.MultiplayerScreen
import net.luis.sudoku.ui.multiplayer.setup.CreateMatchScreen
import net.luis.sudoku.ui.multiplayer.setup.JoinMatchScreen
import net.luis.sudoku.ui.multiplayer.wait.MatchWaitScreen
import net.luis.sudoku.ui.multiplayer.players.PlayerDetailScreen
import net.luis.sudoku.ui.multiplayer.players.PlayersScreen
import net.luis.sudoku.ui.navigation.PlayMode
import net.luis.sudoku.ui.presence.MatchRequestOverlay
import net.luis.sudoku.ui.presence.PresenceViewModel
import net.luis.sudoku.ui.navigation.PlayRequest
import net.luis.sudoku.ui.navigation.Routes
import net.luis.sudoku.ui.settings.SettingsScreen
import net.luis.sudoku.ui.settings.account.AccountScreen
import net.luis.sudoku.ui.shop.ShopScreen
import net.luis.sudoku.ui.learn.LearnExampleScreen
import net.luis.sudoku.ui.learn.LearnLevelsScreen
import net.luis.sudoku.ui.learn.LearnBriefScreen
import net.luis.sudoku.ui.learn.LearnScreen
import net.luis.sudoku.ui.learn.LearnSettingsScreen
import net.luis.sudoku.ui.learn.LearnTrainScreen
import net.luis.sudoku.ui.learn.LearnTechniqueScreen
import net.luis.sudoku.ui.stats.StatsScreen
import net.luis.sudoku.ui.theme.AppThemeCatalog
import net.luis.sudoku.ui.theme.SudokuAndroidTheme
import net.luis.sudoku.ui.theme.isDarkTheme
import net.luis.sudoku.ui.theme.appBackground
import java.util.Locale

/**
 * A context whose `getResources()` already resolves to the chosen language, so everything below it in the
 * composition - `stringResource`, plurals, anything reading `LocalContext` - localizes without the Activity
 * being recreated (settings item 1).
 */
private class LocalizedContextWrapper(base: Context, locale: Locale) : ContextWrapper(base) {

	private val localizedResources: Resources = run {
		val configuration = Configuration(base.resources.configuration)
		configuration.setLocale(locale)
		base.createConfigurationContext(configuration).resources
	}

	override fun getResources(): Resources = this.localizedResources
}

/** The scrims `enableEdgeToEdge()` draws behind three-button navigation by default, kept as they were. */
private val LightBarScrim = AndroidColor.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DarkBarScrim = AndroidColor.argb(0x80, 0x1b, 0x1b, 0x1b)

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		enableEdgeToEdge()
		setContent {
			val appViewModel: AppViewModel = hiltViewModel()
			val preferences = appViewModel.preferences

			// Settings item 1: the language is applied *inside* the composition, by handing the tree a
			// context whose resources are already localized.
			//
			// The platform's per-app language API (LocaleManager.applicationLocales) was doing this before,
			// and it recreates the Activity to take effect - which is exactly the multi-second blank screen:
			// the whole tree is torn down and every view model re-reads DataStore before anything can draw.
			// Swapping a CompositionLocal instead recomposes the strings in place, with no teardown at all.
			// (This is how ../FitnessTracker does it, which is what the report pointed at.)
			val baseContext = LocalContext.current
			val localizedContext = remember(preferences.languageTag) {
				preferences.languageTag?.let { LocalizedContextWrapper(baseContext, Locale.forLanguageTag(it)) } ?: baseContext
			}
			// Material3 components (the date picker, for one) read their locale from LocalConfiguration, not
			// from LocalContext, so both have to be provided or those would stay in the system language.
			val localizedConfiguration = remember(preferences.languageTag) { localizedContext.resources.configuration }

			// The system bars follow the app's own light/dark choice, not the system's: `enableEdgeToEdge()`
			// on its own reads the system setting, so a player who picked Dark on a light phone got dark
			// screens under a light navigation bar scrim and dark status bar icons on a dark page.
			val darkTheme = isDarkTheme(preferences.themeMode)
			DisposableEffect(darkTheme) {
				val transparent = AndroidColor.TRANSPARENT
				enableEdgeToEdge(
					statusBarStyle = if (darkTheme) SystemBarStyle.dark(transparent) else SystemBarStyle.light(transparent, transparent),
					navigationBarStyle = if (darkTheme) SystemBarStyle.dark(DarkBarScrim) else SystemBarStyle.light(LightBarScrim, DarkBarScrim)
				)
				onDispose {}
			}

			CompositionLocalProvider(
				LocalContext provides localizedContext,
				LocalConfiguration provides localizedConfiguration
			) {
				SudokuAndroidTheme(
					themeMode = preferences.themeMode,
					theme = AppThemeCatalog.byId(preferences.themeId),
					dualInk = preferences.dualInk,
					everyOccurrencePeers = preferences.everyOccurrencePeers
				) {
					SudokuApp(appViewModel)
				}
			}
		}
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SudokuApp(appViewModel: AppViewModel) {
	val navController = rememberNavController()
	// Activity-scoped: the heartbeat has to outlive every destination, and a match request must surface
	// wherever the player currently is - including mid-puzzle.
	val presenceViewModel: PresenceViewModel = hiltViewModel()

	// Online status is tied to the lifecycle, not to the view model: STARTED means the app is actually in
	// front of the player, which is what "online" should mean. Beating from the view model's own scope
	// instead would report a process that Android has merely not killed yet - a player shown as available
	// while their phone is in a pocket, and a wakeup every few seconds to say so.
	val lifecycleOwner = LocalLifecycleOwner.current
	LaunchedEffect(lifecycleOwner) {
		lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) { presenceViewModel.runHeartbeat() }
	}
	val backStackEntry by navController.currentBackStackEntryAsState()
	val route = backStackEntry?.destination?.route
	val onHome = route == Routes.HOME
	// General items 1-3: a top-bar button is only drawn where it leads somewhere the player is not already,
	// and a board gets none of them at all.
	//
	// Every one of these was reachable from everywhere, which produced a settings icon on the settings
	// screen, a players icon on the players screen, and a row of ways to leave a running, timed puzzle sitting
	// permanently above the board. What survives on a board is the server warning, because that is a status
	// rather than a way out of the game.
	//
	// Gated by **area, not by route**. Checking the single route was the bug: the account screen is a
	// sub-screen of settings and the profile is a sub-screen of the players list, so both fell outside the
	// test and got the full set of icons back one tap into the very section they belong to.
	//
	// Inside either area both icons are gone. Neither leads anywhere from there - one is where you already
	// are, and the other is the peer section, which is reached from home like everything else.
	val onGameScreen = route == Routes.PLAY || route == Routes.MULTIPLAYER
	val inSettingsArea = route == Routes.SETTINGS || route == Routes.ACCOUNT || route == Routes.LEARN_SETTINGS
	val inPlayersArea = route == Routes.FRIENDS || route == Routes.PLAYER_DETAIL
	// Learn item 9: the wiki and everything under it is an area of its own, and it gets the same treatment
	// the other two do. A player reading about a technique is not on their way to the players list, and the
	// settings icon over a page of body text is one tap out of the thing they came to read.
	//
	// The whole area, list included, and not only the pages below it: the list is reached from home and from
	// a running board, both of which have those icons already, so drawing them again here says nothing.
	val inLearnArea = route == Routes.LEARN || route == Routes.LEARN_TECHNIQUE || route == Routes.LEARN_EXAMPLE ||
		route == Routes.LEARN_LEVELS || route == Routes.LEARN_TRAIN || route == Routes.LEARN_BRIEF
	val showTopLevelNavigation = !onGameScreen && !inSettingsArea && !inPlayersArea && !inLearnArea
	// Game item 3: the play screen publishes its share action here, so it renders next to settings.
	val gameTopBarActions = remember { GameTopBarActions() }
	// The same idea for a running match's connection status, and the same reason it is up here rather than
	// over the board: it is a status, not an event (see MatchStatusHolder).
	val matchStatus = remember { MatchStatusHolder() }
	// Settings item 1: the warning icon is a status; the explanation behind it is on demand only.
	var showUnreachableMessage by remember { mutableStateOf(false) }
	// General item 5: leaving a board is a decision, so the arrow asks before taking it.
	var showLeaveGameConfirm by remember { mutableStateOf(false) }
	// Game item 3: what the toggle draws, and what it would switch to. Resolved through the same helper the
	// theme itself uses, so `SYSTEM` reports what is actually on screen rather than a third state the toggle
	// has no icon for.
	val darkTheme = isDarkTheme(appViewModel.preferences.themeMode)
	// Learn item 12: which language is on screen right now, which is not the same question as which one was
	// chosen. `languageTag` is null while the app follows the system, and a toggle cannot say what it would
	// switch to without knowing what the reader is actually looking at - so it is read off the configuration
	// the composition was handed, which is the system's own when nothing was chosen.
	val language = appViewModel.preferences.languageTag ?: LocalConfiguration.current.locales[0].language

	// General item 1: the app's content color, stated once, here.
	//
	// The container has to be transparent for the gradient behind it to show, and Material3 derives a
	// Scaffold's content color with `contentColorFor(containerColor)` - which matches no scheme role for
	// `Transparent`, falls back to `LocalContentColor`, and at the root of the composition that is **black**,
	// in dark mode as well. Every `Text` that neither sets a color nor sits inside a Surface inherited it, so
	// the game screen (the one screen that paints text straight onto the background: the timer, the hearts
	// row, the daily notice) came out black on a near-black board. Cards were already working around it one
	// at a time - see `SectionCard` and `NumberPad`, which both had to say `contentColor` for the same reason.
	Scaffold(
		modifier = Modifier.fillMaxSize().appBackground(),
		containerColor = Color.Transparent,
		contentColor = MaterialTheme.colorScheme.onBackground,
		topBar = {
			TopAppBar(
				title = { Text(titleFor(route), style = MaterialTheme.typography.titleLarge) },
				colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
				navigationIcon = {
					if (!onHome) {
						// General item 5: on a board this is a *cancel*, not a back step. Popping one entry landed
						// the player wherever they happened to come from - the generator, the lobby, a share code -
						// and did it silently, mid-puzzle, on one stray tap. It asks first and then goes home.
						//
						// Daily item 1: only while a game is actually running. Once the board is finished the screen
						// is a *result*, and the clearest case is a daily solved earlier in the day and reopened
						// from Review - nothing is being played, so asking whether to stop playing had no answer
						// that made sense. The play screen publishes which of the two it is (see
						// `GameTopBarActions.leaveNeedsConfirm`); a result gets the ordinary back arrow.
						val confirmLeave = onGameScreen && gameTopBarActions.leaveNeedsConfirm
						AppIconButton(
							icon = if (confirmLeave) Icons.Filled.Close else Icons.Filled.ArrowBack,
							contentDescription = stringResource(
								if (confirmLeave) R.string.action_leave_game else R.string.action_back
							),
							onClick = { if (confirmLeave) showLeaveGameConfirm = true else navController.popBackStack() }
						)
					}
				},
				actions = {
					// A running match's connection status, left of everything else and drawn on a board where
					// the navigation icons are not - it is the same class of thing as the server warning that
					// follows it, and the two lead the row together for that reason.
					MatchStatusAction(matchStatus)
					// Settings item 1: the whole app's report that the server is not answering, in one place.
					//
					// It used to be an error dialog raised by whichever screen happened to fire a request -
					// settings and the players list both do so on open - which put a modal over a screen the
					// player had usually come to for something else entirely. This is a *status*, so it is
					// drawn as one and stays out of the way; the message is still there for anyone who wants
					// it, one tap away, which is the only popup left for this.
					//
					// Issue 2.3.0/4: first in the row, so it holds the same place on every screen. It used to
					// sit next to the friends button, which is the leftmost action on the home screen and no
					// action at all on a board or in the wiki - so the warning moved to the far right there,
					// and the one status the whole app shares changed position depending on where it appeared.
					// A status belongs with the match status, not among the buttons a screen happens to offer.
					if (appViewModel.serverConfig.isConfigured && appViewModel.serverConfig.isAuthenticated && !presenceViewModel.serverReachable) {
						IconButton(onClick = { showUnreachableMessage = true }) {
							// Image, not Icon: full-colour artwork, which Icon would flatten to a silhouette.
							Image(
								painter = painterResource(R.drawable.ic_warning),
								contentDescription = stringResource(R.string.settings_server_unreachable),
								modifier = Modifier.size(24.dp)
							)
						}
					}
					// Singleplayer item 1: sharing has a call site again.
					//
					// It was published by the play screen and rendered nowhere, because the branch that drew it was
					// removed when boards stopped drawing top-bar buttons - so `GameTopBarActions` was being filled
					// in every frame by a screen the action could not be reached from. Gated on the action existing
					// rather than on `showTopLevelNavigation`, for the same reason the server warning above is: this
					// is not a way *out* of the board, it is something to do *with* the board. The play screen still
					// withdraws it wherever sharing is meaningless - the daily, whose puzzle everybody already has,
					// and a finished game.
					// The way from a running game into the technique wiki, next to share. A player stuck on a
					// board is exactly the player a technique list is for, and a hint that names a technique
					// (see `HintAdviceRow`) is the other half of the same route.
					//
					// Game item 1 (2.1.0): in reference mode, so what opens is the descriptions and the worked
					// examples and not the training. There is a puzzle running behind this screen; the way out
					// of it is not a second one (see `Routes.ARG_REFERENCE`).
					if (onGameScreen) {
						AppIconButton(
							iconPainter = painterResource(R.drawable.ic_learn),
							contentDescription = stringResource(R.string.learn_open_wiki),
							onClick = { navController.navigate(Routes.learn(reference = true)) }
						)
					}
					gameTopBarActions.onShare?.let { share ->
						AppIconButton(
							icon = Icons.Filled.Share,
							contentDescription = stringResource(R.string.action_share),
							onClick = share
						)
					}
					// Game item 3: light and dark, one tap - **on a board only**.
					//
					// A board is the one place where the mode is worth a shortcut: it is where the player sits for a long
					// time, and where a screen that is suddenly too bright gets noticed. Everywhere else settings is one
					// tap away and offers the full choice, including following the system, so a second control that can
					// only say light or dark would be a worse version of one already in reach.
					//
					// It writes LIGHT or DARK, never SYSTEM: this is a deliberate override of the stored preference, and
					// the settings dropdown stays the only way back to following the system.
					//
					// Learn item 12: the wiki gets it for the same reason the board does. It is the other screen the
					// player sits on for a long stretch, it is the one that is nothing but body text, and the settings
					// icon that used to be the way to the switch is deliberately gone from here (learn item 9).
					if (onGameScreen || inLearnArea) {
						AppIconButton(
							iconPainter = painterResource(if (darkTheme) R.drawable.ic_theme_light else R.drawable.ic_theme_dark),
							contentDescription = stringResource(
								if (darkTheme) R.string.action_theme_light else R.string.action_theme_dark
							),
							onClick = { appViewModel.setThemeMode(if (darkTheme) ThemeMode.LIGHT else ThemeMode.DARK) }
						)
					}
					// Learn item 12: and the language, next to it, on the learn screens only.
					//
					// This is where switching languages is actually a *reading* decision rather than a setting: the
					// wiki is the one place in the app whose text is long enough to be worth having in the other
					// language, and comparing the two wordings of a technique is a reasonable thing to want to do
					// mid-page. Everywhere else the strings are labels, and settings offers the full choice.
					//
					// Like the theme toggle it writes a concrete value rather than "follow the system", and shows the
					// language it switches *to*. Two languages ship, so one tap is the whole choice.
					if (inLearnArea) {
						LanguageToggle(current = language, onSelect = appViewModel::setLanguageTag)
					}
					// UI item 9: the friends button sits immediately left of settings, and only exists once a
					// server is configured and signed in (feature-spec §9.1's "no multiplayer UI anywhere").
					if (appViewModel.serverConfig.isConfigured && appViewModel.serverConfig.isAuthenticated) {
						if (showTopLevelNavigation) IconButton(onClick = { navController.navigate(Routes.FRIENDS) }) {
							// Invite item 2: the popup is transient, so the badge is what is left behind. It rides
							// the players button because the players screen is the way to whoever sent the invite,
							// and it counts rather than just dotting - two waiting invites is a different situation
							// from one, and the count is the only place that shows.
							val pending = presenceViewModel.pendingRequests
							BadgedBox(
								badge = {
									if (pending.isNotEmpty()) {
										Badge(
											containerColor = MaterialTheme.colorScheme.error,
											contentColor = MaterialTheme.colorScheme.onError
										) { Text(pending.size.toString()) }
									}
								}
							) {
								Icon(painterResource(R.drawable.ic_multiplayer), contentDescription = stringResource(R.string.tab_friends))
							}
						}
					}
					// UI item 7: settings top right, except inside the settings or players area and on a board.
					if (showTopLevelNavigation) {
						AppIconButton(
							icon = Icons.Filled.Settings,
							contentDescription = stringResource(R.string.tab_settings),
							onClick = { navController.navigate(Routes.SETTINGS) }
						)
					}
				}
			)
		}
	) { innerPadding ->
		Box(modifier = Modifier.padding(innerPadding)) {
			AppNavHost(navController, appViewModel, presenceViewModel, gameTopBarActions, matchStatus, Modifier)

			presenceViewModel.incomingRequest?.let { request ->
				// Invite item 2: a few seconds, then it takes itself away. Keyed on the request id so each new
				// invite gets its own full window rather than inheriting the remainder of the previous one's,
				// and the view model only closes the popup - the invite stays pending and stays joinable.
				LaunchedEffect(request.id) {
					delay(REQUEST_POPUP_MS)
					presenceViewModel.hidePopup()
				}
				MatchRequestOverlay(
					request = request,
					onAccept = {
						presenceViewModel.acceptRequest(request)
						navController.navigate(Routes.multiplayerJoin(request.matchId, request.inviteToken))
					},
					onDecline = presenceViewModel::dismissRequest,
					// Invite item 2: swiping does what the timer does, not what Decline does - the request stays
					// unanswered, and stays waiting on the players list.
					onSwipeAway = presenceViewModel::hidePopup,
					modifier = Modifier.align(Alignment.TopCenter)
				)
			}

			// Being removed from a server has to be announced from the shell, not from a screen: the request
			// that discovers it is whichever one happened to run - usually the presence heartbeat - and the
			// player may be anywhere, including mid-puzzle. A dialog rather than the match request's banner
			// because there is nothing to miss here: the session is already gone either way.
			if (showLeaveGameConfirm) {
				AppDialog(
					onDismissRequest = { showLeaveGameConfirm = false },
					title = { Text(stringResource(R.string.dialog_leave_game_title)) },
					text = { Text(stringResource(R.string.dialog_leave_game_message)) },
					confirmButton = {
						AppTextButton(
							text = stringResource(R.string.action_leave_game),
							destructive = true,
							onClick = {
								showLeaveGameConfirm = false
								// Straight home, and the board is taken off the back stack with it: a puzzle the
								// player has just chosen to leave must not be one Back press away.
								navController.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = true } }
							}
						)
					},
					dismissButton = {
						AppTextButton(
							text = stringResource(R.string.action_keep_playing),
							onClick = { showLeaveGameConfirm = false }
						)
					}
				)
			}

			if (showUnreachableMessage) {
				InfoDialog(
					title = stringResource(R.string.settings_server_unreachable_title),
					body = stringResource(R.string.settings_server_unreachable_body),
					onDismiss = { showUnreachableMessage = false }
				)
			}

			// Closing the app does not leave a match, so a player who was killed mid-game comes back still in
			// one, with the others held at a paused board for the rest of the reconnect grace. The shell asks
			// rather than the multiplayer screen: this is exactly the case where the player is *not* on that
			// screen, because the process died and took the navigation state with it.
			//
			// Not shown over a match that is already open - the only way that route is showing is that they
			// are already back in one.
			if (!onGameScreen) {
				appViewModel.runningMatch?.let { match ->
					AppDialog(
						// No dismiss: both answers do something, and closing the popup by accident would leave
						// the other players waiting for a decision that had already been made.
						onDismissRequest = {},
						title = { Text(stringResource(R.string.dialog_rejoin_match_title)) },
						text = { Text(stringResource(R.string.dialog_rejoin_match_message)) },
						confirmButton = {
							AppTextButton(
								text = stringResource(R.string.action_rejoin_match),
								onClick = {
									appViewModel.dismissRunningMatch()
									navController.navigate(Routes.multiplayerMatch(match.matchId, match.mode, match.stake))
								}
							)
						},
						dismissButton = {
							AppTextButton(
								text = stringResource(R.string.action_leave_match),
								destructive = true,
								onClick = appViewModel::leaveRunningMatch
							)
						}
					)
				}
			}

			// Not over a running game: a timed puzzle or a match is the wrong moment, and the notice waits
			// until the player is back on another screen.
			if (!onGameScreen) {
				appViewModel.availableUpdate?.let { version ->
					AppDialog(
						onDismissRequest = appViewModel::dismissAvailableUpdate,
						title = { Text(stringResource(R.string.dialog_update_available_title)) },
						text = { Text(stringResource(R.string.dialog_update_available_message, version, BuildConfig.VERSION_NAME)) },
						confirmButton = {
							AppTextButton(text = stringResource(R.string.action_ok), onClick = appViewModel::dismissAvailableUpdate)
						}
					)
				}
			}

			appViewModel.sessionEnded?.let { reason ->
				SessionEndedDialog(
					reason = reason,
					onDismiss = appViewModel::acknowledgeSessionEnd,
					onOpenSettings = {
						appViewModel.acknowledgeSessionEnd()
						navController.navigate(Routes.SETTINGS)
					}
				)
			}
		}
	}
}

/**
 * The learn area's language switch (learn item 12): one tap, between the two languages the app ships.
 *
 * A short label rather than a glyph, and the label names the language the page is **in** (issue 2.2.1/1).
 * It used to name the one the tap leads to, which is the reading every other toggle in the bar contradicts:
 * the theme toggle shows the theme you are in, the mode toggle the mode you are writing in, and a control
 * that shows its own opposite is read as a state display that is simply wrong. Two languages ship, so the
 * state and the action are the same tap either way, and the one the reader can verify against the words
 * around it is the current one. What the tap will do is said in the content description instead.
 *
 * It is an [IconButton] with two letters where the glyph goes, rather than the `TextButton` it started as.
 * A button and an icon button are not the same shape: `ButtonDefaults.MinWidth` is 58dp against an icon
 * button's 40dp container inside a 48dp touch target, and the text button's own 12dp of content padding sits
 * on top of that, so the toggle was a good ten dp wider than every icon beside it and pushed the whole action
 * row along. This way it takes exactly one icon slot, is centred like one, and inherits the bar's content
 * color the way one does.
 *
 * @param current the language on screen, as a two-letter code
 */
@Composable
private fun LanguageToggle(current: String, onSelect: (String?) -> Unit) {
	val german = current == GERMAN
	val target = if (german) ENGLISH else GERMAN
	val targetName = stringResource(if (german) R.string.settings_language_english else R.string.settings_language_german)
	// The label is the state, so the description has to be the action - otherwise a reader who cannot see the
	// two letters is told the language twice and never told what pressing does. Read out, "DE" is two letters
	// and says nothing at all either way.
	val description = stringResource(R.string.learn_language_switch_to, targetName)
	// Not [current] itself: that is the *locale*, and on a device set to a third language the app is still
	// drawing its English resources - a label reading "FR" would name a language nothing on the page is in.
	// Only the two the app ships can ever be shown, and anything that is not German is English.
	val label = if (german) GERMAN else ENGLISH
	IconButton(onClick = { onSelect(target) }) {
		Text(
			text = label.uppercase(Locale.ROOT),
			style = MaterialTheme.typography.labelLarge,
			modifier = Modifier.clearAndSetSemantics { this.contentDescription = description }
		)
	}
}

private const val ENGLISH = "en"

private const val GERMAN = "de"

/**
 * What a player is told when their session stops working (server-spec §7.2).
 *
 * The two cases read differently on purpose. Being removed is somebody's decision and is reversible, so it
 * says so and does not suggest re-registering - registering again would build a *new* account and leave
 * this player's statistics, streak and currency on the old one. An ordinary expiry is nobody's decision
 * and is fixed by signing in again, which is what settings offers.
 */
@Composable
private fun SessionEndedDialog(reason: SessionEndReason, onDismiss: () -> Unit, onOpenSettings: () -> Unit) {
	val removed = reason == SessionEndReason.REMOVED
	AppDialog(
		onDismissRequest = onDismiss,
		title = {
			Text(stringResource(if (removed) R.string.session_removed_title else R.string.session_ended_title))
		},
		text = {
			Text(stringResource(if (removed) R.string.session_removed_message else R.string.session_ended_message))
		},
		confirmButton = {
			AppTextButton(text = stringResource(R.string.action_open_settings), onClick = onOpenSettings)
		},
		dismissButton = {
			AppTextButton(text = stringResource(R.string.action_ok), onClick = onDismiss)
		}
	)
}

/**
 * How long an incoming match request stays popped (invite item 2). Long enough to read a name and a mode
 * and reach the buttons, short enough that it is not sitting on top of a timed puzzle - and nothing is lost
 * when it goes, since the invite stays on the players badge and on the requester's profile.
 */
private const val REQUEST_POPUP_MS = 6_000L

@Composable
private fun titleFor(route: String?): String = when (route) {
	Routes.HOME -> stringResource(R.string.app_name)
	Routes.GENERATOR -> stringResource(R.string.tab_generator)
	Routes.ENTER_CODE -> stringResource(R.string.tab_enter_code)
	Routes.SHOP -> stringResource(R.string.tab_shop)
	Routes.STATS -> stringResource(R.string.tab_stats)
	Routes.LEARN -> stringResource(R.string.learn_title)
	Routes.LEARN_EXAMPLE -> stringResource(R.string.learn_example_title)
	Routes.LEARN_BRIEF -> stringResource(R.string.learn_train_task_title)
	Routes.LEARN_SETTINGS -> stringResource(R.string.settings_open_learn)
	Routes.SETTINGS -> stringResource(R.string.tab_settings)
	Routes.ACCOUNT -> stringResource(R.string.settings_open_account)
	Routes.FRIENDS -> stringResource(R.string.tab_friends)
	Routes.PLAYER_DETAIL -> stringResource(R.string.players_detail_title)
	Routes.MULTIPLAYER -> stringResource(R.string.tab_multiplayer)
	Routes.MULTIPLAYER_HUB -> stringResource(R.string.tab_multiplayer)
	Routes.MULTIPLAYER_CREATE -> stringResource(R.string.multiplayer_create_game)
	Routes.MULTIPLAYER_JOIN -> stringResource(R.string.multiplayer_join_game)
	Routes.MULTIPLAYER_WAIT -> stringResource(R.string.matchwait_header)
	Routes.PLAY -> stringResource(R.string.tab_game)
	else -> stringResource(R.string.app_name)
}

@Composable
private fun AppNavHost(
	navController: NavHostController,
	appViewModel: AppViewModel,
	presenceViewModel: PresenceViewModel,
	gameTopBarActions: GameTopBarActions,
	matchStatus: MatchStatusHolder,
	modifier: Modifier
) {
	NavHost(navController = navController, startDestination = Routes.HOME, modifier = modifier) {
		composable(Routes.HOME) {
			HomeScreen(
				serverConfig = appViewModel.serverConfig,
				onOpenDaily = { navController.navigate(Routes.play(PlayMode.DAILY)) },
				onOpenGenerator = { navController.navigate(Routes.GENERATOR) },
				onOpenEnterCode = { navController.navigate(Routes.ENTER_CODE) },
				onOpenShop = { navController.navigate(Routes.SHOP) },
				onOpenStats = { navController.navigate(Routes.STATS) },
				// The hub, not a match: creating and joining are separate destinations now (multiplayer item 2).
				onOpenMultiplayer = { navController.navigate(Routes.MULTIPLAYER_HUB) },
				// Deliberately not gated on a configured server: the learn area is bundled and local.
				onOpenLearn = { navController.navigate(Routes.learn()) },
				onContinue = { navController.navigate(Routes.play(PlayMode.NORMAL)) }
			)
		}

		composable(
			route = Routes.PLAY,
			arguments = listOf(
				navArgument(Routes.ARG_MODE) { type = NavType.StringType },
				navArgument(Routes.ARG_SIZE) { type = NavType.StringType; nullable = true; defaultValue = null },
				navArgument(Routes.ARG_VARIANT) { type = NavType.StringType; nullable = true; defaultValue = null },
				navArgument(Routes.ARG_DIFFICULTY) { type = NavType.StringType; nullable = true; defaultValue = null },
				navArgument(Routes.ARG_CODE) { type = NavType.StringType; nullable = true; defaultValue = null }
			)
		) { entry ->
			val args = entry.arguments
			GameScreen(
				mode = PlayMode.fromArg(args?.getString(Routes.ARG_MODE)),
				request = PlayRequest.of(
					size = args?.getString(Routes.ARG_SIZE),
					variant = args?.getString(Routes.ARG_VARIANT),
					difficulty = args?.getString(Routes.ARG_DIFFICULTY),
					code = args?.getString(Routes.ARG_CODE)
				),
				// Game item 7: the summary screen's way out. popUpTo(HOME) rather than a plain navigate, so
				// the finished game is off the back stack instead of one Back press away.
				onBackToHome = { navController.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = true } } },
				// Summary item 10: pick the next puzzle rather than being handed one. popUpTo(HOME) drops the
				// finished game from the back stack, so Back from the generator goes home, not back into it.
				onNewPuzzle = { navController.navigate(Routes.GENERATOR) { popUpTo(Routes.HOME) } },
				topBarActions = gameTopBarActions
			)
		}

		composable(Routes.GENERATOR) {
			// popUpTo(HOME) so Back from a running puzzle returns home rather than to the picker that
			// started it - re-entering the generator would immediately regenerate a different puzzle.
			GeneratorScreen(onStart = { size, variant, difficulty ->
				navController.navigate(Routes.playGenerated(size, variant, difficulty)) {
					popUpTo(Routes.HOME)
				}
			})
		}

		composable(Routes.ENTER_CODE) {
			EnterCodeScreen(onStart = { code ->
				navController.navigate(Routes.playShareCode(code)) {
					popUpTo(Routes.HOME)
				}
			})
		}

		composable(Routes.SHOP) { ShopScreen() }
		composable(Routes.STATS) { StatsScreen() }
		composable(
			route = Routes.LEARN,
			arguments = listOf(navArgument(Routes.ARG_REFERENCE) { type = NavType.BoolType; defaultValue = false })
		) { entry ->
			// Reference mode travels on to the technique page: a list opened to look something up leads to
			// pages opened to look something up (game item 1 of 2.1.0).
			val reference = entry.arguments?.getBoolean(Routes.ARG_REFERENCE) ?: false
			LearnScreen(
				reference = reference,
				onOpenTechnique = { technique -> navController.navigate(Routes.learnTechnique(technique.name, reference)) }
			)
		}
		composable(
			route = Routes.LEARN_TECHNIQUE,
			arguments = listOf(
				navArgument(Routes.ARG_TECHNIQUE) { type = NavType.StringType },
				navArgument(Routes.ARG_REFERENCE) { type = NavType.BoolType; defaultValue = false }
			)
		) { entry ->
			val technique = entry.arguments?.getString(Routes.ARG_TECHNIQUE).orEmpty()
			LearnTechniqueScreen(
				reference = entry.arguments?.getBoolean(Routes.ARG_REFERENCE) ?: false,
				onStartTraining = { navController.navigate(Routes.learnLevels(technique)) },
				onOpenExample = { index -> navController.navigate(Routes.learnExample(technique, index)) }
			)
		}
		composable(
			route = Routes.LEARN_EXAMPLE,
			arguments = listOf(
				navArgument(Routes.ARG_TECHNIQUE) { type = NavType.StringType },
				navArgument(Routes.ARG_EXAMPLE) { type = NavType.StringType }
			)
		) {
			LearnExampleScreen()
		}
		composable(
			route = Routes.LEARN_LEVELS,
			arguments = listOf(navArgument(Routes.ARG_TECHNIQUE) { type = NavType.StringType })
		) { entry ->
			val technique = entry.arguments?.getString(Routes.ARG_TECHNIQUE).orEmpty()
			LearnLevelsScreen(
				// Learn item 8: the practice request travels in the route either way - a board is what is being
				// opened, and generating the position for it is how it opens.
				//
				// Which of the two destinations that is, is the overview's call: the brief unless the player has
				// switched it off for this level.
				onOpenExercise = { request ->
					navController.navigate(
						if (request.brief) {
							Routes.learnBrief(technique, request.level, request.subLevel, request.fresh)
						} else {
							Routes.learnTrain(technique, request.level, request.subLevel, request.fresh)
						}
					)
				}
			)
		}
		composable(
			route = Routes.LEARN_BRIEF,
			arguments = listOf(
				navArgument(Routes.ARG_TECHNIQUE) { type = NavType.StringType },
				navArgument(Routes.ARG_LEVEL) { type = NavType.StringType },
				navArgument(Routes.ARG_SUB_LEVEL) { type = NavType.StringType },
				navArgument(Routes.ARG_FRESH) { type = NavType.BoolType; defaultValue = false }
			)
		) { entry ->
			val args = entry.arguments
			val technique = args?.getString(Routes.ARG_TECHNIQUE).orEmpty()
			val level = args?.getString(Routes.ARG_LEVEL)?.toIntOrNull() ?: 1
			val subLevel = args?.getString(Routes.ARG_SUB_LEVEL)?.toIntOrNull() ?: 0
			val fresh = args?.getBoolean(Routes.ARG_FRESH) ?: false
			LearnBriefScreen(
				// The brief leaves the back stack as the board opens. It is read on the way in, so Back from the
				// exercise belongs to the level overview, and finishing one must not land on the briefing for the
				// exercise that was just played.
				onStart = {
					navController.navigate(Routes.learnTrain(technique, level, subLevel, fresh)) {
						popUpTo(Routes.LEARN_BRIEF) { inclusive = true }
					}
				}
			)
		}
		composable(
			route = Routes.LEARN_TRAIN,
			arguments = listOf(
				navArgument(Routes.ARG_TECHNIQUE) { type = NavType.StringType },
				navArgument(Routes.ARG_LEVEL) { type = NavType.StringType },
				navArgument(Routes.ARG_SUB_LEVEL) { type = NavType.StringType },
				navArgument(Routes.ARG_FRESH) { type = NavType.BoolType; defaultValue = false }
			)
		) {
			// Back to the levels screen rather than onwards to the next exercise: the levels screen is where
			// the player sees what the exercise just did to their progress.
			LearnTrainScreen(onFinished = { navController.popBackStack() })
		}
		composable(Routes.FRIENDS) {
			// Invite item 3: the waiting invitations come from the Activity-scoped presence view model, since
			// only one heartbeat runs and it is that one - a screen-scoped model would see nothing.
			PlayersScreen(
				onOpenPlayer = { playerId -> navController.navigate(Routes.playerDetail(playerId)) },
				invites = presenceViewModel.pendingRequests,
				onJoinInvite = { request ->
					presenceViewModel.acceptRequest(request)
					navController.navigate(Routes.multiplayerJoin(request.matchId, request.inviteToken))
				}
			)
		}

		composable(Routes.MULTIPLAYER_HUB) {
			MultiplayerHubScreen(
				onCreateGame = { navController.navigate(Routes.MULTIPLAYER_CREATE) },
				onJoinGame = { navController.navigate(Routes.MULTIPLAYER_JOIN) }
			)
		}

		composable(Routes.MULTIPLAYER_CREATE) {
			// popUpTo(HUB) so Back from the lobby leaves multiplayer rather than returning to a form that would
			// create a second match on top of the one already waiting.
			CreateMatchScreen(onMatchCreated = { created ->
				navController.navigate(Routes.multiplayerWait(created.matchId, created.inviteToken, created.mode, created.stake)) {
					popUpTo(Routes.MULTIPLAYER_HUB)
				}
			})
		}

		composable(Routes.MULTIPLAYER_JOIN) {
			JoinMatchScreen(onJoined = { match ->
				navController.navigate(Routes.multiplayerMatch(match.matchId, match.mode, match.stake)) {
					popUpTo(Routes.MULTIPLAYER_HUB) { inclusive = true }
				}
			})
		}

		composable(
			route = Routes.MULTIPLAYER_WAIT,
			arguments = listOf(
				navArgument(Routes.ARG_MATCH_ID) { type = NavType.StringType },
				navArgument(Routes.ARG_INVITE_TOKEN) { type = NavType.StringType; nullable = true; defaultValue = null },
				navArgument(Routes.ARG_MODE) { type = NavType.StringType; nullable = true; defaultValue = null },
				navArgument(Routes.ARG_STAKE) { type = NavType.StringType; nullable = true; defaultValue = null }
			)
		) { entry ->
			val args = entry.arguments
			val matchId = args?.getString(Routes.ARG_MATCH_ID).orEmpty()
			val mode = args?.getString(Routes.ARG_MODE) ?: "RACE"
			val stake = args?.getString(Routes.ARG_STAKE)?.toIntOrNull() ?: 0
			MatchWaitScreen(
				matchId = matchId,
				inviteToken = args?.getString(Routes.ARG_INVITE_TOKEN).orEmpty(),
				// Multiplayer item 4: the board is only ever reached once somebody has actually joined. The
				// lobby leaves the back stack with it - a cancelled or finished match must not be one Back
				// press away from a match id that no longer accepts anyone.
				onMatchStarted = {
					navController.navigate(Routes.multiplayerMatch(matchId, mode, stake)) {
						popUpTo(Routes.MULTIPLAYER_HUB) { inclusive = true }
					}
				},
				onCancelled = {
					navController.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = true } }
				}
			)
		}

		composable(
			route = Routes.PLAYER_DETAIL,
			arguments = listOf(navArgument(Routes.ARG_PLAYER_ID) { type = NavType.StringType })
		) {
			// Invite item 3: no invite here any more - it is on the players list, which is where somebody
			// looking for one actually goes.
			PlayerDetailScreen()
		}

		composable(
			route = Routes.MULTIPLAYER,
			arguments = listOf(
				navArgument(Routes.ARG_MATCH_ID) { type = NavType.StringType; nullable = true; defaultValue = null },
				navArgument(Routes.ARG_INVITE_TOKEN) { type = NavType.StringType; nullable = true; defaultValue = null },
				navArgument(Routes.ARG_MODE) { type = NavType.StringType; nullable = true; defaultValue = null },
				navArgument(Routes.ARG_STAKE) { type = NavType.StringType; nullable = true; defaultValue = null }
			)
		) { entry ->
			val args = entry.arguments
			MultiplayerScreen(
				config = appViewModel.serverConfig,
				matchStatus = matchStatus,
				onLeave = { navController.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = true } } },
				matchId = args?.getString(Routes.ARG_MATCH_ID),
				inviteToken = args?.getString(Routes.ARG_INVITE_TOKEN),
				mode = args?.getString(Routes.ARG_MODE),
				stake = args?.getString(Routes.ARG_STAKE)?.toIntOrNull() ?: 0
			)
		}

		composable(Routes.SETTINGS) {
			SettingsScreen(
				appViewModel = appViewModel,
				onOpenAccount = { navController.navigate(Routes.ACCOUNT) },
				onOpenLearnSettings = { navController.navigate(Routes.LEARN_SETTINGS) }
			)
		}

		composable(Routes.LEARN_SETTINGS) { LearnSettingsScreen() }

		composable(Routes.ACCOUNT) {
			AccountScreen(onServerStateChanged = appViewModel::refreshServerConfig)
		}
	}
}
