# PlateMargin — Design Identity (`com.northfield.platemargin`)

## 1. Visual Archetype
**Bistro Kitchen Ticket & Brushed Steel**
PlateMargin evokes the precision of a French brigade pass ticket clipped onto brushed stainless steel. Surfaces stay crisp and distraction-free in bright prep kitchens (Light mode) and low-glare slate in dim evening service (Dark mode), with tabular numeric columns that never jitter while sliders or unit costs change.

## 2. Verified WCAG AA Color System (>= 4.5:1 Contrast)

### Light Theme ("Prep Ticket & Stainless")
- `background`: `#F8F9FA` (`onBackground`: `#14171A`, contrast ~17.5:1)
- `surface`: `#F8F9FA`, `surfaceContainerLow`: `#FFFFFF`, `surfaceContainer`: `#F1F3F5`, `surfaceContainerHigh`: `#E6E9EC`
- `onSurface`: `#14171A`, `onSurfaceVariant`: `#495057` (contrast ~7.8:1)
- `primary`: `#1F5E4B` (Deep Culinary Herb Green), `onPrimary`: `#FFFFFF` (contrast ~7.7:1)
- `primaryContainer`: `#D6EDE4`, `onPrimaryContainer`: `#0C3327` (contrast ~11.8:1)
- `secondary`: `#B23D1B` (Roasted Copper-Terracotta for white-text surfaces, contrast ~5.86:1), `onSecondary`: `#FFFFFF`
- `secondaryContainer`: `#FCE2D8`, `onSecondaryContainer`: `#5C1906` (contrast ~10.8:1)
- Brand accent `#D95D39` is used strictly for high-contrast chart strokes, scatter markers, and dark-on-accent badges (`#14171A` text on `#D95D39`, contrast ~4.63:1).
- `tertiary`: `#3B4A59` (Brushed Steel Slate), `onTertiary`: `#FFFFFF` (contrast ~8.8:1)
- `error`: `#BA1A1A`, `onError`: `#FFFFFF` (contrast ~6.4:1)
- `outline`: `#6C757D`, `outlineVariant`: `#CED4DA`

### Dark Theme ("Evening Pass & Cast Iron")
- `background`: `#14171A` (`onBackground`: `#F1F3F5`, contrast ~16.1:1)
- `surface`: `#14171A`, `surfaceContainerLow`: `#1B2024`, `surfaceContainer`: `#22282D`, `surfaceContainerHigh`: `#2B3238`
- `onSurface`: `#F1F3F5`, `onSurfaceVariant`: `#B8C0C8` (contrast ~9.2:1)
- `primary`: `#6AD2AE`, `onPrimary`: `#06291E` (contrast ~10.1:1)
- `primaryContainer`: `#154537`, `onPrimaryContainer`: `#BFEFE0` (contrast ~9.5:1)
- `secondary`: `#F28B6B`, `onSecondary`: `#14171A` (contrast ~7.6:1)
- `secondaryContainer`: `#5F220F`, `onSecondaryContainer`: `#FFDAD0` (contrast ~10.4:1)
- `tertiary`: `#A8BACB`, `onTertiary`: `#14171A` (contrast ~8.9:1)
- `error`: `#FFB4AB`, `onError`: `#690005` (contrast ~10.2:1)
- `outline`: `#8B949E`, `outlineVariant`: `#363E46`

### Material You Dynamic Color
- Optional toggle in Settings (`useDynamicColor = false` by default) so first launch preserves the unmistakable Bistro Kitchen Ticket & Brushed Steel brand palette.

## 3. Typography Pairing & Tabular Numerals
- **Display / Headers**: `DM Serif Display` (`res/font/dm_serif_display_regular.ttf`) for screen titles, dish ticket headers, and paywall hero headlines.
- **UI Body & Labels**: `Inter` (`res/font/inter_regular.ttf`) for crisp scannability at `100%–150%` `fontScale`.
- **Costs, Yields & Percentages**: `JetBrains Mono` (`res/font/jetbrains_mono_regular.ttf`) with `fontFeatureSettings = "tnum"` on every cost, margin, food-cost %, and yield readout.

## 4. Bespoke UX Navigation & Signature Interactive Canvas
- **Navigation Paradigm**: *Hierarchical Drill-Down Cost Tree & Menu Quadrant Matrix* across 4 tabs (`Cost Tree`, `Matrix`, `Pantry`, `Studio`), adapting seamlessly to `NavigationBar` on compact widths and `NavigationRail` on expanded screens.
- **Signature Compose `Canvas`**: Interactive 4-Quadrant Kasavana-Smith Menu Engineering Scatter Canvas (Popularity % vs Contribution Margin) with dashed benchmark cutoffs, revenue-scaled dish bubbles, haptic snap feedback on bubble selection, and instant drill-down into the dish's recursive AP-to-EP cost tree.
- **Micro-Interactions**: Live food-cost % target slider with `HapticFeedbackType.TextHandleMove`, animated ticket total transitions, and expandable/collapsible sub-recipe branches.

## 5. Native Android Superpower & Zero-Permission Privacy
- **Dynamic App Shortcuts & Android Share Sheet**: `ShortcutManagerCompat` pins quick actions (*New Dish Cost*, *Import Vendor CSV*, *Scan Invoice*), and `ACTION_SEND` / `ACTION_VIEW` intents accept shared vendor `.csv` price sheets or invoice images/PDFs directly into ingredient price updates.
- **Permissions**: Zero dangerous runtime permissions; image invoice selection uses the zero-permission Android Photo Picker.
