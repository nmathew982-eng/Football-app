# Installing Matchroom on Your Android Phone (Free, No PC Needed)

This project includes a free GitHub Actions workflow (`.github/workflows/release-apk.yml`) that builds a signed, directly downloadable `Matchroom-release.apk` in the cloud.

## 1. Push This Project to GitHub
1. Tap the **GitHub** button in AI Studio chat (or open your AI Studio GitHub menu).
2. Sign in to a free GitHub account (create one on your phone browser if needed).
3. Push this project to a new repository (public or private — GitHub Actions is free for public repos and includes 2,000 free Linux minutes/month for private repos).

## 2. Wait for the Cloud Build
1. Open your repository on GitHub in your phone browser or the GitHub mobile app.
2. Go to the **Actions** tab and open the **Build Release APK** run.
3. Wait a few minutes until it turns green (you can also tap **Run workflow** anytime to trigger a new build manually).

> If the release publishing step asks for permission, open **Settings → Actions → General → Workflow permissions**, select **Read and write permissions**, save, and re-run the workflow.

## 3. Download the APK Directly (No Unzipping)
1. On your repository page, open **Releases** (tap **Latest** / **Matchroom Latest Release**).
2. Under **Assets**, tap **`Matchroom-release.apk`** to download the `.apk` directly to your phone.

*(A backup copy is also saved under **Actions → Artifacts → Matchroom-release-apk**, though GitHub downloads artifacts as a `.zip`.)*

## 4. Install & Share
1. Tap the downloaded **`Matchroom-release.apk`** notification or open it from your **Files / Downloads** app.
2. If Android asks, enable **Install unknown apps** for Chrome/your browser.
3. If Play Protect shows an unrecognized app notice, tap **More details → Install anyway** (normal for self-distributed APKs not yet on Google Play).
4. Open **Matchroom** — instant demo mode is the default, so you and anyone you share the link or APK with can jump right in with no login required.

## Optional: Upgrade-Safe Signing & Google Sign-In Later
- **Seamless updates without uninstalling:** Without secrets configured, each cloud build generates a fresh temporary signing key (`alias: upload`), so Android will ask you to uninstall the old copy before installing a newer build. Whenever you want permanent signing for seamless updates, add these three secrets under **Settings → Secrets and variables → Actions** using a `.jks` keystore with alias `upload`:
  - `RELEASE_KEYSTORE_BASE64` (base64-encoded `.jks` file)
  - `RELEASE_STORE_PASSWORD`
  - `RELEASE_KEY_PASSWORD`
- **Google Sign-In note:** The bundled `app/google-services.json` matches the AI Studio debug certificate SHA-1. Default instant demo mode works completely offline/standalone without it. If you ever want the optional Google Sign-In button to work inside your shared release APK, register your permanent release keystore's SHA-1 fingerprint in Firebase Console.
