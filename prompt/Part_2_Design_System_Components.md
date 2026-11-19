# Hisaab Do Bhai — Spec v5.1 — Part 2 of 8: Design System "Clay Noor", Components and Motion

**Sections in this file:** §5 and 6 · **Use it for:** Phase 2 (design foundation) · **Platform:** native Android (Kotlin, Jetpack Compose, Material 3, Room, WorkManager, Glance), 100 % offline · **Primary device:** Infinix 6.78" AMOLED 1080×2436 (20:9, centred punch-hole) · **Tablet:** future, so every layout is adaptive.

**Rules digest (full text: Part 1 §0 — these never change):** one phase per response; inspect the real repo before editing and use its real package; output COMPLETE files; never invent APIs (substitute the nearest stable one and note it in `brain.md`, keep the feature); no stubs, no dead buttons, no fake data; money is `Long` paisa; multi-record writes in one `withTransaction`; no INTERNET permission, no analytics/cloud/SMS/location; never destroy user data (no destructive migration); all text in `strings.xml`; build after every file group and never claim a build/test passed unless you saw it pass. Priority when rules conflict: correct accounting → preserve data → privacy → working features → accessibility → polish → extras.

**Where things live (section numbers are kept from the single-file spec, so cross-references like "§12.6" point to the file below):**

| Part | File | Sections | Used in phase |
|---|---|---|---|
| 1 | `Part_1_Rules_Diagnosis_Decisions.md` | §0–4 rules, state, diagnosis, decisions, devices | 0 |
| 2 | `Part_2_Design_System_Components.md` | §5–6 design tokens, components, motion | 2 |
| 3 | `Part_3_Navigation_Screens_Performance.md` | §7–11 navigation, screens, icons, performance, accessibility | 2, 4, 5, 8 |
| 4 | `Part_4_Namaz_Module.md` | §12 prayer times + mosques | 3 |
| 5 | `Part_5_Widgets_and_Data_Layer.md` | §13–14 widgets, database v6 | 1, 6 |
| 6 | `Part_6_Finance_Hardening_and_Build.md` | §15–16 finance fixes, manifest, build | 1, 5, 6, 7, 9 |
| 7 | `Part_7_Improvement_Pack.md` | §21 new features | 10a, 10b |
| 8 | `Part_8_Tests_Phases_Prompts.md` | §17–20, appendices | every gate |

**Paste this into Google AI Studio for this part** (after the one-time master prompt in Part 8 §19.1):
```
Read Part_2_Design_System_Components.md (attached/in the project) completely. Read Part 2 (sections 5 and 6) and section 9 of Part 3 for icons. Do Phase 2: tokens, theme (light/dark/AMOLED), typography, window-class helper, component library, haptics, motion; re-skin existing screens WITHOUT moving layouts. Output complete files and add the contrast test. Follow the rules digest at its top. Work one phase per response, finish it fully (compiles, tests pass, brain.md updated) before stopping, and quote real command output. If you run out of room, stop at a file boundary and tell me to say "continue Phase N".
```

---

## 5. Design System v5 — "Clay Noor"

**Concept:** warm sand paper, deep emerald ink, saffron-gold highlights, terracotta for spending. Surfaces feel like soft clay: gentle vertical tone, a light top-left rim, a soft bottom shadow — **not** hairline-bordered boxes. Calm, trustworthy, a little cultural (a mosque/crescent motif appears only in the prayer module and the empty-state art), never kitschy.

### 5.1 Color tokens (`app/src/main/java/com/example/ui/theme/HisaabColors.kt`)

```kotlin
package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class HisaabColors(
    val canvas: Color, val surface: Color, val surfaceRaised: Color, val surfaceSunken: Color,
    val ink: Color, val inkSecondary: Color, val outline: Color, val outlineStrong: Color,
    val primary: Color, val onPrimary: Color, val primaryContainer: Color, val onPrimaryContainer: Color,
    val accent: Color, val onAccent: Color, val accentContainer: Color,
    val income: Color, val expense: Color, val transfer: Color, val debt: Color,
    val committee: Color, val charity: Color, val prayer: Color,
    val warning: Color, val error: Color, val success: Color,
    val heroTop: Color, val heroBottom: Color, val onHero: Color, val onHeroSecondary: Color,
    val isDark: Boolean
)

val HisaabLight = HisaabColors(
    canvas = Color(0xFFF3ECDF), surface = Color(0xFFFAF6EC), surfaceRaised = Color(0xFFFFFDF7), surfaceSunken = Color(0xFFE9DFCC),
    ink = Color(0xFF26201A), inkSecondary = Color(0xFF625748), outline = Color(0xFFD9CCB6), outlineStrong = Color(0xFFB9A98C),
    primary = Color(0xFF1F6B4F), onPrimary = Color(0xFFFFFFFF), primaryContainer = Color(0xFFD3EADB), onPrimaryContainer = Color(0xFF0D3526),
    accent = Color(0xFFD9A02B), onAccent = Color(0xFF2A1E00), accentContainer = Color(0xFFF6E3B0),
    income = Color(0xFF2B7A56), expense = Color(0xFFB4492B), transfer = Color(0xFF3F5F8A), debt = Color(0xFF8A5F16),
    committee = Color(0xFF6A4C93), charity = Color(0xFFA8476B), prayer = Color(0xFF1B6A73),
    warning = Color(0xFF8F5B00), error = Color(0xFFB3261E), success = Color(0xFF2B7A56),
    heroTop = Color(0xFF1F6B4F), heroBottom = Color(0xFF134733), onHero = Color(0xFFFFFFFF), onHeroSecondary = Color(0xFFD7EBDF),
    isDark = false
)

val HisaabDark = HisaabColors(
    canvas = Color(0xFF14110E), surface = Color(0xFF1D1914), surfaceRaised = Color(0xFF27221B), surfaceSunken = Color(0xFF0E0C0A),
    ink = Color(0xFFF2EBDD), inkSecondary = Color(0xFFBDB1A0), outline = Color(0xFF3A332A), outlineStrong = Color(0xFF5A4F41),
    primary = Color(0xFF7FD1A8), onPrimary = Color(0xFF06281B), primaryContainer = Color(0xFF1B4A38), onPrimaryContainer = Color(0xFFCFEFDD),
    accent = Color(0xFFE8B84A), onAccent = Color(0xFF2A1E00), accentContainer = Color(0xFF4A3A10),
    income = Color(0xFF6FD3A0), expense = Color(0xFFF0907A), transfer = Color(0xFF8FB1E3), debt = Color(0xFFE3B866),
    committee = Color(0xFFC4A8EE), charity = Color(0xFFEE9DBA), prayer = Color(0xFF7CCBD6),
    warning = Color(0xFFF2B65A), error = Color(0xFFF2B8B5), success = Color(0xFF6FD3A0),
    heroTop = Color(0xFF1F5A44), heroBottom = Color(0xFF123B2D), onHero = Color(0xFFF4F1E8), onHeroSecondary = Color(0xFFC9D8CF),
    isDark = true
)

/** True black for AMOLED. Same semantic colors as HisaabDark; only the neutral layers change. */
val HisaabAmoled = HisaabDark.copy(
    canvas = Color(0xFF000000), surface = Color(0xFF0D0C0A), surfaceRaised = Color(0xFF171512), surfaceSunken = Color(0xFF000000),
    outline = Color(0xFF2B261F), heroTop = Color(0xFF17402F), heroBottom = Color(0xFF0A1F17)
)

val LocalHisaabColors = staticCompositionLocalOf { HisaabLight }

fun HisaabColors.toMaterial(): ColorScheme =
    if (isDark) darkColorScheme(
        primary = primary, onPrimary = onPrimary, primaryContainer = primaryContainer, onPrimaryContainer = onPrimaryContainer,
        secondary = accent, onSecondary = onAccent, secondaryContainer = accentContainer, onSecondaryContainer = ink,
        background = canvas, onBackground = ink, surface = surface, onSurface = ink,
        surfaceVariant = surfaceSunken, onSurfaceVariant = inkSecondary,
        outline = outlineStrong, outlineVariant = outline, error = error, onError = Color(0xFF3B0A07)
    ) else lightColorScheme(
        primary = primary, onPrimary = onPrimary, primaryContainer = primaryContainer, onPrimaryContainer = onPrimaryContainer,
        secondary = accent, onSecondary = onAccent, secondaryContainer = accentContainer, onSecondaryContainer = ink,
        background = canvas, onBackground = ink, surface = surface, onSurface = ink,
        surfaceVariant = surfaceSunken, onSurfaceVariant = inkSecondary,
        outline = outlineStrong, outlineVariant = outline, error = error, onError = Color.White
    )

/** Convenience accessor: HisaabTheme.colors.income */
object HisaabTheme { val colors: HisaabColors @androidx.compose.runtime.Composable get() = LocalHisaabColors.current }
```

> **Naming note:** this file defines `object HisaabTheme` for token access. Name the theme *composable* `HisaabAppTheme` (below) so the two never collide. Update existing call sites accordingly.

**Rules:** no `Color(0x…)` outside `ui/theme/`. Never use `accent` as a text color on `canvas`/`surface` (it is a *fill* with `onAccent` text). Lime (`#EEF773`) is retired. Money colors are always paired with a sign, a label and/or an icon (never color alone).

### 5.2 Theme composable (`HisaabAppTheme.kt`)

```kotlin
package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Composable
fun HisaabAppTheme(
    mode: ThemeMode = ThemeMode.SYSTEM,
    amoled: Boolean = true,
    useWallpaperColors: Boolean = false,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val dark = when (mode) { ThemeMode.SYSTEM -> isSystemInDarkTheme(); ThemeMode.LIGHT -> false; ThemeMode.DARK -> true }
    val tokens = when { !dark -> HisaabLight; amoled -> HisaabAmoled; else -> HisaabDark }
    val context = LocalContext.current
    val scheme = if (useWallpaperColors && Build.VERSION.SDK_INT >= 31) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else tokens.toMaterial()

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as android.app.Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    CompositionLocalProvider(
        LocalHisaabColors provides tokens,
        LocalReduceMotion provides reduceMotion
    ) {
        MaterialTheme(colorScheme = scheme, typography = HisaabTypography, shapes = HisaabShapes, content = content)
    }
}
```
`MainActivity` must call `enableEdgeToEdge()` before `setContent`, and **the status-bar band always shows the canvas color** (no gradient behind the camera cut-out).

### 5.3 Spacing, radii, elevation, motion tokens (`HisaabDimens.kt`)

```kotlin
package com.example.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.dp

object Space { val xs = 4.dp; val s = 8.dp; val m = 12.dp; val l = 16.dp; val xl = 24.dp; val xxl = 32.dp; val xxxl = 48.dp }
object Radius { val s = 12.dp; val m = 16.dp; val l = 20.dp; val xl = 28.dp; val pill = 999.dp }
object Elev { val card = 3.dp; val raised = 6.dp; val sheet = 12.dp }
object Sizes {
    val minTouch = 48.dp; val fab = 64.dp; val navBar = 72.dp; val topBar = 56.dp
    val maxFormWidth = 640.dp; val maxContentWidth = 1200.dp; val maxDialogWidth = 560.dp
}
val HisaabShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp), extraLarge = RoundedCornerShape(28.dp)
)
object Motion {
    const val FAST = 120; const val NORMAL = 220; const val SLOW = 360
    val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val Standard = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
    fun <T> pressSpring() = spring<T>(dampingRatio = 0.6f, stiffness = 900f)
    fun <T> settleSpring() = spring<T>(dampingRatio = 0.8f, stiffness = 380f)
}
val LocalReduceMotion = compositionLocalOf { false }

/** Horizontal screen padding by window class. Never less than 16.dp (rounded display corners). */
fun screenPadding(cls: WindowClass) = when (cls) { WindowClass.Compact -> 16.dp; WindowClass.Medium -> 24.dp; WindowClass.Expanded -> 32.dp }
```

### 5.4 Typography (`HisaabType.kt`) — numbers align, titles breathe

```kotlin
package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

private val Base = FontFamily.Default          // system font: offline, supports Urdu fallback
private const val TNUM = "tnum"               // tabular figures so amounts align

val HisaabTypography = Typography(
    displayLarge = TextStyle(fontFamily = Base, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 52.sp, letterSpacing = (-0.02).em, fontFeatureSettings = TNUM),
    displayMedium = TextStyle(fontFamily = Base, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 42.sp, letterSpacing = (-0.01).em, fontFeatureSettings = TNUM),
    headlineMedium = TextStyle(fontFamily = Base, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 34.sp),
    headlineSmall = TextStyle(fontFamily = Base, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = Base, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = Base, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.01.em),
    titleSmall = TextStyle(fontFamily = Base, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = Base, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Base, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = Base, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = Base, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.01.em),
    labelMedium = TextStyle(fontFamily = Base, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.02.em),
    labelSmall = TextStyle(fontFamily = Base, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.02.em)
)

/** Amount styles — always tabular. Use these for every money figure. */
object AmountStyle {
    val hero = TextStyle(fontWeight = FontWeight.Bold, fontSize = 40.sp, lineHeight = 48.sp, letterSpacing = (-0.02).em, fontFeatureSettings = TNUM)
    val large = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 32.sp, fontFeatureSettings = TNUM)
    val row = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp, fontFeatureSettings = TNUM)
    val small = TextStyle(fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp, fontFeatureSettings = TNUM)
}
```
Rules: never fix text heights; every `Text` that can overflow sets `maxLines` + `overflow = Ellipsis` *or* wraps; support font scale 200%. Urdu text uses the same styles with `lineHeight` ×1.2 (Nastaliq needs room) — apply via `LocalLayoutDirection`/locale check helper `urduAdjusted()`.

### 5.5 Window class helper (`WindowClass.kt`)

```kotlin
package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

enum class WindowClass { Compact, Medium, Expanded }

@Composable
fun rememberWindowClass(): WindowClass {
    val w = LocalConfiguration.current.screenWidthDp
    return when { w < 600 -> WindowClass.Compact; w < 840 -> WindowClass.Medium; else -> WindowClass.Expanded }
}
@Composable
fun isShortHeight(): Boolean = LocalConfiguration.current.screenHeightDp < 480
```
(If the project already depends on `androidx.compose.material3:material3-window-size-class`, you may use `calculateWindowSizeClass` instead — same breakpoints.)


---

## 6. Component Library and Motion System (all local, no servers)

All files live in `app/src/main/java/com/example/ui/components/` unless noted. Build these **before** redesigning screens, then migrate screens to them. Every existing ad-hoc card/button/dialog is replaced by these.

### 6.1 Haptics (`HisaabHaptics.kt`)

```kotlin
package com.example.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

class HisaabHaptics(private val view: View, private val enabled: () -> Boolean) {
    fun tick() { if (enabled()) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
    fun confirm() {
        if (!enabled()) return
        view.performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.CONTEXT_CLICK)
    }
    fun reject() {
        if (!enabled()) return
        view.performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS)
    }
}

val LocalHaptics = compositionLocalOf<HisaabHaptics?> { null }

/** Provide once in MainActivity's setContent; `enabled` reads the Settings → Haptics switch. */
@Composable
fun rememberHaptics(enabled: () -> Boolean): HisaabHaptics {
    val view = LocalView.current
    return remember(view) { HisaabHaptics(view, enabled) }
}
```
Haptic map: keypad digit = `tick`, successful save/confirm = `confirm`, validation error = `reject`. Settings has a "Haptic feedback" switch (default ON). **No sounds.**

### 6.2 Clay surface modifier and card (`ClaySurface.kt`)

```kotlin
package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import com.example.ui.theme.*

/** Soft clay look: tonal fill + light top-left rim + soft bottom shadow. Use on TOP-LEVEL cards only (D-16). */
@Composable
fun Modifier.clay(
    shape: Shape = RoundedCornerShape(Radius.l),
    elevation: Dp = Elev.card,
    color: Color = HisaabTheme.colors.surfaceRaised,
    rim: Boolean = true
): Modifier {
    val dark = HisaabTheme.colors.isDark
    val rimBrush = remember(dark) {
        Brush.linearGradient(listOf(
            Color.White.copy(alpha = if (dark) 0.10f else 0.85f),
            Color.Transparent,
            Color.Black.copy(alpha = if (dark) 0.35f else 0.06f)
        ))
    }
    return this
        .shadow(elevation, shape, clip = false, ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.22f))
        .clip(shape)
        .background(color)
        .then(if (rim) Modifier.border(1.dp, rimBrush, shape) else Modifier)   // import androidx.compose.ui.unit.dp
}

/** Tonal flat surface for list rows (no shadow). */
@Composable
fun Modifier.flatSurface(shape: Shape = RoundedCornerShape(Radius.m), color: Color = HisaabTheme.colors.surface): Modifier =
    this.clip(shape).background(color)

@Composable
fun rememberPressScale(source: InteractionSource, pressedScale: Float = 0.97f): State<Float> {
    val pressed by source.collectIsPressedAsState()
    val reduce = LocalReduceMotion.current
    return animateFloatAsState(if (pressed && !reduce) pressedScale else 1f, Motion.pressSpring(), label = "pressScale")
}

@Composable
fun ClayCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = HisaabTheme.colors.surfaceRaised,
    elevation: Dp = Elev.card,
    contentPadding: PaddingValues = PaddingValues(Space.l),
    content: @Composable ColumnScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val scale by rememberPressScale(interaction)
    val haptics = LocalHaptics.current
    val shape = RoundedCornerShape(Radius.l)
    Column(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }          // draw-phase only: no recomposition
            .clay(shape, elevation, color)
            .then(if (onClick != null) Modifier.clickable(interactionSource = interaction, indication = LocalIndication.current) { haptics?.tick(); onClick() } else Modifier)
            .padding(contentPadding),
        content = content
    )
}
```
### 6.3 Buttons (`ClayButton.kt`)

Spec (implement with `Surface`/`Box` + `clickable` + `rememberPressScale`, min height **52.dp** primary, **48.dp** secondary):

| Variant | Container | Content | Use |
|---|---|---|---|
| `Primary` | `primary` | `onPrimary` | Save / Confirm |
| `Tonal` | `primaryContainer` | `onPrimaryContainer` | Secondary actions |
| `Quiet` | transparent + 1.dp `outline` | `ink` | Cancel / low emphasis |
| `Danger` | `error` (light) / `errorContainer` | white / dark | Delete / Reverse (always behind a confirm) |
| `Accent` | `accent` | `onAccent` | Prayer / highlights only |

Rules: full-pill shape (`Radius.pill`); `loading: Boolean` shows a 20.dp `CircularProgressIndicator(strokeWidth=2.dp)` **and disables the button** (prevents double submit); `enabled=false` shows 38% alpha and, where the reason is not obvious, a helper text under the button; label always visible (no icon-only primary buttons); `haptics.confirm()` on success path is called by the ViewModel result handler, not on tap.

### 6.4 Animated amount (`AnimatedAmountText.kt`)

```kotlin
package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import com.example.ui.theme.*

/** Counts from the previous value to the new one. Display-only animation: the final frame is the exact Long. */
@Composable
fun AnimatedAmountText(
    paisa: Long,
    hidden: Boolean,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    format: (Long) -> String                       // pass { PkrFormatter.format(it) } (adapt to the real signature)
) {
    if (hidden) { Text("₨ ••••••", style = style, color = color, modifier = modifier); return }
    val reduce = LocalReduceMotion.current
    var shown by remember { mutableLongStateOf(paisa) }
    LaunchedEffect(paisa) {
        if (reduce || shown == paisa) { shown = paisa; return@LaunchedEffect }
        val start = shown
        Animatable(0f).animateTo(1f, tween(Motion.SLOW, easing = Motion.Emphasized)) {
            shown = start + ((paisa - start).toDouble() * value).toLong()
        }
        shown = paisa
    }
    Text(format(shown), style = style, color = color, modifier = modifier, maxLines = 1)
}
```
Use `AnimatedAmountText` for: Home hero balance, month income/expense, account balances, Karz outstanding, Kameti recorded total. Plain `Text` for list rows.

### 6.5 Shimmer, stagger, success check (`Motion.kt` in `ui/components/`)

```kotlin
package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*
import kotlinx.coroutines.delay

/** Loading placeholder. Only call while actually loading (an idle infinite animation wastes battery). */
@Composable
fun Modifier.shimmer(): Modifier {
    val c = HisaabTheme.colors
    if (LocalReduceMotion.current) return this.background(c.surfaceSunken, RoundedCornerShape(Radius.s))
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1200, easing = LinearEasing)), label = "x")
    val base = c.surfaceSunken; val hi = c.surface
    return this.drawBehind {
        val w = size.width
        val startX = -w + 2f * w * x
        drawRect(Brush.linearGradient(listOf(base, hi, base), Offset(startX, 0f), Offset(startX + w, 0f)))
    }
}

class EntranceTracker { val played = mutableSetOf<Int>() }

/** Fade + rise on first appearance. Pass one EntranceTracker per screen (remember{}) so scrolling doesn't replay it. */
@Composable
fun Modifier.staggeredEntrance(index: Int, tracker: EntranceTracker): Modifier {
    if (LocalReduceMotion.current || tracker.played.contains(index)) return this
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index.coerceAtMost(8) * 40L)
        p.animateTo(1f, tween(Motion.NORMAL, easing = Motion.Emphasized))
        tracker.played.add(index)
    }
    return this.graphicsLayer { alpha = p.value; translationY = (1f - p.value) * 24.dp.toPx() }
}

@Composable
fun SuccessCheck(modifier: Modifier = Modifier.size(64.dp), color: Color = HisaabTheme.colors.success) {
    val p = remember { Animatable(0f) }
    val reduce = LocalReduceMotion.current
    LaunchedEffect(Unit) { if (reduce) p.snapTo(1f) else p.animateTo(1f, tween(450, easing = Motion.Emphasized)) }
    Canvas(modifier) {
        drawCircle(color.copy(alpha = 0.15f * p.value))
        val path = Path().apply {
            moveTo(size.width * 0.28f, size.height * 0.52f)
            lineTo(size.width * 0.44f, size.height * 0.67f)
            lineTo(size.width * 0.74f, size.height * 0.36f)
        }
        val measure = PathMeasure().apply { setPath(path, false) }
        val seg = Path()
        measure.getSegment(0f, measure.length * p.value, seg, true)
        drawPath(seg, color, style = Stroke(width = size.minDimension * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
```

### 6.6 Reduced motion (`ReducedMotion.kt`)
`MainActivity` computes `reduceMotion = (Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f) || settings.reduceMotion` and passes it to `HisaabAppTheme`. Every animation in §6 and §7 already checks `LocalReduceMotion`.

### 6.7 Transition catalogue (all must be implemented, all local)

| Where | Animation | Spec |
|---|---|---|
| App start | Android 12 SplashScreen → fade into Home | `androidx.core:core-splashscreen`; icon = launcher foreground; background = canvas color; hold only until first DB read |
| Bottom-tab ↔ tab | Fade-through | outgoing `fadeOut(90ms)`, incoming `fadeIn(210ms, delay 90ms)` + 2% scale-up |
| Push (list → detail/form screen) | Shared-axis X | `slideInHorizontally(tween(260, Emphasized)) { it / 12 } + fadeIn`; pop reverses; predictive-back enabled (`android:enableOnBackInvokedCallback="true"`) |
| Bottom sheets | System drag + scrim | `ModalBottomSheet` default; content fades in 80 ms after expand |
| Cards on Home | Staggered entrance | §6.5, first composition only |
| Balance & totals | Count-up | §6.4 |
| Press feedback | Scale 0.97 spring | §6.2 |
| Toggle / chip / tab selection | `animateColorAsState` 160 ms + indicator slide | |
| List insert/remove/reorder | `Modifier.animateItem()` (or `animateItemPlacement()`), `fadeIn/Out` | |
| Save success | `SuccessCheck` + snackbar text + `haptics.confirm()` | animation is never the only signal |
| Prayer "current" highlight | Indicator pill slides between rows (`animateDpAsState` offset) | §12.5 |
| Next-prayer countdown | Text updates once per minute with `AnimatedContent` slide-up digit change | |
| Progress bars/rings | `animateFloatAsState(tween(600))` from 0 on first show | |
| Empty states | Gentle 3 s float of the icon (translationY ±4 dp) — stops when screen not resumed | |

```kotlin
// ui/navigation/HisaabTransitions.kt
object HisaabTransitions {
    val tabEnter = fadeIn(tween(210, delayMillis = 90)) + scaleIn(tween(210, delayMillis = 90), initialScale = 0.98f)
    val tabExit = fadeOut(tween(90))
    val pushEnter = slideInHorizontally(tween(260, easing = Motion.Emphasized)) { it / 12 } + fadeIn(tween(220))
    val pushExit = fadeOut(tween(120))
    val popEnter = fadeIn(tween(220))
    val popExit = slideOutHorizontally(tween(220, easing = Motion.Emphasized)) { it / 12 } + fadeOut(tween(160))
}
```
(Wire into `NavHost(enterTransition=…, exitTransition=…, popEnterTransition=…, popExitTransition=…)`; for top-level tab routes use `tabEnter/tabExit`. When `LocalReduceMotion` is true use `EnterTransition.None/ExitTransition.None`.)

### 6.8 Bottom-sheet form wrapper (`HisaabSheet.kt`)

```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HisaabSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = HisaabTheme.colors.surfaceRaised,
        shape = RoundedCornerShape(topStart = Radius.xl, topEnd = Radius.xl)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = Space.l)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding().imePadding()
                .padding(bottom = Space.xl),
            verticalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}
```
**Form rules (every sheet/screen with inputs):** first field auto-focused when it is the amount; numeric fields use `KeyboardType.Decimal` or the app keypad; inline error text under the field (not a toast); the primary button sits at the bottom, is disabled with a visible reason until valid, shows `loading` while saving, and the sheet closes **only after** the repository returns Success; on Rejected show the reason inline and `haptics.reject()`.


---

**End of Part 2.** Next: Part 3 — but only after this part's phase gate in Part 8 §18 is true (Phase 2).
