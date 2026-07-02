# Filora — Adaptive Dual-Pane Architecture Decision (APP-116)

**Author:** Android Architect · **Date:** 2026-07-02
**Status:** DECIDED — v1.1 fast-follow; nav-rail swap optional for v1
**Unblocks:** Founding Android Engineer implementation subtask (APP-117/118)

---

## 0. TL;DR

| Decision | Call |
|---|---|
| Dep set | `material3-window-size-class` (BOM-managed) + existing `material3` NavigationRail. Do **not** pull in `material3-adaptive*` for v1.1. |
| State model | `selectedItem` in screen-level ViewModel (BrowserViewModel / MediaHubViewModel). No shared pane-state holder needed. |
| Nav model | Dual-pane does **not** use the nav back-stack for right pane. Right pane is in-place slot composition inside the screen. |
| Nav-rail swap seam | `FiloraApp.kt` — replace bottom-bar `if` with `WindowSizeClass`-gated branch. `FiloraNavRail` sibling composable. |
| Phone regression guardrail | Roborazzi at `CompactPhone` (W360dp): assert `NavigationBar` present, `NavigationRail` absent, no detail pane visible. |
| **v1 go/no-go** | **DEFER full dual-pane to v1.1.** Nav-rail swap alone is S/Low-risk and may ship in v1 if capacity allows. |

---

## 1. Dependency choice

### What exists today
`libs.versions.toml` has `composeBom = "2024.12.01"` and no window-size or adaptive deps.

### Recommendation: `material3-window-size-class` only (BOM-managed)

```toml
# libs.versions.toml — no new version entry needed; BOM manages it
[libraries]
androidx-compose-material3-window-size-class = { group = "androidx.compose.material3", name = "material3-window-size-class" }
```

**Why not `material3-adaptive*`?**
- `material3-adaptive` (`NavigableListDetailPaneScaffold`, `ThreePaneScaffold`) is the right long-term answer but adds ~3 transitive deps and a non-trivial API surface.
- For v1.1, a manual two-slot `Row` gated by `WindowSizeClass` is 50 lines and zero transitive risk.
- Switch to `NavigableListDetailPaneScaffold` in v2 when you want predictive-back support for the detail pane. The ViewModel seam (§2) is identical either way.

**Why not the legacy `WindowSizeClass` from `activity-compose`?**
`calculateWindowSizeClass(activity)` from `androidx.activity.compose` is deprecated in favour of the M3 variant. Use `currentWindowAdaptiveInfo()` + `WindowSizeClass.compute()` from the BOM-managed `material3-window-size-class` artifact.

---

## 2. State hoisting / nav model

### The invariant
At ≥600dp (Medium+): left list pane + right detail pane rendered simultaneously in one destination. At <600dp (Compact): push navigation (existing). Both modes share one `NavHost`; the detail pane is **not** a separate nav route.

### Where `selectedItem` lives

**Decision: screen-level ViewModel, not a shared holder, not the back-stack.**

```kotlin
// In BrowserViewModel (already exists)
private val _selectedFile = MutableStateFlow<FileItem?>(null)
val selectedFile: StateFlow<FileItem?> = _selectedFile.asStateFlow()

fun selectFile(item: FileItem?) { _selectedFile.value = item }
```

The BrowserScreen composable receives `isExpandedWidth: Boolean` from the caller and renders:

```kotlin
@Composable
fun BrowserScreen(
    isExpandedWidth: Boolean,
    viewModel: BrowserViewModel = ...,
) {
    val selectedFile by viewModel.selectedFile.collectAsStateWithLifecycle()

    if (isExpandedWidth) {
        Row {
            BrowserListPane(
                modifier = Modifier.weight(0.4f),
                onFileClick = { viewModel.selectFile(it) },
            )
            FileDetailPane(
                item = selectedFile,
                modifier = Modifier.weight(0.6f),
            )
        }
    } else {
        // Phone: existing single-column UI; taps push to detail route
        BrowserListPane(onFileClick = { navController.navigate(…) })
    }
}
```

**Why not a shared pane-state holder?**
Browser and Media are different tabs with different nav back-stacks. A shared ViewModel scoped to the `NavBackStackEntry` of each tab is sufficient. No cross-tab coordination needed.

**Why not the back-stack?**
Putting the selected file in the nav route as an argument means navigating on every row tap — that makes back-navigation ambiguous on tablet (does Back close the pane or go to the previous screen?). In-place slot composition avoids this entirely.

### MediaHubViewModel pattern

Same pattern: add `selectedCategory: StateFlow<MediaCategory?>`, `selectCategory(cat)`, `clearCategory()`. `MediaHubScreen` renders `CategoryDetailPane` in the right slot at ≥600dp.

### No Browser/Media code sharing needed beyond a naming convention

Both screens follow the same two-slot pattern. No shared `DualPaneLayout` composable is needed (avoids premature abstraction); if a third screen requires it, extract then.

---

## 3. Nav-rail swap seam

### Current structure
`FiloraApp.kt` → `Scaffold(bottomBar = { if (showBottomBar) FiloraBottomBar(…) })`.

### Change

```kotlin
@Composable
fun FiloraApp(
    startDestination: Route,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
    val isExpandedWidth = windowSizeClass.windowWidthSizeClass != WindowWidthSizeClass.COMPACT

    // … existing backstack / onPermissionGate logic …

    if (isExpandedWidth) {
        Row(modifier) {
            if (showNavRail) {
                FiloraNavRail(
                    currentDestination = currentDestination,
                    onNavigate = navController::navigateToTopLevel,
                )
            }
            FiloraNavHost(
                startDestination = startDestination,
                navController = navController,
                isExpandedWidth = isExpandedWidth,
            )
        }
    } else {
        Scaffold(
            modifier = modifier,
            bottomBar = {
                if (showBottomBar) {
                    FiloraBottomBar(
                        currentDestination = currentDestination,
                        onNavigate = navController::navigateToTopLevel,
                    )
                }
            },
        ) { innerPadding ->
            FiloraNavHost(…, modifier = Modifier.padding(innerPadding))
        }
    }
}
```

`FiloraNavRail` is a new composable in `app/navigation/` that mirrors `FiloraBottomBar` but uses `NavigationRail` + `NavigationRailItem`. The `topLevelDestinations` list and `navigateToTopLevel` extension are shared unchanged.

**Why not `BottomNavigation` + `NavigationRail` with a flag?** Clean separation: two branches, no state leakage, easy to Roborazzi-test independently.

**Range: 600–839dp (Medium width)** → show nav rail, **single** content column (no dual pane). At ≥840dp (Expanded) → nav rail + dual pane. This matches the board-ratified cut from APP-113 confirmation `83e3cd60`.

---

## 4. Phone-regression guardrail

Add a Roborazzi test per affected screen at `CompactPhone` (360×780dp, W360dp):

```kotlin
@Test
@Config(qualifiers = RobolectricDeviceQualifiers.MediumPhone)
fun `compact phone shows bottom bar and no detail pane`() {
    // Roborazzi render of FiloraApp at compact size
    // Assert NavigationBar semantics present
    // Assert no "FileDetailPane" or "CategoryDetailPane" testTag
    composeTestRule.onNodeWithTag("BottomNav").assertExists()
    composeTestRule.onNodeWithContentDescription("file_detail_pane").assertDoesNotExist()
}
```

Gate this via the existing Roborazzi CI job (T171 / APP-36). Record goldens on CI (linux fonts), not local mac — per the lesson from APP-154.

---

## 5. v1 go/no-go

### Full dual-pane (right detail pane): DEFER to v1.1

**Risk factors:**
- New layout mode with no existing test coverage
- Right-pane in-place composition changes the visual contract for Browser and Media simultaneously
- Back-gesture handling differs between Compact and Medium+ (must test both)
- A11y pass for dual-pane RTL (APP-116 item 8) is blocked on this and adds another M-effort task

**Why it's safe to defer:**
- Phone single-column (Compact) is fully shipped
- Spec frames dual-pane as additive, gated by size class
- A file manager's dominant install base is phone
- Deferring does not regress any shipped behavior

### Nav-rail swap alone: OPTIONAL for v1 (S effort, Low risk)

This is independent of the dual-pane detail slot. It's a pure layout swap with no behavioral change and is approximately:
- Add `material3-window-size-class` dep (1 line in `libs.versions.toml`)
- Add `FiloraNavRail` composable (~40 lines)
- Update `FiloraApp.kt` branching (~30 lines)
- Add one Roborazzi test per nav branch (~20 lines)

**Total: ~1 day. If capacity exists before v1 freeze, ship it.** Otherwise defer with dual-pane.

---

## 6. Implementation sequence (for Founding Android Engineer)

When picking up for v1.1:

```
Step 1: Add dep
  libs.versions.toml: androidx-compose-material3-window-size-class
  app/build.gradle.kts: implementation(libs.androidx.compose.material3.window.size.class)

Step 2: Nav-rail swap (independent, v1-safe)
  - Add FiloraNavRail composable in app/navigation/
  - Update FiloraApp.kt with WindowSizeClass branch
  - Roborazzi: compact (bottom nav) + medium+ (rail) golden tests

Step 3: BrowserViewModel.selectedFile state
  - Add selectedFile: StateFlow<FileItem?> + selectFile()
  - Unit test: selectFile emits, clearFile emits null

Step 4: BrowserScreen dual-pane slot
  - isExpandedWidth: Boolean param propagated from FiloraNavHost → BrowserScreen
  - FileDetailPane placeholder composable (design from hi-fi §2)
  - Roborazzi: expanded golden (two-column) + compact golden (single-column)

Step 5: MediaHubViewModel + MediaHubScreen (same pattern)

Step 6: A11y pass at ≥600dp (APP-116 item 8) — after Step 4+5 green
```
