# Filora — Premium Craft Pass (A-blend) — engineering map

**Issue:** APP-134 · **Owner:** UI/UX Designer · **Blocks:** APP-117, APP-118
**Status:** v3 — realigned to the ratified **blue / InShot-feel** direction · **Canonical system:** `07-design-system.md`
**Hi-fi gallery:** `design/filora-screens/hifi/index.html` (live preview link in the APP-134 thread)

> ## ⚠️ v3 REALIGNMENT (2026-07-02) — read this first
> The board rejected the Iris/purple direction below and asked for the **total feel of InShot Inc's File
> Manager (XFolder)**. The ratified direction is now **blue `#2563EB`**, tabs **Home · Recent · Cleaner**,
> per the board-signed-off **`docs/phase-1/design/07-design-system.md`** (canonical) and the Chief's
> benchmark study (APP-112 doc `premium-design-reference`, from the reference app's real screenshots).
>
> **What changed in this pass (the InShot cues the Iris version missed):**
> 1. **Colorful custom per-type icons** — the #1 differentiator. Each category/file-type gets a distinct
>    saturated glyph in its accent color (see the icon sprite in `hifi/index.html` — filled, not duotone-line).
> 2. **Storage as the hero** — Home leads with the % ring + per-volume cards (Internal / SD) with used bars.
> 3. **Content-type color-coded rows + mini content badges** — blue folders carry a small badge (camera on
>    DCIM, music note on Music); files use per-type color. Tuned, not fully-saturated (our calmer edge).
> 4. **Source-grouped media** — Images grouped by origin (Camera / WhatsApp / Screenshots / Downloads / …).
> 5. **Cleaner / utility value surfaces** — junk / duplicates / large files / recycle framed as friendly
>    cards with clear values and a "Clean up now" CTA (the `Cleaner` tab).
> 6. **Brand = ratified BLUE** `#2563EB` (+ gradient `#2563EB → #4C7DF5 → #38BDF8`), **not** Iris/purple.
> 7. **Nav = 3-tab Home · Recent · Cleaner** (Browse nests under Home + a Browse FAB), per §7.1 of the system.
>
> **Token/color values in §1 below are SUPERSEDED by `07-design-system.md` §6** (blue). Read §2–§8 for the
> still-valid *component* guidance (icons, home, elevation, shape, states, motion, a11y) — apply them on the
> blue palette, not the Iris table. Companion dark-first flow deck: `design/filora-screens/hifi-inshot/` (APP-141).
> **Ad-free stays our differentiator vs the reference.**

---

### (below: original Iris pass — retained for the component/engineering map; palette superseded by blue)

> **Scope.** This is a *craft* pass, not a redesign. A-blend's information architecture, density,
> navigation, and accessibility are unchanged. What changes is the **visual layer**: brand color,
> iconography, elevation, shape, type usage, and state treatment — so Filora reads as a **premium,
> branded product** instead of stock Material-3. `05-hifi-spec.md` remains authoritative for layout,
> breakpoints, and behavior; this doc overrides its **token values** where they conflict.

The board review on APP-112 found the previous gallery reads as "generic default Jetpack-Compose."
The root cause was drawing directly on raw M3 tokens (stock teal `#00696B`, `Icons.Default.*`, flat
tonal surfaces). Restraint ≠ generic. Every delta below maps to a concrete `core-ui/theme` token or
component so APP-117 / APP-118 can build against it.

---

## 1 · Brand identity — "Filora Iris"

Signature color story replacing the stock M3 teal seed. Iris (indigo→violet) reads premium, is
distinct from the reference app (typically blue) and from stock M3, and gives a natural gradient for
the hero surfaces.

### 1.1 Brand palette → `Color.kt`

| Token (light)          | Old (teal)   | **New (Iris)** | Role                              |
|------------------------|--------------|----------------|-----------------------------------|
| `PrimaryLight`         | `#00696B`    | **`#5B5BD6`**  | Primary — brand anchor            |
| `OnPrimaryLight`       | `#FFFFFF`    | `#FFFFFF`      | on primary                        |
| `PrimaryContainerLight`| `#6FF6F6`    | **`#E6E5FB`**  | selection bg, chips-on, quick-tool tint |
| `OnPrimaryContainerL.` | `#002020`    | **`#1B1A54`**  | on primary-container              |
| brand gradient mid     | —            | **`#8B5CF6`**  | hero/FAB gradient stop (violet)   |
| brand gradient end     | —            | **`#C06BE6`**  | hero gradient stop (orchid)       |
| `SurfaceLight`         | `#FAFDFB`    | `#FFFFFF`      | card fill                         |
| `BackgroundLight`      | `#FAFDFB`    | **`#F5F4FB`**  | app bg — soft lilac tint, not flat white |
| `OnSurfaceLight`       | `#191C1B`    | **`#15142B`**  | ink — indigo-tinted, not grey-black |
| `OnSurfaceVariantL.`   | `#3F4947`    | **`#75738F`**  | metadata / captions               |
| `OutlineLight`         | `#6F7977`    | **`#E2DFF2`**  | hairline (lighter, calmer)        |

- **Gradient is brand, not decoration.** Expose a reusable `Brush.linearGradient(listOf(Iris, Violet,
  Orchid))` as `FiloraGradients.brand` in `core-ui/theme`. Used by: Home hero ring card, FAB, logo,
  avatar. The storage-story hero uses a **darker** variant `FiloraGradients.story`
  (`#242349 → #3A2F6E → #5B5BD6`).
- **Dynamic color still wins.** When Material You is enabled, the wallpaper scheme overrides the static
  brand scheme exactly as today — brand tokens are the *fallback* + the source for the fixed accents in
  §1.2. Keep the `dynamicColor` branch in `Theme.kt` intact.
- Dark scheme: primary lifts to `#B7B5FF` on `#2A2960`; background `#131226`; regenerate the full
  tonal set from seed `#5B5BD6` with the same Material tonal-palette tool used for the teal set.

### 1.2 Per-category accent wheel → new `FiloraCategoryColors`

A cohesive, harmonised accent per file category (equal S/L so they sit together). Each is a **duotone
pair**: solid `accent` (icon/line) + soft `container` (tile fill). These are **semantic, fixed** colors
(they must survive dynamic color so a photo is always rose, a doc always blue).

| Category   | `accent`   | `container` |
|------------|------------|-------------|
| Images     | `#F43F6E`  | `#FFE1E9`   |
| Videos     | `#7C5CF7`  | `#EAE2FF`   |
| Audio      | `#F5921B`  | `#FFEBCF`   |
| Documents  | `#2E7CF6`  | `#DBE9FF`   |
| Downloads  | `#12A46B`  | `#CFF3E1`   |
| Apps / APK | `#5B5BD6`  | `#E4E4FB`   |
| Archives   | `#B44BC9`  | `#F6DEFB`   |
| Folder     | `#6E6C8A`  | `#ECEBF3`   |
| Favorite   | `#F5A524`  | `#FFF0D2`   |

- Add `object FiloraCategoryColors` returning `data class CategoryColor(accent, container)` keyed by the
  existing `FileCategory` enum (from `FileExtensions.categoryOf`). One lookup, used by the leading tile in
  every file row, the category cards, and the storage breakdown dots/meters.
- Provide light **and** dark container values (dark containers ≈ 22% accent over surface).
- **Contrast rule:** the duotone tile is `accent` glyph on `container` fill — verified ≥ 4.5:1 for the
  glyph; when a category color is used as a text label it uses the darker `accent`, never `container`.

### 1.3 Logo / wordmark

- App mark = rounded-square folder silhouette with an Iris→Violet gradient and a violet "aperture" dot
  (see gallery header + tablet nav-rail). Ship as an adaptive icon + a vector `filora_logo` for the nav
  rail / splash / About.
- Wordmark: "Filora" in Manrope ExtraBold, `-0.6px` tracking (see §4).

---

## 2 · Custom iconography → `FiloraIcons`

Replace `Icons.Default.*` with a **cohesive duotone line set**: 1.6–1.9px stroke, round caps/joins, a
low-opacity (~0.28) tonal fill behind the line for weight. The gallery ships the full set as inline SVG
symbols (`#i-image`, `#i-folder`, `#i-doc`, `#i-video`, `#i-audio`, `#i-download`, `#i-app`, `#i-archive`,
`#i-search`, `#i-storage`, `#i-settings`, `#i-sort`, `#i-share`, `#i-star`, `#i-clock`, `#i-more`,
`#i-back`, `#i-check`, `#i-grid`, `#i-broom`, `#i-shield`, `#i-transfer`, `#i-sparkle`, `#i-cloudoff`,
`#i-inbox`).

**Engineering options (pick one, define centrally):**
1. **Recommended:** import a duotone open-source set as vector assets (e.g. Phosphor *duotone* or Solar
   *bold-duotone*, both permissively licensed) into `core-ui/res/drawable`, exposed via
   `object FiloraIcons { val Image = R.drawable.ic_image … }`. Fastest path to the exact look; duotone
   comes for free.
2. Author the ~25 glyphs above as `ImageVector` in `FiloraIcons.kt` from the gallery SVG paths (paths are
   drop-in). More work, zero dependency, full control.

**Rules:** never call `Icons.Default.*` in feature code — always `FiloraIcons.*`. The tonal layer takes
the category `container`/`accent`; the line takes `accent`. Toolbar/nav icons are monochrome
(`onSurfaceVariant`, `primary` when active).

---

## 3 · Home — the surface that sells the product

Priority #1 for "premium feel." Composition top→bottom:

| Block            | What it is                                                              | Tokens / components |
|------------------|------------------------------------------------------------------------|---------------------|
| Greeting app bar | "Good evening" overline + "Filora" title + search + gradient avatar    | `titleLarge` 800wt; avatar = `FiloraGradients.brand` |
| **Storage ring** | Gradient hero card, arc/ring meter (66% used), category legend         | Card `brand` brush, `shape.extraLarge` (32dp), `sh-brand`; ring = `Canvas` arc, `drawArc` stroke 12dp round cap; count-up on first show (§6) |
| Quick-tools row  | 4 tinted action chips: Clean up / Transfer / Safe box / Recent         | `qt` = surface card + category-tinted `qi` icon well; each ≥ 48dp tap |
| Category tiles   | 2×2 rounded cards, per-category `container` icon well + accent, count/size | `FiloraCategoryColors`, `shape.large` (20dp), `Elevation.level1` + soft shadow; decorative accent arc bottom-right |
| Recent strip     | Horizontal thumbnail cards with depth + type badge                     | `rcard` = surface, `sh-2`, real Coil thumbnail (falls back to duotone icon) |
| Favorites        | Pill chips with mini category icon                                     | `favp`, `shape.pill` |

- The ring is the single strongest premium cue — build it first. The arc sweep = `usedFraction * 360°`;
  keep the track at `white @ 22%` over the gradient. Center = `displaySmall` % + "used" caption.
- Legend colors reuse the category accents (photos/video/audio/other) so Home and Storage tell one story.

---

## 4 · Type scale → `Type.kt`

Adopt a **branded family** and actually *use* the display/headline roles (the old gallery was almost all
body/title, which reads flat).

- **Family:** Manrope (open, geometric, premium) via **downloadable fonts**
  (`androidx.compose.ui.text.googlefonts.GoogleFont` + `Provider`) — no bundled binary, Compose-native,
  graceful fallback to platform sans. Swap `FontFamily.Default` → `FiloraFontFamily` centrally in
  `Type.kt`; call sites unchanged. (If offline builds are a concern, bundle the 3 needed weights instead.)
- **Weights:** headings/labels use `SemiBold`/`ExtraBold` (700/800); body stays `Regular`/`Medium`.
  This weight contrast is most of the "crafted" feel.
- **Tracking:** display/headline/title get `-0.3 … -0.6px` letter-spacing (tighter = more premium).
- **Usage (new):** `displaySmall` 800 → storage ring % and the storage-story "free up" number;
  `headlineSmall` 800 → empty/error titles; `titleLarge` 800 → app-bar + section headers;
  `titleMedium`/`labelLarge` 700 → row names, chips, tile labels.

---

## 5 · Depth, shape & finish

### 5.1 Elevation → extend `Elevation.kt` with a shadow companion

M3 tonal elevation alone reads flat on a light bg. Add a **soft, indigo-tinted drop-shadow** companion
for cards (tonal elevation stays for dynamic-color tinting; shadow adds the physical depth).

| Token   | Shadow (light)                                                       | Use |
|---------|---------------------------------------------------------------------|-----|
| `sh-1`  | `0 1px 2px rgba(21,20,43,.05), 0 1px 3px …`                          | resting cards, quick-tools |
| `sh-2`  | `0 6px 16px rgba(21,20,43,.07), 0 2px 5px …`                         | recent cards, search bar |
| `sh-3`  | `0 16px 34px rgba(21,20,43,.12), 0 5px 12px …`                       | dialogs, storage-story |
| `sh-brand` | `0 12px 26px rgba(91,91,214,.30)`                                 | hero ring card, FAB, chips-on |

Implement via `Modifier.shadow(elevation, shape, ambientColor = Ink, spotColor = Ink)` wrapped in a
`Modifier.filoraShadow(level)` extension so features don't hand-roll shadow values.

### 5.2 Shape → `Shape.kt` (larger, more considered radii)

| Role                    | Old  | **New** |
|-------------------------|------|---------|
| `extraSmall`            | 4dp  | 8dp     |
| `small` (chips, tiles)  | 8dp  | 12dp    |
| `medium` (quick-tools)  | 12dp | 16dp    |
| `large` (cards)         | 16dp | 20dp    |
| `extraLarge` (hero)     | 28dp | 32dp    |

- FAB: 20dp rounded-square with brand gradient + `sh-brand` (not a plain circle) — a small signature.
- Leading file tile = 14dp rounded square in the category `container`.

### 5.3 Tactile states

- **Pressed:** scale to `0.97` + ripple in `primary @ 12%` (`Modifier.clickable` with a
  `FiloraRipple`). **Selected:** `primaryContainer` fill + `sh-brand` + Iris left-edge on the dual-pane
  detail. **Hover** (large screen / pointer): `primaryContainer @ 40%`.
- Keep `clickableTile` from the APP-82 a11y module (Role.Button + 48dp + onClickLabel) — wrap the new
  pressed/hover visuals *inside* it so accessibility is preserved.

---

## 6 · States with character

Never bare text. Each state = a **duotone "bloom"** (radial category-tinted disc + a 56dp duotone icon)
+ headline + one-line plain-language body + an accent action.

| State   | Illustration icon | Tint            | Primary action |
|---------|-------------------|-----------------|----------------|
| Empty   | `inbox` duotone   | category `container` | "Browse files" (Iris) |
| Loading | shaped skeletons  | `line` shimmer  | — (mirrors the real layout: hero block + tool row + tile grid) |
| Error   | `cloud-off` duotone | `error-container` | "Share instead" / "Retry" (error color) |

- Skeleton shimmer = `line → surf-tint → line` sweep, **1.3s**, and must stop under reduce-motion
  (static `line` fill). Reuse the existing `stateCrossfade` for skeleton→content.
- Build one `FiloraEmptyState(icon, tint, title, body, action)` composable and one `FiloraSkeleton`; use
  everywhere (browser empty, search no-results, category empty, error).

---

## 7 · Motion → extend `Motion.kt` (within reduce-motion rules)

Signature but restrained — A-blend principle #3 (no continuous/scroll-driven motion) still holds.

| Moment                 | Spec                                                        | Token |
|------------------------|------------------------------------------------------------|-------|
| Open file/folder       | shared-element container transform, tile → screen          | `containerTransform` 350 / `Emphasized` (exists) |
| List first paint       | staggered fade+rise, 24dp, 30ms/item, cap 8 items          | new `listStagger` 220 / `EmphasizedDecelerate` |
| Storage ring / story # | count-up + arc sweep, **one-shot** on first composition     | `storyReveal` 600 (exists), honor animation scale |
| Selection enter        | check scale-in + container tint                            | `selectionEnter` 150 (exists) |

All one-shot; gate every animation on `AccessibilityManager`/`Settings.Global.ANIMATOR_DURATION_SCALE`
so reduce-motion users get instant states.

---

## 8 · Accessibility & constraints — unchanged (must verify)

- **48dp** min touch target on every row/tile/chip/quick-tool/nav item (keep `clickableTile`).
- **AA contrast:** all body/metadata text ≥ 4.5:1; ink `#15142B` on `#F5F4FB` = ~13:1; muted `#75738F`
  on surface = ~4.6:1. Category **accents are decorative**; any category color used as *text* uses the
  darker `accent`, and the number/label is never the only signal (icon + label always paired).
- **TalkBack / RTL** preserved — no layout or semantics change; gradients/shadows are non-semantic.
- **Compose-only:** everything above is `Brush`, `Modifier.shadow`, `RoundedCornerShape`, `Canvas`
  `drawArc`, vector drawables, downloadable fonts — no non-Compose toolkit.
- A-blend structure kept: Calm Utility base; dual-pane ≥ 600dp; storage-story on Storage only.

---

## 9 · Build order for APP-117 / APP-118

1. **Tokens first** (unblocks everything): `Color.kt` Iris scheme + `FiloraCategoryColors` +
   `FiloraGradients` + `Shape.kt` radii + `filoraShadow` + Manrope in `Type.kt`.
2. **`FiloraIcons`** set (option 1 or 2 in §2).
3. **Home** (§3) — highest visible payoff: storage ring, quick-tools, category tiles, strips.
4. Roll the leading-tile + shadow + shape changes across **Browser / Media / Search / Storage /
   Settings** (mechanical once tokens land).
5. **States** (`FiloraEmptyState` + `FiloraSkeleton`) and **motion** (§6–7).

Nothing here changes data, navigation, or feature behavior — it is a theme + component-styling pass on
top of the shipped A-blend structure.

---

## 10 · Standing design direction — InShot-portfolio taste principles

Board directive (APP-112): study the InShot Inc. portfolio (~22 apps, many 100M+ installs) to **develop
the team's taste — not copy it**. Full study: `APP-112 → inshot-taste-study`. These seven principles are
**standing direction for every Filora screen**, not a one-off — this craft pass is their first application.

1. **Consumer warmth, not enterprise minimalism** — inviting on first open, never a settings page.
2. **Signature color + gradients** — a brand recognizable in a thumbnail. *Filora Iris* violet + the
   Iris→violet→orchid hero gradient deliver this.
3. **Custom colorful iconography, always** — `FiloraIcons` duotone set; never stock `Icons.Default.*`.
4. **Confident type on hero moments, compact type in working screens** — display scale on the Home hero
   and store shots only; functional lists stay tight and native.
5. **Delight without clutter** — micro-motion + character in empty/loading/error states, content stays
   scannable and compact.
6. **Utility framed as value** — "Clean up", "Analyze", "Safe box", "Share fast" surfaced as benefits.
7. **First-impression obsession** — **Home** and **Play Store screenshots** are conversion surfaces; they
   get best-in-class polish (see §11).

**Reconciliation with the board's "too big" note:** InShot's *functional* screens are actually **compact
/ native density** — their vibrance lives in color, icons and gradients, *not* in oversized spacing. So
"develop their taste" and "stop being so big" point the **same way**: *more brand + tighter density.* The
density values in §3–4 already reflect this (≈56dp rows, compact radii, tightened section spacing).

**Our differentiator:** keep Filora **calm and ad-free**. We learn the taste; we do **not** adopt their
ad-heavy monetization clutter. Restraint is our edge over the reference portfolio.

---

## 11 · Store screenshots — conversion surfaces (taste principle #7)

Play Store shots are engineered to convert; a bare device on white is not acceptable. Each shot =
**branded gradient panel + one confident benefit headline + a real screen** (gallery section
"Store screenshots — conversion surfaces" in the hi-fi). v1 set:

| # | Headline | Screen | Gradient | Purpose |
|---|----------|--------|----------|---------|
| 01 | Every file, beautifully organized | Home (Iris ring + categories) | Iris → violet → orchid | Hero / first impression |
| 02 | See what's eating your space | Storage breakdown + "Clean up N GB" CTA | Emerald → blue | Utility-as-value |
| 03 | Find anything in a tap | Search filters + live results | Rose → violet | Power / speed |

**Rules:** headline ≤ 4 words per line, benefit-led (not feature-led); real UI, never lorem; one Iris CTA
max per shot; calm — no burst badges, no "AD-FREE!!!" shouting. Production graphics (final copy, localized
strings, 1080×1920 export) are an M7 release-assets task (APP-87), not part of this design pass.

---

## 12 · APK fidelity study (2026-07-02) — verified against the real reference

The board supplied the actual reference APK. I pulled it, extracted resources with `aapt2`, and inspected
assets directly (a live emulator run was attempted but the sandbox AVD was too flaky to drive interactively —
static extraction gave the reliable signal). Findings that confirm / sharpen this pass:

- **Package:** `files.fileexplorer.filemanager` (File Manager – XFolder by InShot Inc.), **v1.5.5.7**, targetSdk 35.
- **Blue brand confirmed.** App accent reads **`#6194FF`** (a brighter periwinkle) with a very light tint
  `#F2F7FF`; neutrals `#F8F9FB` (light bg) / `#121212` (dark bg). Our ratified `#2563EB` (+ `#4C7DF5`) is the
  **same blue family, slightly deeper** — keep `#2563EB` as the ratified anchor; `#6194FF` is a fine light/hover tint.
- **Glossy 3D folder brand illustration.** The splash/onboarding hero is a **glossy, translucent 3D blue
  folder** with soft bokeh on a blue gradient. Adopted as *Filora's own* brand illustration (`#i-folder3d` in
  the gallery) for the **empty state** (and available for splash/About). This is the biggest premium-feel
  upgrade the APK revealed beyond the flat icon set. Engineering: ship as a vector drawable
  `ic_folder_hero` (gradient + translucent front sheet + highlight ellipse) — no raster needed.
- **Bright-blue primary CTAs.** Real screens use a full-width saturated blue button ("USE THIS FOLDER"). Our
  `.cta` / `.cbtn` already match; keep the blue button as the single primary action per screen.
- **Outlined folder-grid pickers.** The folder/volume picker uses a 2-column grid of **outlined** cards with a
  simple leading glyph — lighter weight than our filled category tiles. Use outlined cards for *pickers*
  (destination chooser, USB/SD browse root), filled colorful tiles for *category* entry points. (Future/optional.)
- **Not copied.** We keep Filora's own icons, our deeper ratified blue, calmer density, and **ad-free** layout
  (the reference carries ads / a premium upsell — our differentiator).
