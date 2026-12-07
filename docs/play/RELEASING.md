# Releasing MicroMind on Google Play

## Build

1. Merge everything for the release into `main`, including a `## <version>` section in `CHANGELOG.md` that says what changed for players. Name new games and features; never just "bug fixes". Keep it under 500 characters, because the same text becomes Play's "What's new". The workflow stops if the section is missing or too long (check with `tools/release-notes.sh <version> /tmp/notes`).
2. Run the **Release** workflow (Actions > Release > Run workflow) with `version`, for example `1.0.0`. Or push a tag `v1.0.0`.
3. It runs core tests and release lint, then builds a signed APK and AAB. It publishes a GitHub release with the CHANGELOG notes and:
   - `MicroMind-<version>.aab`: upload this to Play.
   - `MicroMind-<version>-mapping.txt`: upload it to Play with the bundle (App bundle explorer > Downloads > ReTrace mapping file), so crash traces are readable.
   - `MicroMind-<version>.apk`: for sideloading and testers outside Play.

Versioning: `versionName` comes from the version input or tag. `versionCode` is the workflow run number, so it only goes up. If `release.yml` is ever renamed or recreated, its run numbers restart: add a fixed offset to `VERSION_CODE` above the last code on Play.

## Automatic upload to Play internal testing

When the repository variables `GCP_WORKLOAD_IDENTITY_PROVIDER` and `PLAY_SERVICE_ACCOUNT` are set, every published release (a `version` input or a `v*` tag) also uploads the AAB and mapping file to the **internal testing** track. Builds without a version, or signed with the debug key, are never uploaded.

No key file is stored anywhere. GitHub signs in to Google Cloud with Workload Identity Federation: Google trusts a short-lived token that GitHub issues for this repository only.

One-time setup:

1. Google Cloud Console: create a project, then enable **Google Play Android Developer API** (APIs and services > Library).
2. Open **Cloud Shell** (the `>_` icon at the top right) and run, replacing `PROJECT_ID`:

   ```bash
   PROJECT_ID=your-project-id
   REPO=nikhil914/Micro-challalange-app
   gcloud config set project "$PROJECT_ID"
   PROJECT_NUMBER=$(gcloud projects describe "$PROJECT_ID" --format='value(projectNumber)')

   gcloud iam service-accounts create play-upload --display-name="Play upload"
   gcloud iam workload-identity-pools create github --location=global --display-name="GitHub"
   gcloud iam workload-identity-pools providers create-oidc github \
     --location=global --workload-identity-pool=github \
     --issuer-uri="https://token.actions.githubusercontent.com" \
     --attribute-mapping="google.subject=assertion.sub,attribute.repository=assertion.repository" \
     --attribute-condition="assertion.repository=='$REPO'"
   gcloud iam service-accounts add-iam-policy-binding \
     "play-upload@$PROJECT_ID.iam.gserviceaccount.com" \
     --role=roles/iam.workloadIdentityUser \
     --member="principalSet://iam.googleapis.com/projects/$PROJECT_NUMBER/locations/global/workloadIdentityPools/github/attribute.repository/$REPO"

   echo "GCP_WORKLOAD_IDENTITY_PROVIDER=projects/$PROJECT_NUMBER/locations/global/workloadIdentityPools/github/providers/github"
   echo "PLAY_SERVICE_ACCOUNT=play-upload@$PROJECT_ID.iam.gserviceaccount.com"
   ```

3. Play Console > Users and permissions > Invite new users: paste the `PLAY_SERVICE_ACCOUNT` email. Under **App permissions**, add MicroMind and allow **Release apps to testing tracks**. Invite.
4. GitHub: repo Settings > Secrets and variables > Actions > **Variables** tab > add `GCP_WORKLOAD_IDENTITY_PROVIDER` and `PLAY_SERVICE_ACCOUNT` with the two values printed above. They are not secret.

Play only accepts API uploads after the app has a first bundle uploaded by hand, which is already done. Promoting a build from internal to closed testing or production stays a manual step in Play Console.

## Signing

- Play App Signing is mandatory. On the first upload, let Google create and hold the app signing key.
- The CI keystore (secret `SIGNING_KEYSTORE_BASE64`) becomes the **upload key**.
- Keep a backup of the keystore file and its passwords outside GitHub (password manager plus an offline copy).
- If the upload key is lost or leaked: Play Console > Test and release > App integrity > App signing > Request upload key reset. Generate a new keystore, update the four `SIGNING_*` secrets, and wait for Google to approve the reset (usually a few days).

## Tracks

1. **Internal testing** (no review, up to 100 testers): upload the first AAB here. Check that it installs from Play, read the pre-launch report and fix what it finds.
2. **Closed testing**: required before production for personal developer accounts created after 13 November 2023. At least **12 testers must stay opted in for 14 days in a row**. Then apply for production access (Dashboard). Google's review of that application takes about 7 days.
3. **Production** with a staged rollout: 5%, then 20%, 50%, 100%, waiting at least 48 hours at each step.

### Halt rule

Halt the rollout (Release > Production > Halt rollout) if any of these happen:

- User-perceived crash rate above 1% or ANR rate above 0.47% in Android vitals.
- A new crash cluster in the top 3.
- A spike of 1-star reviews about the same problem.

Fix, bump the version, and start again at 5%.

## Closed test plan

- Recruit 15 or more testers (a few spare, because anyone who opts out breaks the 14-day count). Use a Google Group as the tester list so adding people is one step.
- Share the opt-in link from Closed testing > Testers.
- Ask each tester to install from Play, play at least once a day for the first few days, and stay opted in for the full 14 days.
- Feedback form (Google Forms) questions:
  1. Phone or tablet model and Android version.
  2. Which games felt unfair, too hard or too easy?
  3. Did anything crash, freeze or look broken? Which screen?
  4. Did vibration and sound work? Were they too much?
  5. Was anything hard to read or tap?
  6. Would you keep it installed? Why or why not?
- Ship at least one update during the test that fixes what testers report. It shows Google the test was real.

## Before every release

- Store listing, Data safety and declarations still match the app (`docs/play/`).
- No new permission in the merged manifest (Android Studio > Merged Manifest, or the APK Analyzer).
- Native libraries are 16 KB aligned (APK Analyzer shows a warning if not).
- Release notes written.
