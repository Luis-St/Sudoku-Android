package net.luis.sudoku.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.luis.sudoku.ui.theme.Accent
import net.luis.sudoku.ui.theme.LocalAppShapes
import net.luis.sudoku.ui.theme.appFocusRing

/**
 * The app's bespoke controls, in the 2.5 design language: flat, tonal and pill shaped.
 *
 * Three button weights and nothing else, so a screen always says which action matters most:
 * - [GradientButton] is the **filled** button - the one thing to press. The name survives from the
 *   gradient era so the call sites did not all have to move; the fill is now one flat colour.
 * - [OutlinedActionButton] is the **tonal** button - a real button, but not the primary one.
 * - [AppTextButton] (in `AppControls.kt`) is the quiet one, for dialogs and inline actions.
 *
 * Every colour comes from the scheme or from the theme's accent slots, never from a literal, and nothing
 * here asks which theme is on.
 */

/** The minimum height of every button, which is also Material's minimum touch target. */
private val BUTTON_MIN_HEIGHT = 48.dp

private val ACTION_BUTTON_PADDING = PaddingValues(horizontal = 20.dp, vertical = 12.dp)

/**
 * The tonal button: a pressable pill on the container tone, for every action that is not the primary one.
 *
 * @param borderColor draws an outline in that colour. Only the board's tool row uses it, where a toggle that
 *   is off still has to read as a control next to one that is on
 */
@Composable
fun OutlinedActionButton(
	text: String,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	enabled: Boolean = true,
	icon: ImageVector? = null,
	iconPainter: Painter? = null,
	iconIsArtwork: Boolean = false,
	borderColor: Color? = null
) {
	val shapes = LocalAppShapes.current
	Button(
		onClick = onClick,
		modifier = modifier.heightIn(min = BUTTON_MIN_HEIGHT).appFocusRing(shapes.controlCorner),
		enabled = enabled,
		shape = RoundedCornerShape(shapes.controlCorner),
		colors = ButtonDefaults.buttonColors(
			containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
			contentColor = MaterialTheme.colorScheme.onSurface,
			disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
			disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
		),
		elevation = null,
		border = borderColor?.let {
			BorderStroke(shapes.borderWidth, it.copy(alpha = if (enabled) shapes.borderAlpha else shapes.disabledBorderAlpha))
		},
		contentPadding = ACTION_BUTTON_PADDING
	) {
		ButtonLabel(text, icon, iconPainter, iconIsArtwork)
	}
}

/** The tonal button with only a glyph - the training screen's step controls. */
@Composable
fun OutlinedIconActionButton(
	iconPainter: Painter,
	contentDescription: String?,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	enabled: Boolean = true
) {
	val shapes = LocalAppShapes.current
	IconButton(
		onClick = onClick,
		modifier = modifier.appFocusRing(shapes.controlCorner),
		enabled = enabled,
		shape = RoundedCornerShape(shapes.controlCorner),
		colors = IconButtonDefaults.iconButtonColors(
			containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
			contentColor = MaterialTheme.colorScheme.onSurface
		)
	) {
		Icon(painter = iconPainter, contentDescription = contentDescription, modifier = Modifier.size(20.dp))
	}
}

/**
 * A two-state control drawn as a button: filled while it is on, tonal while it is off. The board's pen and
 * pencil toggles, the co-op note sharing, the training screen's tools.
 */
@Composable
fun ToggleActionButton(
	text: String,
	selected: Boolean,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	accent: Accent? = null
) {
	if (selected) {
		GradientButton(text = text, onClick = onClick, accent = accent, modifier = modifier, fillWidth = false)
	} else {
		OutlinedActionButton(text = text, onClick = onClick, modifier = modifier)
	}
}

/** The fill and the ink a filled control wears for [accent], or the scheme's primary pair without one. */
@Composable
private fun filledColors(accent: Accent?): Pair<Color, Color> {
	if (accent == null) return MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
	val fill = accent.gradient().start
	// A slot carries no "on" colour of its own, so the ink is chosen against the fill: white on anything a
	// theme would put a label on, near-black on the rare light fill a classic gradient starts at.
	val ink = if (fill.luminance() > 0.45f) Color(0xFF1A1A1A) else Color.White
	return fill to ink
}

/**
 * The filled button: the one action on a screen that matters most.
 *
 * @param accent one of the theme's action slots, for a filled control whose colour is a statement (the pen
 *   and pencil toggles). Leave it out for an ordinary primary action, which takes the scheme's `primary`
 * @param fillWidth whether the button stretches to the width it is given; a toggle in a row keeps its size
 */
@Composable
fun GradientButton(
	text: String,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	enabled: Boolean = true,
	icon: ImageVector? = null,
	iconPainter: Painter? = null,
	iconIsArtwork: Boolean = false,
	accent: Accent? = null,
	fillWidth: Boolean = true
) {
	val shapes = LocalAppShapes.current
	val (fill, ink) = filledColors(accent)
	Button(
		onClick = onClick,
		enabled = enabled,
		shape = RoundedCornerShape(shapes.controlCorner),
		elevation = null,
		colors = ButtonDefaults.buttonColors(
			containerColor = fill,
			contentColor = ink,
			disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
			disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
		),
		contentPadding = ACTION_BUTTON_PADDING,
		modifier = modifier
			.heightIn(min = BUTTON_MIN_HEIGHT)
			.appFocusRing(shapes.controlCorner)
			.then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
	) {
		ButtonLabel(text, icon, iconPainter, iconIsArtwork)
	}
}

/** The filled button with only a glyph - the training screen's primary step. */
@Composable
fun GradientIconActionButton(
	icon: ImageVector,
	contentDescription: String?,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	accent: Accent? = null
) {
	val shapes = LocalAppShapes.current
	val (fill, ink) = filledColors(accent)
	IconButton(
		onClick = onClick,
		shape = RoundedCornerShape(shapes.controlCorner),
		colors = IconButtonDefaults.iconButtonColors(containerColor = fill, contentColor = ink),
		modifier = modifier.appFocusRing(shapes.controlCorner)
	) {
		Icon(imageVector = icon, contentDescription = contentDescription, modifier = Modifier.size(22.dp))
	}
}

/**
 * A picker that opens a menu: drawn as a field, with the current choice left-aligned and a chevron on the
 * right, so it reads as "a value you can change" rather than as an action.
 *
 * For two to four short options prefer [SegmentedPicker], which shows every choice at once.
 *
 * @param label an optional caption inside the field, above the value
 * @param accent ignored since the redesign: a picker is a field, and fields do not wear accent colours. Kept
 *   so the call sites did not all have to move
 * @param outlined ignored for the same reason
 */
@Composable
fun <T> DropdownTrigger(
	selectedLabel: String,
	options: List<T>,
	optionLabel: @Composable (T) -> String,
	onSelect: (T) -> Unit,
	modifier: Modifier = Modifier,
	accent: Accent? = null,
	outlined: Boolean = false,
	label: String? = null
) {
	var expanded by remember { mutableStateOf(false) }
	var widthPx by remember { mutableIntStateOf(0) }
	val density = LocalDensity.current
	val shapes = LocalAppShapes.current

	Box(modifier = modifier.fillMaxWidth().onSizeChanged { widthPx = it.width }) {
		Surface(
			onClick = { expanded = true },
			shape = RoundedCornerShape(shapes.fieldCorner),
			color = MaterialTheme.colorScheme.surfaceContainerHighest,
			contentColor = MaterialTheme.colorScheme.onSurface,
			modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).appFocusRing(shapes.fieldCorner)
		) {
			Row(
				modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
				verticalAlignment = Alignment.CenterVertically
			) {
				Column(modifier = Modifier.weight(1f)) {
					if (label != null) {
						Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
					}
					Text(selectedLabel, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
				}
				Icon(
					Icons.Filled.KeyboardArrowDown,
					contentDescription = null,
					tint = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}
		}
		DropdownMenu(
			expanded = expanded,
			onDismissRequest = { expanded = false },
			shape = RoundedCornerShape(shapes.fieldCorner),
			containerColor = dialogContainerColor(),
			border = popupBorder(),
			modifier = Modifier.width(with(density) { widthPx.toDp() })
		) {
			options.forEach { option ->
				val text = optionLabel(option)
				val isSelected = text == selectedLabel
				DropdownMenuItem(
					text = { Text(text, style = MaterialTheme.typography.bodyLarge) },
					trailingIcon = if (isSelected) {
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

/**
 * Every option of a short choice side by side in one pill track, the chosen one filled.
 *
 * The replacement for a dropdown wherever the options are few and short (light and dark, the board size,
 * a match mode): a dropdown hides the alternatives behind a tap, this shows them.
 */
@Composable
fun <T> SegmentedPicker(
	options: List<T>,
	selected: T,
	optionLabel: @Composable (T) -> String,
	onSelect: (T) -> Unit,
	modifier: Modifier = Modifier,
	enabled: Boolean = true
) {
	val shapes = LocalAppShapes.current
	val track = modifier
		.fillMaxWidth()
		.clip(RoundedCornerShape(shapes.controlCorner))
		.background(MaterialTheme.colorScheme.surfaceContainerHighest)
		.padding(4.dp)
	val segments: @Composable (Modifier) -> Unit = { segment ->
		options.forEach { option ->
			val isSelected = option == selected
			val corner = (shapes.controlCorner - 4.dp).coerceAtLeast(0.dp)
			Box(
				modifier = segment
					.heightIn(min = 40.dp)
					.clip(RoundedCornerShape(corner))
					.background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
					.semantics {
						this.selected = isSelected
						this.role = Role.Tab
					}
					.clickable(enabled = enabled) { onSelect(option) }
					.padding(horizontal = 4.dp, vertical = 8.dp),
				contentAlignment = Alignment.Center
			) {
				Text(
					text = optionLabel(option),
					style = MaterialTheme.typography.labelLarge,
					color = when {
						!enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
						isSelected -> MaterialTheme.colorScheme.onPrimary
						else -> MaterialTheme.colorScheme.onSurfaceVariant
					},
					textAlign = TextAlign.Center,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis
				)
			}
		}
	}
	// Side by side a segment is a third of the row, which a very large font does not fit into.
	if (isLargeFont()) {
		Column(modifier = track, verticalArrangement = Arrangement.spacedBy(4.dp)) { segments(Modifier.fillMaxWidth()) }
	} else {
		Row(modifier = track, horizontalArrangement = Arrangement.spacedBy(4.dp)) { segments(Modifier.weight(1f)) }
	}
}

/** Whether the system font is enlarged far enough that side-by-side text has to stack instead. */
@Composable
@ReadOnlyComposable
internal fun isLargeFont(): Boolean = LocalDensity.current.fontScale >= 1.5f

@Composable
private fun ButtonLabel(text: String, icon: ImageVector?, iconPainter: Painter?, iconIsArtwork: Boolean) {
	Row(verticalAlignment = Alignment.CenterVertically) {
		when {
			icon != null -> Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
			// Full-colour artwork goes through Image: Icon would paint it as a one-colour silhouette.
			iconPainter != null && iconIsArtwork ->
				Image(painter = iconPainter, contentDescription = null, modifier = Modifier.size(20.dp))
			iconPainter != null -> Icon(iconPainter, contentDescription = null, modifier = Modifier.size(18.dp))
		}
		if (icon != null || iconPainter != null) {
			Spacer(modifier = Modifier.width(8.dp))
		}
		Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
	}
}

/** A container's outline. Invisible on the generated themes, whose containers stand on tone alone. */
@Composable
@ReadOnlyComposable
fun containerBorder(): BorderStroke {
	val shapes = LocalAppShapes.current
	return BorderStroke(shapes.borderWidth, MaterialTheme.colorScheme.outline.copy(alpha = shapes.containerBorderAlpha))
}

/** [containerBorder], or nothing at all on a theme whose cards stand on tone alone. */
@Composable
@ReadOnlyComposable
fun cardBorder(): BorderStroke? = if (LocalAppShapes.current.containerBorderAlpha > 0f) containerBorder() else null

/** A popup's outline - see [containerBorder]. */
@Composable
@ReadOnlyComposable
fun popupBorder(): BorderStroke {
	val shapes = LocalAppShapes.current
	return BorderStroke(shapes.borderWidth, MaterialTheme.colorScheme.outline.copy(alpha = shapes.popupBorderAlpha))
}

/**
 * A titled group of content: the heading sits *above* the card as a small coloured overline, and the card
 * itself is one flat container tone with no outline and no shadow.
 */
@Composable
fun SectionCard(
	title: String?,
	modifier: Modifier = Modifier,
	content: @Composable () -> Unit
) {
	val shapes = LocalAppShapes.current
	Column(modifier = modifier.fillMaxWidth()) {
		if (title != null) {
			SectionHeader(title)
		}
		Surface(
			modifier = Modifier.fillMaxWidth(),
			shape = RoundedCornerShape(shapes.containerCorner),
			color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = shapes.containerAlpha),
			contentColor = MaterialTheme.colorScheme.onSurface,
			border = cardBorder()
		) {
			Column(modifier = Modifier.padding(16.dp)) {
				content()
			}
		}
	}
}

/** The small coloured heading above a group - a [SectionCard]'s, a [SettingsGroup]'s, a home section's. */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, trailing: (@Composable RowScope.() -> Unit)? = null) {
	Row(
		modifier = modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		Text(
			text = title,
			style = MaterialTheme.typography.titleSmall,
			color = MaterialTheme.colorScheme.primary,
			modifier = Modifier.weight(1f)
		)
		trailing?.invoke(this)
	}
}

/**
 * A group of list rows in one card - the settings screens' building block.
 *
 * The rows inside are [SettingsRow]s; they carry their own padding, so the card adds none and a row's
 * press ripple runs edge to edge.
 */
@Composable
fun SettingsGroup(
	title: String?,
	modifier: Modifier = Modifier,
	content: @Composable ColumnScope.() -> Unit
) {
	val shapes = LocalAppShapes.current
	Column(modifier = modifier.fillMaxWidth()) {
		if (title != null) SectionHeader(title)
		Surface(
			modifier = Modifier.fillMaxWidth(),
			shape = RoundedCornerShape(shapes.containerCorner),
			color = MaterialTheme.colorScheme.surfaceContainerLow,
			contentColor = MaterialTheme.colorScheme.onSurface,
			border = cardBorder()
		) {
			Column(modifier = Modifier.padding(vertical = 4.dp), content = content)
		}
	}
}

/**
 * One row of a [SettingsGroup]: an optional leading glyph in a tinted circle, a title, an optional
 * supporting line, and whatever sits at the end - a switch, a value, a chevron.
 *
 * @param onClick makes the whole row the touch target. A row with a switch passes the switch's own toggle,
 *   so tapping the label flips it too
 * @param stackWhenLarge moves [trailing] under the title at a very large font, for a worded value that would
 *   otherwise leave the title a column one syllable wide
 */
@Composable
fun SettingsRow(
	title: String,
	modifier: Modifier = Modifier,
	subtitle: String? = null,
	icon: ImageVector? = null,
	iconPainter: Painter? = null,
	onClick: (() -> Unit)? = null,
	enabled: Boolean = true,
	stackWhenLarge: Boolean = false,
	trailing: (@Composable () -> Unit)? = null
) {
	val stacked = stackWhenLarge && isLargeFont()
	val alpha = if (enabled) 1f else 0.38f
	Row(
		modifier = modifier
			.fillMaxWidth()
			.then(if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick) else Modifier)
			.heightIn(min = 56.dp)
			.padding(horizontal = 16.dp, vertical = 10.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		if (icon != null || iconPainter != null) {
			IconBadge(icon = icon, iconPainter = iconPainter, modifier = Modifier.padding(end = 14.dp))
		}
		Column(modifier = Modifier.weight(1f)) {
			Text(
				title,
				style = MaterialTheme.typography.bodyLarge,
				color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha)
			)
			if (subtitle != null) {
				Text(
					subtitle,
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha),
					modifier = Modifier.padding(top = 4.dp)
				)
			}
			if (stacked && trailing != null) {
				Box(modifier = Modifier.padding(top = 4.dp)) { trailing() }
			}
		}
		if (trailing != null && !stacked) {
			Box(modifier = Modifier.padding(start = 12.dp)) { trailing() }
		}
	}
}

/** The chevron at the end of a [SettingsRow] that leads to another screen. */
@Composable
fun RowChevron() {
	Icon(
		Icons.Filled.KeyboardArrowRight,
		contentDescription = null,
		tint = MaterialTheme.colorScheme.onSurfaceVariant
	)
}

/** A row's value at its end, in the supporting colour - "Follow system", "Tier 5". */
@Composable
fun RowValue(text: String) {
	Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
}

/** A glyph in a tinted circle: the leading mark of a settings row, a home tile, a list entry. */
@Composable
fun IconBadge(
	modifier: Modifier = Modifier,
	icon: ImageVector? = null,
	iconPainter: Painter? = null,
	container: Color = MaterialTheme.colorScheme.secondaryContainer,
	content: Color = MaterialTheme.colorScheme.onSecondaryContainer,
	size: Dp = 36.dp
) {
	Box(
		modifier = modifier.size(size).clip(CircleShape).background(container),
		contentAlignment = Alignment.Center
	) {
		CompositionLocalProvider(LocalContentColor provides content) {
			when {
				icon != null -> Icon(icon, contentDescription = null, modifier = Modifier.size(size * 0.55f))
				iconPainter != null -> Icon(iconPainter, contentDescription = null, modifier = Modifier.size(size * 0.55f))
			}
		}
	}
}

/**
 * A square-ish pressable tile with a glyph, a title and a line of detail - the home screen's grid.
 */
@Composable
fun ActionTile(
	title: String,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	subtitle: String? = null,
	icon: ImageVector? = null,
	iconPainter: Painter? = null,
	container: Color = MaterialTheme.colorScheme.surfaceContainerLow,
	badgeContainer: Color = MaterialTheme.colorScheme.secondaryContainer,
	badgeContent: Color = MaterialTheme.colorScheme.onSecondaryContainer
) {
	val shapes = LocalAppShapes.current
	Surface(
		onClick = onClick,
		shape = RoundedCornerShape(shapes.containerCorner),
		color = container,
		contentColor = MaterialTheme.colorScheme.onSurface,
		border = cardBorder(),
		modifier = modifier.appFocusRing(shapes.containerCorner)
	) {
		Column(modifier = Modifier.padding(16.dp).heightIn(min = 96.dp)) {
			IconBadge(icon = icon, iconPainter = iconPainter, container = badgeContainer, content = badgeContent, size = 40.dp)
			Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 14.dp))
			if (subtitle != null) {
				Text(
					subtitle,
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					modifier = Modifier.padding(top = 2.dp)
				)
			}
		}
	}
}

/**
 * The note that the server is not answering, in the one shape every screen that shows it uses: the
 * warning artwork and a line of supporting text.
 */
@Composable
fun ServerUnreachableNotice(text: String, modifier: Modifier = Modifier) {
	Row(
		modifier = modifier.fillMaxWidth().padding(vertical = 6.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		Image(
			painter = androidx.compose.ui.res.painterResource(net.luis.sudoku.R.drawable.ic_warning),
			contentDescription = null,
			modifier = Modifier.size(20.dp)
		)
		Text(
			text = text,
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			modifier = Modifier.padding(start = 8.dp)
		)
	}
}

/** A label, its value, and a bar showing how far along it is. */
@Composable
fun ProgressRow(
	label: String,
	value: String,
	fraction: Float,
	modifier: Modifier = Modifier
) {
	Column(modifier = modifier.fillMaxWidth().padding(vertical = 6.dp)) {
		Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
			Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
			Text(value, style = MaterialTheme.typography.labelLarge)
		}
		Box(
			modifier = Modifier
				.fillMaxWidth()
				.padding(top = 8.dp)
				.height(PROGRESS_BAR_HEIGHT)
				.clip(CircleShape)
				.background(MaterialTheme.colorScheme.surfaceContainerHighest)
		) {
			Box(
				modifier = Modifier
					.fillMaxWidth(fraction.coerceIn(0f, 1f))
					.fillMaxSize()
					.clip(CircleShape)
					.background(MaterialTheme.colorScheme.primary)
			)
		}
	}
}

/** What every popup is drawn on: one tone for dialogs, menus and the match request alike. */
@Composable
fun dialogContainerColor(): Color = MaterialTheme.colorScheme.surfaceContainerLow

/** An OK-only explanation popup. */
@Composable
fun InfoDialog(title: String, body: String, onDismiss: () -> Unit) {
	AppDialog(
		onDismissRequest = onDismiss,
		title = { Text(title) },
		text = { Text(body) },
		confirmButton = { AppTextButton(text = stringResourceOk(), onClick = onDismiss) }
	)
}

@Composable
private fun stringResourceOk(): String =
	androidx.compose.ui.res.stringResource(net.luis.sudoku.R.string.action_ok)

/**
 * Every option of a choice as a wrapping row of pills, the chosen one filled - the generator's and the match
 * setup's size, variant and difficulty pickers. For a longer list than [SegmentedPicker] holds, and still
 * shows every option at once where a dropdown would hide them.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun <T> ChoiceChips(
	options: List<T>,
	selected: T,
	optionLabel: @Composable (T) -> String,
	onSelect: (T) -> Unit,
	modifier: Modifier = Modifier,
	enabled: Boolean = true
) {
	val shapes = LocalAppShapes.current
	androidx.compose.foundation.layout.FlowRow(
		modifier = modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.spacedBy(8.dp)
	) {
		// No vertical spacing of its own: each 40dp pill already sits in a 48dp touch target, which is the gap.
		options.forEach { option ->
			val isSelected = option == selected
			Surface(
				onClick = { onSelect(option) },
				enabled = enabled,
				shape = RoundedCornerShape(shapes.chipCorner),
				color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
				contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
				modifier = Modifier
					.heightIn(min = 40.dp)
					.semantics { this.selected = isSelected }
					.appFocusRing(shapes.chipCorner)
			) {
				Row(
					modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
					verticalAlignment = Alignment.CenterVertically
				) {
					if (isSelected) {
						Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp).padding(end = 2.dp))
						Spacer(modifier = Modifier.width(4.dp))
					}
					Text(optionLabel(option), style = MaterialTheme.typography.labelLarge)
				}
			}
		}
	}
}
