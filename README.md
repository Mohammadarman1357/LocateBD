# LocateBD

**Know Your Numbers. Stay Connected.**

LocateBD is a native Android application (Kotlin, Jetpack Compose, Material 3, Firebase Firestore, Credential Manager) built for Bangladesh mobile number intelligence, community caller identification, spam detection, and consent-based live GPS location sharing.

## Privacy & Safety Guarantees
- **No Covert Tracking:** Phone number lookup **never** exposes a caller's physical GPS location, private identity, or telecom subscriber details.
- **Explicit Consent Location Sharing:** Live GPS sharing uses cryptographically random invitation tokens (`locatebd://invite/{token}`) and requires explicit recipient acceptance, foreground service visibility, and instant revocation.
- **MNP Transparency:** Operator identification reflects original BTRC prefix allocations (`013/017` Grameenphone, `014/019` Banglalink, `016` Robi/Airtel, `018` Robi, `015` Teletalk) and clearly notes Mobile Number Portability (MNP).
- **Play-Compliant Call Screening:** Optional incoming call identification uses Android's official `CallScreeningService` (`RoleManager.ROLE_CALL_SCREENING`) without `READ_CALL_LOG` or `READ_CONTACTS`.

## Key Features
1. **Bangladesh Number Intelligence:** Validates and normalizes `+8801XXXXXXXXX`, `8801XXXXXXXXX`, and `01XXXXXXXXX` formats, maps operator prefixes, checks verified businesses, and calculates community risk scores.
2. **Community Caller Reports & Business Directory:** Submit categorized caller reports, vote on accuracy, flag outdated/inaccurate reports, and look up verified Bangladesh public services/businesses.
3. **Consent-Based Live Location Sharing:** Create timed share links (15m / 30m / 1h / 4h), approve/reject requests, stream foreground GPS updates via `FusedLocationProviderClient` with `LocationManager` fallback, and view shared locations on an interactive Mercator-projected Bangladesh map.
4. **Google Sign-In, Biometric Lock & Localization:** Passwordless Google Sign-In via Jetpack `CredentialManager`, optional `BiometricPrompt` lock, offline Room caching, Dark/Light/System themes, Demo Mode, and full English / বাংলা (`bn`) localization.
5. **Admin Moderation Workspace:** Bootstrapped moderator tools for reviewing flagged reports, approving business listings, and managing audit logs — strictly excluded from reading private GPS location sessions.

## Building & Running
- **Run Unit & Robolectric Tests:**
  ```bash
  ./gradlew :app:testDebugUnitTest
  ```
- **Build Debug APK:**
  ```bash
  ./gradlew :app:assembleDebug
  ```
- **Build Release App Bundle (AAB):**
  ```bash
  ./gradlew :app:bundleRelease
  ```
  (Set `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` environment variables for release signing.)
