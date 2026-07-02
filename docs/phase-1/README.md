# Filora — Phase 1 Documentation

Documentation for the Filora native Android file manager (appblish), covering the
Phase-1 milestones **M0–M8**. Phase 1 began as planning artifacts; the app has
since been built out, so this index also links the **as-built** docs.

New here? Start with the [root README](../../README.md) (build & run),
[architecture.md](architecture.md) (how the code is structured), and the
[CHANGELOG](../../CHANGELOG.md) (what shipped).

## As-built reference

- [Architecture (as-built)](architecture.md) — module topology, layering, key seams
- [Localization & RTL](localization-rtl.md) — NFR-7 string-externalization + RTL rules
- [QA regression plan](qa-regression-plan.md) — device/emulator matrix + gate suite
- [Performance & memory hardening](11-performance-memory-hardening.md) — R8, baseline profiles, size budget

Contributor conventions live in [CONTRIBUTING.md](../../CONTRIBUTING.md); the
release changelog in [CHANGELOG.md](../../CHANGELOG.md).

## Planning artifacts

The original planning set (intent at the start of Phase 1 — where it diverges
from shipped code, the as-built docs above are authoritative):

- [00 — Project Plan & Engineering Task Breakdown](00-project-plan.md)
- [01 — Product Requirements Document](01-prd.md)
- [02 — Functional Requirements](02-functional-requirements.md)
- [03 — Non-functional Requirements](03-non-functional-requirements.md)
- [04 — Technical Architecture (planning)](04-technical-architecture.md)
- [05 — Package Structure](05-package-structure.md)
- [06 — Navigation Flow](06-navigation-flow.md)
- [07 — Module Breakdown](07-module-breakdown.md)
- [08 — Development Roadmap](08-development-roadmap.md)
- [09 — Risk Assessment](09-risk-assessment.md)
- [10 — Release Plan](10-release-plan.md)
- [11 — Performance & Memory Hardening](11-performance-memory-hardening.md)

## Design

- [Design docs index](design/README.md) — vision, UX principles, competitive
  analysis, chosen direction (A-blend), and the hi-fi spec.

## Release assets

- [Store listing](release-assets/store-listing.md)
- [Privacy policy](release-assets/privacy-policy.md)
- [Data-safety form](release-assets/data-safety-form.md)
- [Play internal-testing setup](release-assets/play-internal-testing-setup.md) — owner runbook for the beta track
- [Beta release notes & tester onboarding](release-assets/beta-release-notes.md) — "What's new" + join/install guide
