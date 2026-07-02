import kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension

// Root build file. Plugins are declared `apply false` here and applied per-module
// (directly or via Filora convention plugins in `build-logic`).
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    // Declared versionless on the root classpath so the :baselineprofile module can
    // apply com.android.test without re-requesting a version (which conflicts with the
    // already-loaded AGP plugins). Same apply-false pattern as the other AGP plugins.
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.androidx.baselineprofile) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.detekt) apply false
    // T170 — applied to the root project so it can aggregate per-module coverage.
    alias(libs.plugins.kover)
}

// T170 (M16) — Kover coverage aggregation + gate.
// Measured modules apply Kover and are aggregated into a single root report. Thresholds
// are the PM Option A decision (APP-36 interaction c51ac274):
//   - :core:core-domain / :core:core-data line >= 70% — ENFORCED / BLOCKING in CI.
//     (APP-174 ratcheted core-data ~60% -> ~71% and turned its gate on.)
//   - overall (aggregated) line >= 50% — target wired, ADVISORY in CI for now: feature
//     modules sit ~46%, so the aggregate step runs non-blocking until feature VM/UI tests
//     land (tracked separately). See .github/workflows/ci.yml Coverage job.
// :app and :baselineprofile are excluded (product flavors / test-only module complicate
// variant selection, little logic).
val koverMeasuredModules =
    listOf(
        ":core:core-common",
        ":core:core-domain",
        ":core:core-data",
        ":core:core-database",
        ":core:core-ui",
        ":feature:feature-home",
        ":feature:feature-browser",
        ":feature:feature-search",
        ":feature:feature-media",
        ":feature:feature-storage",
        ":feature:feature-settings",
    )
val koverStrictModules = listOf(":core:core-domain", ":core:core-data")

// Coverage should measure hand-written code, not DI plumbing. Hilt/Dagger emit
// `*_Factory`, `HiltWrapper_*`, `hilt_aggregated_deps.*` and the module bindings
// themselves; each carries a bytecode-retained annotation (verified via `javap` —
// RuntimeInvisibleAnnotations), so we exclude by annotation rather than by fragile name
// globs. Applied to per-module reports/verify and to the aggregate (APP-174).
val koverExcludedAnnotations =
    listOf(
        "dagger.internal.DaggerGenerated",
        "dagger.Module",
        "dagger.hilt.processor.internal.aggregateddeps.AggregatedDeps",
    )

// Apply ktlint + detekt to every module from one place.
subprojects {
    apply(plugin = rootProject.libs.plugins.ktlint.get().pluginId)
    apply(plugin = rootProject.libs.plugins.detekt.get().pluginId)

    if (path in koverMeasuredModules) {
        apply(plugin = rootProject.libs.plugins.kover.get().pluginId)
        val strict = path in koverStrictModules
        extensions.configure<KoverProjectExtension> {
            reports {
                filters {
                    excludes {
                        annotatedBy(*koverExcludedAnnotations.toTypedArray())
                    }
                }
                if (strict) {
                    verify {
                        // ENFORCED — PM APP-36 Option A: 70% line for core-domain/core-data.
                        rule("Line coverage floor (core-domain/core-data — APP-36 / APP-174)") {
                            minBound(70)
                        }
                    }
                }
            }
        }
    }

    extensions.configure<org.jlleitschuh.gradle.ktlint.KtlintExtension> {
        version.set("1.4.1")
        android.set(true)
        ignoreFailures.set(false)
        filter {
            exclude { it.file.path.contains("/build/") }
        }
    }

    extensions.configure<io.gitlab.arturbosch.detekt.extensions.DetektExtension> {
        config.setFrom(rootProject.files("config/detekt/detekt.yml"))
        buildUponDefaultConfig = true
        parallel = true
    }
}

// T017 — module dependency-rule check. Enforces the load-bearing layering rule that
// feature modules never depend on each other (see docs/architecture/module-design.md).
// Kept as a simple, readable task; pairs with the build-level guards in the
// convention plugins. Runs in CI alongside lint/detekt.
tasks.register("checkModuleDependencies") {
    group = "verification"
    description = "Fails the build if any feature-* module depends on another feature-* module."
    doLast {
        val violations = mutableListOf<String>()
        rootProject.subprojects
            .filter { it.path.startsWith(":feature:") }
            .forEach { project ->
                project.configurations.forEach { configuration ->
                    configuration.dependencies
                        .filterIsInstance<org.gradle.api.artifacts.ProjectDependency>()
                        .forEach { dependency ->
                            val depPath = dependency.path
                            if (depPath.startsWith(":feature:") && depPath != project.path) {
                                violations += "${project.path} -> $depPath (feature -> feature is not allowed)"
                            }
                        }
                }
            }
        if (violations.isNotEmpty()) {
            throw org.gradle.api.GradleException(
                "Module dependency-rule violations:\n" + violations.joinToString("\n") { "  - $it" },
            )
        }
        logger.lifecycle("Module dependency rules OK (${rootProject.subprojects.size} modules checked).")
    }
}

// T170 — pull every measured module into the aggregated root Kover report and wire the
// overall (aggregated) ENFORCING gate. `koverXmlReport` / `koverHtmlReport` produce the
// CI artifact; `koverVerify` enforces the rules (blocking in CI — PM APP-36 Option A).
dependencies {
    koverMeasuredModules.forEach { add("kover", project(it)) }
}

kover {
    reports {
        // Mirror the per-module exclusions so the aggregate also ignores DI plumbing.
        filters {
            excludes {
                annotatedBy(*koverExcludedAnnotations.toTypedArray())
            }
        }
        total {
            verify {
                // PM APP-36 Option A: 50% overall line coverage. BLOCKING as of APP-175 —
                // feature-module render tests (2c07b36) lifted aggregate line coverage to
                // ~61% (instruction ~55%), so the advisory `continue-on-error` on the CI
                // step was dropped (7c5ae7d). A red here now blocks the merge.
                rule("Overall line coverage floor (APP-36)") {
                    minBound(50)
                }
            }
        }
    }
}
