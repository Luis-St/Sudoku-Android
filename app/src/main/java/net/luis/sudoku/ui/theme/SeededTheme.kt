package net.luis.sudoku.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Builds a whole [AppTheme] from a handful of seed colours, so a new look is one catalog line rather than
 * three hundred hand-picked hex values.
 *
 * The maths is the `sudoku-theme` palette generator ported to Kotlin: every seed becomes a tonal palette in
 * OKLab (hue and chroma from the seed, lightness from a CIE L* tone), gamut-mapped by pulling chroma in at
 * constant hue so a hue never drifts toward the nearest sRGB primary. Material's role-to-tone map then picks
 * every scheme role from those palettes, and the board, the inks, the action fills and the region tints are
 * read off the same palettes - which is what keeps a generated theme from being a scheme with somebody
 * else's board on it.
 *
 * @param primary the theme's identity colour - buttons, the selected tab, the selected cell
 * @param secondary the quiet companion; defaults to the primary hue turned 22 degrees with less chroma
 * @param tertiary the contrast accent - the same-digit mark and the pen ink; defaults to primary + 60 degrees
 * @param neutralChroma how much of the primary hue the page and the cards carry. `0.0` is a pure grey,
 *   which is what a monochrome look wants; the default is a faint tint of the primary
 */
fun seededTheme(
	id: String,
	displayName: String,
	primary: Long,
	secondary: Long? = null,
	tertiary: Long? = null,
	neutralChroma: Double = 0.012,
	shapes: AppShapes = ModernShapes
): AppTheme {
	val p = Seed.palette(primary, minChroma = 0.12, scale = 1.25)
	val s = secondary?.let { Seed.palette(it, minChroma = 0.05) } ?: Tonal(p.h + 22.0 * PI / 180.0, max(p.c * 0.45, 0.05))
	val t = tertiary?.let { Seed.palette(it, minChroma = 0.08) } ?: Tonal(p.h + PI / 3.0, max(p.c * 0.9, 0.09))
	val n = Tonal(p.h, neutralChroma)
	val nv = Tonal(p.h + 22.0 * PI / 180.0, if (neutralChroma == 0.0) 0.0 else neutralChroma * 2.2)

	val light = Scheme.light(p, s, t, n, nv)
	val dark = Scheme.dark(p, s, t, n, nv)

	return AppTheme(
		id = id,
		displayName = displayName,
		priceInRhubarb = 0,
		ownedByDefault = true,
		chromeLight = light.chrome,
		chromeDark = dark.chrome,
		boardLight = light.board,
		boardDark = dark.board,
		accents = AccentPalette(
			listOf(
				AccentGradient(p.c(40), p.c(32)),
				AccentGradient(t.c(35), t.c(28)),
				AccentGradient(s.c(40), s.c(32)),
				AccentGradient(n.c(30), n.c(22)),
				AccentGradient(p.c(28), p.c(22)),
				AccentGradient(t.c(26), t.c(20)),
				// The learn area's slot: the theme's contrast accent, so the learn screens have a colour of their
				// own that is still plainly this theme's.
				AccentGradient(t.c(42), t.c(34))
			)
		),
		regionTintsLight = regionTints(p.h, 92, 0.035),
		regionTintsDark = regionTints(p.h, 24, 0.03),
		shapes = shapes,
		inksLight = InkColors(
			enabled = true,
			pen = t.c(45),
			pencil = p.c(40),
			penAccent = FixedAccent(t.c(40), t.c(32)),
			pencilAccent = FixedAccent(p.c(40), p.c(32))
		),
		inksDark = InkColors(
			enabled = true,
			pen = t.c(78),
			pencil = p.c(80),
			penAccent = FixedAccent(t.c(40), t.c(32)),
			pencilAccent = FixedAccent(p.c(40), p.c(32))
		)
	)
}

/**
 * The shape language every generated theme shares: pill-shaped controls, soft cards, no shadow and no
 * hairline around a container - a card is told from the page by its tone alone.
 */
val ModernShapes = AppShapes(
	controlCorner = 24.dp,
	containerCorner = 22.dp,
	smallCorner = 6.dp,
	dialogCorner = 28.dp,
	fieldCorner = 16.dp,
	chipCorner = 12.dp,
	borderWidth = 1.dp,
	borderAlpha = 0.5f,
	disabledBorderAlpha = 0.2f,
	containerBorderAlpha = 0f,
	popupBorderAlpha = 0.3f,
	elevation = 0.dp,
	pressedElevation = 0.dp,
	containerAlpha = 1f
)

/** Sixteen region tints walking the colour wheel at one tone, so no region is louder than another. */
private fun regionTints(startHue: Double, tone: Int, chroma: Double): List<Color> {
	// Every other step of a 16-step wheel first, then the gaps: neighbouring regions on a chaos grid are
	// usually neighbouring indices, and this keeps those half a wheel apart rather than one step.
	val order = listOf(0, 8, 4, 12, 2, 10, 6, 14, 1, 9, 5, 13, 3, 11, 7, 15)
	return order.map { i -> Tonal(startHue + i * 2.0 * PI / 16.0, chroma).c(tone) }
}

/** A tonal palette: one OKLab hue at one chroma, read at any CIE L* tone. */
internal data class Tonal(val h: Double, val c: Double) {

	fun c(tone: Int): Color = Color(Seed.tone(this, tone.toDouble()))
}

private class Scheme(val chrome: ChromePalette, val board: BoardPalette) {

	companion object {

		fun light(p: Tonal, s: Tonal, t: Tonal, n: Tonal, nv: Tonal): Scheme {
			val primary = p.c(40)
			val onPrimary = if (Seed.contrast(primary, Color.White) >= 4.5) Color.White else p.c(10)
			val surfaces = SurfaceTones(
				dim = n.c(87),
				bright = n.c(98),
				containerLowest = n.c(100),
				containerLow = n.c(96),
				container = n.c(94),
				containerHigh = n.c(92),
				containerHighest = n.c(90)
			)
			val chrome = chromePalette(
				dark = false,
				primary = primary,
				onPrimary = onPrimary,
				primaryContainer = p.c(90),
				onPrimaryContainer = p.c(10),
				secondary = s.c(40),
				onSecondary = Color.White,
				secondaryContainer = s.c(90),
				onSecondaryContainer = s.c(10),
				tertiary = t.c(40),
				onTertiary = Color.White,
				tertiaryContainer = t.c(90),
				onTertiaryContainer = t.c(10),
				error = Color(0xFFBA1A1A),
				onError = Color.White,
				errorContainer = Color(0xFFFFDAD6),
				onErrorContainer = Color(0xFF410002),
				background = n.c(98),
				onBackground = n.c(10),
				surface = n.c(98),
				onSurface = n.c(10),
				surfaceVariant = nv.c(90),
				onSurfaceVariant = nv.c(30),
				surfaces = surfaces,
				outline = nv.c(50),
				outlineVariant = nv.c(80),
				inverseSurface = n.c(20),
				inverseOnSurface = n.c(95),
				inversePrimary = p.c(80),
				primaryFixed = FixedTones(p.c(90), p.c(80), p.c(10), p.c(30)),
				secondaryFixed = FixedTones(s.c(90), s.c(80), s.c(10), s.c(30)),
				tertiaryFixed = FixedTones(t.c(90), t.c(80), t.c(10), t.c(30)),
				gradientTop = n.c(98),
				gradientBottom = n.c(98),
				accentStart = primary,
				accentEnd = p.c(32)
			)
			val board = BoardPalette(
				gridLine = nv.c(82),
				regionLine = nv.c(30),
				given = n.c(10),
				penEntry = p.c(40),
				pencilMark = nv.c(40),
				error = Color(0xFFBA1A1A),
				selectedCell = p.c(86),
				peerHighlight = p.c(95),
				sameValuePen = t.c(45),
				sameValuePencil = t.c(45),
				conflict = Color(0xFFFFDAD6),
				hintCandidate = Color(0xFFF0B429),
				hintMarkMissing = Color(0xFF2E7D52),
				hintMarkWrong = Color(0xFFC4443E),
				summaryMistake = Color(0xFFFFDAD6),
				summaryMistakeInk = Color(0xFFBA1A1A),
				summaryHint = Color(0xFFFFE08A),
				tintHighlight = primary,
				diagram = DiagramFills(
					pattern = p.c(88),
					secondary = t.c(88),
					context = n.c(90),
					target = Color(0xFFC5E1A5)
				)
			)
			return Scheme(chrome, board)
		}

		fun dark(p: Tonal, s: Tonal, t: Tonal, n: Tonal, nv: Tonal): Scheme {
			// Large fills at tone 30 are where a saturated seed turns into a neon slab on a near-black page, so
			// the containers give up most of the chroma the accent itself keeps.
			val soft = p.copy(c = p.c * 0.5)
			val surfaces = SurfaceTones(
				dim = n.c(6),
				bright = n.c(24),
				containerLowest = n.c(4),
				containerLow = n.c(10),
				container = n.c(12),
				containerHigh = n.c(17),
				containerHighest = n.c(22)
			)
			val chrome = chromePalette(
				dark = true,
				primary = p.c(80),
				onPrimary = p.c(20),
				primaryContainer = soft.c(30),
				onPrimaryContainer = p.c(90),
				secondary = s.c(80),
				onSecondary = s.c(20),
				secondaryContainer = s.c(30),
				onSecondaryContainer = s.c(90),
				tertiary = t.c(80),
				onTertiary = t.c(20),
				tertiaryContainer = t.c(30),
				onTertiaryContainer = t.c(90),
				error = Color(0xFFFFB4AB),
				onError = Color(0xFF690005),
				errorContainer = Color(0xFF93000A),
				onErrorContainer = Color(0xFFFFDAD6),
				background = n.c(6),
				onBackground = n.c(90),
				surface = n.c(6),
				onSurface = n.c(90),
				surfaceVariant = nv.c(30),
				onSurfaceVariant = nv.c(80),
				surfaces = surfaces,
				outline = nv.c(60),
				outlineVariant = nv.c(30),
				inverseSurface = n.c(90),
				inverseOnSurface = n.c(20),
				inversePrimary = p.c(40),
				primaryFixed = FixedTones(p.c(90), p.c(80), p.c(10), p.c(30)),
				secondaryFixed = FixedTones(s.c(90), s.c(80), s.c(10), s.c(30)),
				tertiaryFixed = FixedTones(t.c(90), t.c(80), t.c(10), t.c(30)),
				gradientTop = n.c(6),
				gradientBottom = n.c(6),
				accentStart = p.c(40),
				accentEnd = p.c(32)
			)
			val board = BoardPalette(
				gridLine = nv.c(28),
				regionLine = nv.c(75),
				given = n.c(92),
				penEntry = p.c(80),
				pencilMark = nv.c(70),
				error = Color(0xFFFFB4AB),
				selectedCell = soft.c(30),
				peerHighlight = p.copy(c = p.c * 0.3).c(17),
				sameValuePen = t.c(78),
				sameValuePencil = t.c(78),
				conflict = Color(0xFF93000A),
				hintCandidate = Color(0xFF7A5B00),
				hintMarkMissing = Color(0xFF7FD3A3),
				hintMarkWrong = Color(0xFFEFA19B),
				summaryMistake = Color(0xFFFFDAD6),
				summaryMistakeInk = Color(0xFFBA1A1A),
				summaryHint = Color(0xFF5C4A00),
				tintHighlight = p.c(80),
				diagram = DiagramFills(
					pattern = soft.c(30),
					secondary = t.c(30),
					context = n.c(22),
					target = Color(0xFF2F5A2A)
				)
			)
			return Scheme(chrome, board)
		}
	}
}

/** The colour maths, kept apart from the role map above. */
internal object Seed {

	fun palette(argb: Long, minChroma: Double, scale: Double = 1.0): Tonal {
		val (_, a, b) = toOklab(argb)
		return Tonal(atan2(b, a), max(sqrt(a * a + b * b) * scale, minChroma))
	}

	/** One tone of a palette, as packed ARGB. CIE L* in, gamut-mapped at constant hue. */
	fun tone(pal: Tonal, t: Double): Long {
		val y = if (t > 8) ((t + 16) / 116).pow(3) else t / 903.3
		val l = cbrt(y)
		// Chroma tapers toward black and white, where sRGB has none to give anyway.
		val want = pal.c * (1 - abs(2 * l - 1).pow(2) * 0.30)
		fun at(x: Double) = doubleArrayOf(l, cos(pal.h) * x, sin(pal.h) * x)
		var realised = want
		if (!inGamut(at(want))) {
			var lo = 0.0
			var hi = want
			repeat(24) {
				val mid = (lo + hi) / 2
				if (inGamut(at(mid))) lo = mid else hi = mid
			}
			realised = lo
		}
		return fromOklab(at(realised))
	}

	fun contrast(a: Color, b: Color): Double {
		val x = luminance(a)
		val y = luminance(b)
		return (max(x, y) + 0.05) / (min(x, y) + 0.05)
	}

	private fun luminance(c: Color): Double =
		0.2126 * lin(c.red.toDouble()) + 0.7152 * lin(c.green.toDouble()) + 0.0722 * lin(c.blue.toDouble())

	private fun lin(c: Double) = if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

	private fun unlin(c: Double) = if (c <= 0.0031308) c * 12.92 else 1.055 * c.pow(1 / 2.4) - 0.055

	private fun toOklab(argb: Long): DoubleArray {
		val r = lin(((argb shr 16) and 0xFF) / 255.0)
		val g = lin(((argb shr 8) and 0xFF) / 255.0)
		val b = lin((argb and 0xFF) / 255.0)
		val l = cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
		val m = cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
		val s = cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)
		return doubleArrayOf(
			0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
			1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
			0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s
		)
	}

	private fun rgbOf(lab: DoubleArray): DoubleArray {
		val l = (lab[0] + 0.3963377774 * lab[1] + 0.2158037573 * lab[2]).pow(3)
		val m = (lab[0] - 0.1055613458 * lab[1] - 0.0638541728 * lab[2]).pow(3)
		val s = (lab[0] - 0.0894841775 * lab[1] - 1.2914855480 * lab[2]).pow(3)
		return doubleArrayOf(
			4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
			-1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
			-0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s
		)
	}

	private fun inGamut(lab: DoubleArray) = rgbOf(lab).all { it >= -0.001 && it <= 1.001 }

	private fun fromOklab(lab: DoubleArray): Long {
		val rgb = rgbOf(lab).map { (min(1.0, max(0.0, unlin(it))) * 255).roundToInt().toLong() }
		return (0xFFL shl 24) or (rgb[0] shl 16) or (rgb[1] shl 8) or rgb[2]
	}
}
