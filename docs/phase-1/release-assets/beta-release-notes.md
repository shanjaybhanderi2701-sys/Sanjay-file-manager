# Filora — Internal Beta: Release Notes & Tester Onboarding (T179 / APP-183)

**Status:** Draft ready · **build-specific fields pending signed AAB (T176 / APP-182)** · **Last updated:** 2026-07-02
**Owner:** Technical Writer (APP-183) · **Reviews:** PM
**Track:** Play Console **Internal testing** (up to 100 testers) — see
[`play-internal-testing-setup.md`](play-internal-testing-setup.md).

This document is the source for (a) the **Play Console "What's new"** text and
(b) the **tester onboarding** message sent with the join link. Everything here is
build-independent except the fields tagged **⟨FILL ON BUILD⟩**, which are filled
once the signed AAB is uploaded (T176/APP-182) and beta triage has run.

---

## Part 1 — Beta release notes ("What's new")

> **Filora — Internal Beta (v0.1.0, build ⟨FILL ON BUILD: versionCode⟩)**
>
> Thanks for testing Filora, a fast, private, native file manager for Android.
> This first beta covers the full end-to-end app. Please focus your testing on
> the flows below and tell us what breaks — in-app **Settings → Send feedback**
> attaches your device and build info automatically.

### What's new in this build

- Complete file manager: **Home** dashboard, **Browse**, **Search**, **Media**
  hubs, **Storage** insight, **Favorites**, and **Settings**.
- Private by default: ships as the least-privilege **standard** build — no
  all-files access, no data collected or shared.
- ⟨FILL ON BUILD: any build-specific changes since the previous internal build;
  for the first build, "Initial internal beta."⟩

### What to test (P0 flows)

Please exercise each of these and report anything that crashes, hangs, loses
data, or looks wrong:

1. **Browse** — open folders (list *and* grid), sort, toggle hidden files,
   pull-to-refresh.
2. **File operations** — multi-select, then **create folder, rename, delete,
   copy, move** (try a name collision to see the skip / replace / keep-both
   prompt), and **share**. Confirm copy/move progress shows and completes.
3. **Search** — type a query, apply and remove **type / size / date** filters,
   tap a result and confirm it opens its location.
4. **Media** — open the category hubs (images, video, audio, docs…), confirm
   thumbnails load, open the detail grid, and **open / play / share** an item.
5. **Storage** — check per-volume used/free and the by-category breakdown; open
   **Largest files** and try open / share / delete.
6. **Favorites** — pin a file and a folder from Browse and Media; confirm they
   appear on the **Home** strip and unpin works.
7. **Archives** — **compress** files to a ZIP and **extract** a ZIP; confirm
   background progress.
8. **Settings** — change **theme, dynamic color, default layout, sort order, and
   hidden-file** preference; confirm each applies immediately and survives a
   restart.
9. **Permissions** — first-run media/storage permission prompt; confirm the app
   behaves gracefully if you **deny** and can recover from the settings deep-link.
10. **Localization / RTL** — switch the device to **Arabic** and confirm the UI
    mirrors correctly and strings are translated.

### Known issues

- Physical-device QA is deferred to v1.1; this beta is validated on the CI
  emulator matrix (API 30 / API 35 phone / API 35 tablet). Behavior on specific
  OEM devices is exactly what we need beta feedback on.
- ⟨FILL ON BUILD: triage-confirmed known issues from the beta bug backlog — see
  the Beta Bug Triage Process (APP-37). Leave "None known at release" if empty.⟩

### How to report a bug

- **Preferred:** in-app **Settings → Send feedback**. This opens a prefilled email
  to `filora-beta@appblish.com` with a non-PII footer (app/build version, device
  model, Android version, locale) that our triage process parses — please keep
  that footer and add your description above it.
- Include **steps to reproduce**, what you **expected**, and what **happened**;
  attach a screenshot if you can.
- Reports are handled via the **Beta Bug Triage Process** (see
  [APP-37](/APP/issues/APP-37)); the in-app feedback channel is T177 / APP-176.

---

## Part 2 — Tester onboarding guide

A short guide to send testers alongside the internal-track join link.

### 1. Join the internal test

1. Make sure the **Google account** on your phone is one we added to the tester
   list (`filora-beta`). If you're not sure, reply to the invite with your Gmail.
2. Open the **join link** on that device:
   `https://play.google.com/apps/testing/com.appblish.filora`
   ⟨FILL ON BUILD: confirm/replace with the exact opt-in URL Play shows once the
   first release is live on the internal track.⟩
3. Tap **Become a tester** / **Accept invite**.

### 2. Install

1. From the same page, tap **Download it on Google Play** (or open Filora's Play
   listing — it will show *"You're a tester"*).
2. Install **Filora** and open it. You'll land on the **Home** dashboard.
3. Updates arrive automatically through Play as new beta builds ship (it can take
   a little while for a new build to propagate to your account).

### 3. Grant permissions

- On first use Filora asks for **media / storage** access so it can list your
  files. Grant it to test the full app. If you deny, Filora still opens and shows
  you how to re-enable access from settings — testing that path is useful too.
- Filora's Play build **never** requests all-files access.

### 4. Crash reporting & analytics

- Filora includes crash reporting so we catch beta crashes automatically; there's
  nothing to turn on. ⟨FILL ON BUILD: if the build exposes an in-app analytics /
  crash opt-in toggle, state where it lives and the default.⟩
- No personal data is collected or shared — see the
  [privacy policy](privacy-policy.md) and [data-safety form](data-safety-form.md).

### 5. Send feedback

- Use **Settings → Send feedback** in the app (see "How to report a bug" above).
  It's the fastest way to get us a report with the device/build context attached.

### 6. Leave the beta (optional)

- Open the join link and tap **Leave the program**, or leave via the Play Store
  app under your account's testing settings. You can rejoin any time.

---

### Publication checklist (Technical Writer, on unblock)

- [ ] Signed AAB uploaded to the internal track (T176 / APP-182) — read the final
      `versionCode`.
- [ ] Fill every **⟨FILL ON BUILD⟩** field above.
- [ ] Paste "Part 1 → What's new in this build" into Play Console → Internal
      testing → release notes.
- [ ] Send "Part 2" + the confirmed join link to the `filora-beta` tester list.
- [ ] PM review, then close APP-183.
