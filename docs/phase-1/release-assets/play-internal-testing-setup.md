# Play Console — Internal Testing Track Setup (T175 / APP-181)

**Status:** Runbook ready · owner action required · **Last updated:** 2026-07-02
**Owner (execution):** Human owner (holds the Google Play developer-account relationship)
**Drives / verifies:** Chief of Staff (APP-181)

This is the release-infra gate that lets the signed AAB (T176 / APP-180) be uploaded
and distributed to beta testers. It is **owner-gated**: creating a Play Console app
entry requires a Google Play **Developer account** (login, one-time $25 fee, identity
verification) that only the human owner can stand up. Everything the agent side can
decide or pre-wire is already recorded below so the owner's work is menu-clicking, not
research.

Companion runbook: **APP-177** (Firebase + release **upload keystore** + CI secrets).
The upload keystore generated there is the **upload key** used by Play App Signing here.

---

## 1. Decisions recorded (agent-side, no owner action)

| Item | Decision | Rationale |
|------|----------|-----------|
| **Package id (application id)** | `com.appblish.filora` | The **`standard`** (Play-default, least-privilege) flavor. This is the artifact uploaded to Play. Matches `app/build.gradle.kts` `defaultConfig.applicationId`. |
| **`fullaccess` flavor** | **NOT** distributed on Play in v1 | `com.appblish.filora.fullaccess` requests `MANAGE_EXTERNAL_STORAGE`, which needs a special Play declaration + review. Keep it side-load / out-of-track for v1. |
| **Artifact to upload** | `bundleStandardRelease` → `.aab` | R8 + resource shrink + baseline profile baked in (see release-plan §3). |
| **versionCode / versionName** | `1` / `0.1.0` | Beta seed; `versionCode` increments monotonically per upload. |
| **Play App Signing** | **ENROLL** (recommended / default for new apps) | Google holds the **app signing key**; we upload with the **upload key** from APP-177. Enables key rotation, smaller downloads, and protects us from losing the signing key. |
| **Track** | **Internal testing** | Up to 100 testers, no Google review latency, instant availability — right for M17 beta. |

**Play App Signing enrollment — the concrete choice at upload time:**
When you upload the first AAB, Play offers to *generate* an app signing key or *use
your own*. Choose **"Let Google create and manage my app signing key"** (the default).
Our `FILORA_RELEASE_*` key (APP-177) is then registered as the **upload key** — it
only signs uploads, not what users install. Nothing to change in `app/build.gradle.kts`.

---

## 2. Owner runbook — Play Console

> Prereq: a **Google Play Developer account** on the Google account that will own the
> app. If one does not exist: https://play.google.com/console/signup — $25 one-time,
> identity verification can take **up to 48h**, so start this first (longest lead time).

1. **Create the app** — Play Console → *All apps* → **Create app**.
   - App name: **Filora**
   - Default language: **English (United States)**
   - App or game: **App** · Free or paid: **Free**
   - Confirm the Developer Program & US export declarations.
   - (Package id is bound at first AAB upload, not here — it will be `com.appblish.filora`.)

2. **Internal testing track** — *Testing → Internal testing*.
   - **Create a release** (or leave empty for now; T176/T180 uploads the AAB).
   - **Testers** tab → **Create email list** → name it `filora-beta` → add tester
     emails (Google accounts). Up to 100. Save.
   - Copy the **join URL** (`https://play.google.com/apps/testing/com.appblish.filora`)
     and share it with testers once a release is live.

3. **Play App Signing** — accept **Google-generated app signing key** on first upload
   (see §1). No further action.

4. **Minimum store presence to activate internal testing** (Play requires these before
   an internal release can go live — content is already authored in this folder):
   - **App content / Data safety** → answers in [`data-safety-form.md`](data-safety-form.md)
     (declares *no data collected / no data shared*).
   - **Privacy policy URL** → host [`privacy-policy.md`](privacy-policy.md) and paste the URL.
   - **Content rating** questionnaire → per [`store-listing.md`](store-listing.md).
   - **Store listing** (short/full description, icon, feature graphic) → [`store-listing.md`](store-listing.md).
     *Internal testing is lenient on graphics; text + data-safety + rating are the hard gates.*

---

## 3. What this unblocks

- **T176 / APP-180** — signed AAB build. Can build in parallel; only the *upload*
  step depends on the app entry existing.
- **T179 / APP-178, T180 / APP-179** — beta distribution to testers.

Per the parent (APP-37 M17), the AAB work should **not stall** waiting on the Play
account — the account/track setup runs concurrently with T176.

---

## 4. Acceptance checklist (CoS verifies on owner confirmation)

- [ ] Google Play Developer account active on the owner's Google account.
- [ ] App **Filora** created; package id resolves to `com.appblish.filora` on first upload.
- [ ] Internal testing track exists with a `filora-beta` tester email list.
- [ ] Play App Signing enrollment = Google-managed app signing key + our upload key.
- [ ] Data-safety, privacy-policy URL, and content rating submitted.
