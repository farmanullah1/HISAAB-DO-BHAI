# Frosted Emerald / Hisaab Glass Design System

The **Hisaab Do Bhai** visual system evolves the legacy *Clay Noor* palette into **Frosted Emerald Glass** with automatic opaque tonal fallbacks (`reduceTransparency`), crisp tabular numerals, Light/Dark/AMOLED themes, 4 selectable `AccentPreset` palettes, and contrast-verified Material You dynamic wallpaper harmonization (`harmonizeWithDynamicScheme`).

---

## 1. Color & Glass Tokens

All visual tokens are centralized under `app/src/main/java/com/example/ui/theme/` and accessed exclusively via `HisaabTheme.colors` and `HisaabTheme.glass`. **Never hardcode palette hex values inside screen composables.**

### Core Palette Tokens (`HisaabColors.kt`)

| Token | Light Glass (`HisaabLight`) | Dark Glass (`HisaabDark`) | AMOLED Glass (`HisaabAmoled`) |
|---|---|---|---|
| `canvas` | `#F5F6F3` (warm ivory) | `#101512` (deep charcoal) | `#000000` (true black) |
| `surface` | `#FFFFFF` | `#171E1A` | `#0A0F0C` |
| `surfaceRaised` | `#FCFDFA` | `#202923` | `#131B16` |
| `surfaceSunken` | `#E7EDE8` | `#0A0E0B` | `#050806` |
| `primary` | `#176B4B` (emerald) | `#A4D7BE` (soft mint) | `#A4D7BE` |
| `accent` | `#D7AD55` (gold) | `#D7AD55` (gold) | `#D7AD55` |
| `income` | `#1A875F` | `#28A879` | `#28A879` |
| `expense` | `#C9403C` | `#E46D69` | `#E46D69` |
| `transfer` | `#2764C7` | `#6497E8` | `#6497E8` |
| `warning` | `#AD6809` | `#E5A845` | `#E5A845` |
| `heroTop` / `heroBottom` | `#176B4B` / `#0C422D` | `#195840` / `#0D3022` | `#144633` / `#081F16` |

- **Accent Presets (`AccentPreset`):** `EMERALD_NOOR`, `AMBER_SAFFRON`, `SLATE_INDIGO`, and `TERRACOTTA_CLAY`.
- **Dynamic Wallpaper Colors (`harmonizeWithDynamicScheme`):** Blends API 31+ system `ColorScheme` tokens with the Hisaab emerald base while guaranteeing WCAG 2.1 contrast (`>= 4.5:1` for text, `>= 3.0:1` for semantic/accent roles) and preserving true-black AMOLED canvases.

### Translucent & Fallback Glass Tokens (`HisaabGlass.kt`)

`computeGlassTokens(...)` computes `HisaabGlassTokens` (`cardFill`, `subtleFill`, `chromeFill`, `sheetFill`, `inputFill`, directional `borderHighlight`/`borderEdge`/`borderShadow`, `ambientGlowPrimary`/`ambientGlowAccent`, and flags `isTranslucent` / `isBlurSupported`).

#### Blur & Performance Rules
1. **Selective Blur Only:** RenderEffect blur (`Modifier.blur(28.dp)`) is applied **exclusively** inside `GlassAtmosphereBackdrop` behind root content—never on text, numbers, icons, or charts.
2. **Automatic Fallback (`isBlurSupported`):** Ambient blur is enabled **only** when `sdkInt >= 31` (`Android 12+`), `!reduceTransparency`, `!reduceMotion`, and `!isAmoledCanvas`.
3. **Reduce Transparency (`reduceTransparency`):** Exposed in *Settings → Appearance* (`reduce_transparency_switch`). Forces `isTranslucent = false`, sets all fills to crisp opaque `surface`/`surfaceRaised` tokens, disables ambient glow/blur, and preserves hairline borders.

---

## 2. Reusable Component Library

| Component | File | Purpose & Variants |
|---|---|---|
| `GlassSurface` / `GlassCard` | `ui/components/GlassSurface.kt` | Translucent surface (`GlassVariant.Card`, `Subtle`, `Chrome`, `Sheet`, `Hero`) with directional rim brush, tactile press scale, and haptics. (`Modifier.hisaabGlass()`, `Modifier.clay()`, `ClayCard()` delegate to this). |
| `GlassNavigationBar` / `GlassNavigationRail` | `ui/navigation/AdaptiveScaffold.kt` | Floating translucent bottom pill on `Compact` screens; adaptive side rail on `Medium` / `Expanded` screens. |
| `GlassTopBar` | `ui/components/HisaabChrome.kt` | Translucent header bar hosting inline `GlobalErrorBanner` below divider (`HisaabTopBar` alias). |
| `GlassBottomSheet` | `ui/components/HisaabSheet.kt` | Frosted modal sheet (`sheetFill`) with drag handle, scrollable body, and navigation/IME insets (`HisaabSheet` alias). |
| `GlassDialog` | `ui/components/GlassSurface.kt` | Modal dialog surface with crisp 1dp border and `Sizes.maxDialogWidth` cap. |
| `GlassButton` / `GlassIconButton` | `ui/components/ClayButton.kt` | Pill CTA (`Primary`, `Tonal`, `Quiet`, `Danger`, `Accent`) and 48dp circular icon button (`ClayButton` delegates to `GlassButton`). |
| `GlassInput` | `ui/components/HisaabChrome.kt` | Outlined input wired to `hisaabOutlinedTextFieldColors()` and `InlineErrorText`. |
| `GlassFilterRow` / `GlassFilterChip` | `ui/components/HisaabChrome.kt` | 48dp-minimum filter pills with animated selection state (`HisaabFilterRow` / `HisaabFilterChip` aliases). |
| `GlassProgress` / `GlassCircularProgress` | `ui/components/GlassSurface.kt` | Tabular percentage labels and `LocalReduceMotion`-aware bar animation. |
| `GlassChartContainer` | `ui/components/GlassSurface.kt` | High-clarity inner frame keeping `ClayDonutChart` and `ClayBarChart` crisp and unblurred. |
| `GlassEmptyState` / `EmptyState` | `ui/components/ClayEmptyState.kt`, `EmptyState.kt` | Framed empty state with illustration/medallion and `LocalReduceMotion` support. |
| `GlassSnackbar` / `GlobalErrorBanner` | `ui/components/HisaabChrome.kt`, `GlobalErrorBanner.kt` | Consistent inline feedback banners using `chromeFill` and semantic error/success borders. |

---

## 3. Typography, Dimensions, Motion & Accessibility

- **Typography (`HisaabType.kt`):** `Plus Jakarta Sans` display/headings (`displayLarge = 44.sp`, `displayMedium = 34.sp`, `titleLarge = 20.sp`) and `Inter` body/labels. All `AmountStyle` tokens (`hero = 40.sp`, `large = 24.sp`, `row = 16.sp`, `small = 13.sp`) force `fontFeatureSettings = "tnum"` (tabular numerals).
- **Spacing & Radii (`HisaabDimens.kt`):** `Space` (`4/8/12/16/24/32/48.dp`), `Radius` (`12/16/20/28.dp`, `pill`), `Sizes.minTouch = 48.dp`, `Sizes.maxFormWidth = 640.dp`, `Sizes.maxDialogWidth = 560.dp`.
- **Motion:** `Motion.FAST = 120ms`, `NORMAL = 220ms`, `SLOW = 360ms`, `pressSpring`, `settleSpring`; disabled/collapsed cleanly when `LocalReduceMotion.current` is true.
- **Debug Component Catalogue:** Available exclusively in `BuildConfig.DEBUG` builds via **Plans/Settings → Diagnostics → Design System Catalogue** (`NavScreen.DesignCatalogue`, `DesignSystemCatalogueScreen.kt`) with live Light/Dark/AMOLED/Opaque/Reduce-Motion/Accent switches.
- **Automated Verification:** `DesignSystemContrastTest` checks static + composited `effectiveSurfaceColor` WCAG ratios across all themes, presets, and harmonized dynamic schemes; `GlassDesignSystemTest` verifies component rendering, 48dp touch targets, and catalogue state switching under Robolectric.
