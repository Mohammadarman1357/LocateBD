
# 📍 LocateBD

### Know Your Numbers. Stay Connected.

**LocateBD** is a privacy-first native Android application built specifically for Bangladesh. It combines Bangladeshi phone number intelligence, community-powered caller identification, spam detection, and consent-based real-time GPS location sharing in one modern mobile experience.

Built with **Kotlin, Jetpack Compose, Material 3, Firebase, and modern Android technologies**.

<p align="center">
  <a href="https://github.com/Mohammadarman1357/LocateBD">
    <img src="https://img.shields.io/badge/GitHub-LocateBD-181717?style=for-the-badge&logo=github" alt="GitHub Repository"/>
  </a>
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android"/>
  <img src="https://img.shields.io/badge/Language-Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin"/>
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose"/>
</p>

<p align="center">
  <a href="https://drive.google.com/uc?export=download&id=1myhghQMEqeK8AidwC_aFSh0a5glHQx3X">
    <img src="https://img.shields.io/badge/Download-LocateBD%20APK-2EA44F?style=for-the-badge&logo=android&logoColor=white" alt="Download LocateBD APK"/>
  </a>
</p>

---

## ✨ Features

### 📱 1. Bangladesh Phone Number Intelligence

- Supports Bangladeshi mobile number formats.
- Automatic phone number normalization.
- Country and country code identification.
- Original mobile operator allocation detection.
- Number validity checking.
- Public business information lookup.
- Community caller information.
- Search history and saved numbers.

**Supported formats:**
- `+8801XXXXXXXXX`
- `8801XXXXXXXXX`
- `01XXXXXXXXX`

### 📞 2. Caller Identification

- Community caller identification.
- Public business directory.
- Caller categorization.
- Suspicious caller reports.
- User-submitted caller information.
- Report accuracy voting.
- Outdated information reporting.
- Optional Android Call Screening integration.

### 🛡️ 3. Spam Detection

- Spam number lookup.
- Community-based spam reports.
- Fraud and scam classifications.
- Suspicious caller indicators.
- Risk classification.
- Community report history.
- Submit new spam reports.

Risk indicators are based on available reports and are not guaranteed proof of fraud or safety.

### 📍 4. Consent-Based Live Location Sharing

- Create location-sharing invitations.
- Share invitations through secure links.
- Accept or reject location requests.
- Real-time GPS location updates.
- Interactive map visualization.
- Location accuracy information.
- Session expiration.
- Immediate location-sharing revocation.
- Active and expired session management.
- Foreground location service.

**Available sharing durations:**
- 15 minutes.
- 30 minutes.
- 1 hour.
- 4 hours.

**Privacy first:** A phone number alone cannot reveal someone's live GPS location. The recipient must explicitly approve location sharing and grant the necessary Android location permission.

### 🗺️ 5. Interactive Bangladesh Map

- Bangladesh map visualization.
- Live location markers.
- Location accuracy indicators.
- Smooth map interactions.
- Location-sharing session status.
- Map navigation and zoom controls.

Only authorized location-sharing sessions can expose live GPS coordinates.

### 🔐 6. Authentication & Account Security

- Google Sign-In.
- Passwordless authentication using Android Credential Manager.
- Firebase Authentication.
- Secure account sessions.
- Optional biometric application lock.
- Android BiometricPrompt integration.
- Profile management.

### 🌙 7. Modern User Experience

- Premium dark mode.
- Clean light mode.
- System theme support.
- Modern Material 3 interface.
- Jetpack Compose UI.
- Smooth native animations.
- Responsive Android layouts.
- English and Bangla localization.
- Offline caching.
- Reduced motion preference.
- Demo Showcase Mode.

### 🔔 8. Notifications

- Location invitations.
- Location-sharing updates.
- Session expiration.
- Caller report updates.
- Security notifications.

### ⚙️ 9. Admin Moderation Workspace

- Review community reports.
- Moderate caller submissions.
- Review business listings.
- Manage flagged information.
- Review moderation activity.
- Maintain audit logs.

Administrative moderation does not provide access to users' private GPS location sessions.

---

## 🛠️ Technology Stack

| Category | Technology |
|---|---|
| Programming Language | Kotlin |
| Platform | Native Android |
| UI Framework | Jetpack Compose |
| Design System | Material 3 |
| Architecture | MVVM |
| Backend Services | Firebase |
| Authentication | Firebase Authentication |
| Database | Cloud Firestore |
| Local Database | Room |
| Preferences | Jetpack DataStore |
| Google Authentication | Credential Manager |
| Biometric Security | AndroidX Biometric |
| Location Services | Google Play Services Location |
| Async Operations | Kotlin Coroutines & Flow |
| Image Loading | Coil |
| Navigation | Navigation Compose |
| Build System | Gradle |

---

## 🏗️ Project Architecture

LocateBD follows a modular Android architecture designed for maintainability, scalability, and separation of responsibilities.

```text
LocateBD/
│
├── app/
│   └── src/
│       └── main/
│           ├── java/
│           │   └── com/
│           │       └── aistudio/
│           │           └── locatebd/
│           │               └── qxtmrz/
│           │                   ├── core/
│           │                   ├── data/
│           │                   ├── domain/
│           │                   ├── feature/
│           │                   ├── service/
│           │                   ├── ui/
│           │                   ├── MainActivity.kt
│           │                   └── LocateBDApplication.kt
│           │
│           └── res/
│
├── gradle/
│   └── libs.versions.toml
│
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── .env.example
├── .gitignore
└── README.md
```

*The structure above illustrates the intended architectural organization; individual directories may vary with implementation.*

---

## 🚀 Getting Started

### Prerequisites

- Android Studio.
- JDK version required by the configured Gradle toolchain.
- Android SDK.
- Git.
- Physical Android device or Android Emulator.

### 1. Clone the Repository

```bash
git clone https://github.com/Mohammadarman1357/LocateBD.git
```

### 2. Open the Project

Open Android Studio and select:

```text
File → Open → LocateBD
```

Wait for Gradle synchronization to complete.

### 3. Configure Firebase

1. Open the [Firebase Console](https://console.firebase.google.com/).
2. Create a Firebase project.
3. Register an Android application using the application ID:

```text
com.aistudio.locatebd.qxtmrz
```

4. Download `google-services.json`.
5. Place the file inside the `app/` directory.

```text
LocateBD/
└── app/
    └── google-services.json
```

6. Enable Firebase Authentication.
7. Configure Google Sign-In.
8. Enable Cloud Firestore.
9. Configure appropriate Firestore security rules.

For Google Sign-In, configure the required SHA-1/SHA-256 fingerprints and OAuth credentials in Firebase.

**Important:** Never commit private credentials, service account keys, or sensitive configuration files to GitHub.

### 4. Configure Environment Variables

If the corresponding integration uses the provided `.env.example`, copy it and configure the required values.

Linux/macOS:

```bash
cp .env.example .env
```

Windows PowerShell:

```powershell
Copy-Item .env.example .env
```

### 5. Build the Application

Linux/macOS:

```bash
./gradlew build
```

Windows:

```bash
gradlew.bat build
```

### 6. Run the Application

Connect an Android device with USB debugging enabled or start an emulator.

```bash
./gradlew :app:installDebug
```

Alternatively, press the **Run** button in Android Studio.

---

## 🧪 Testing

Run unit tests:

```bash
./gradlew :app:testDebugUnitTest
```

Run Android instrumentation tests:

```bash
./gradlew :app:connectedDebugAndroidTest
```

Build the debug APK:

```bash
./gradlew :app:assembleDebug
```

Generated APK location:

```text
app/build/outputs/apk/debug/app-debug.apk
```

---

## 📦 Release Build

Generate a release Android App Bundle:

```bash
./gradlew :app:bundleRelease
```

Configure release signing credentials securely.

Never upload your private keystore or signing credentials to GitHub.

---

## 🔒 Privacy & Security

LocateBD is designed around privacy, transparency, and user consent.

### Privacy Principles

- No covert location tracking.
- No unauthorized GPS access.
- No private telecom subscriber database access.
- No automatic contact-list uploads.
- No unnecessary call-log permissions.
- Explicit location-sharing approval.
- Immediate sharing revocation.
- Secure invitation tokens.
- Session expiration.
- Restricted access to private location information.

### Mobile Number Portability (MNP)

Bangladesh supports Mobile Number Portability.

Therefore, prefix-based operator information represents the original number allocation, not necessarily the current operator.

### Location Privacy

Phone-number lookup never reveals someone's actual GPS coordinates.

Live location sharing requires:

1. A valid invitation.
2. Explicit recipient approval.
3. Android location permission.
4. An active sharing session.

Users can stop sharing whenever they want.

---

## 🌐 Bangladesh Operator Prefix Reference

| Prefix | Original Operator Allocation |
|---|---|
| 013 | Grameenphone |
| 017 | Grameenphone |
| 014 | Banglalink |
| 019 | Banglalink |
| 016 | Robi / Airtel |
| 018 | Robi |
| 015 | Teletalk |

*This reference represents original prefix allocations. Mobile Number Portability may change the current operator.*

---

## 🗺️ Future Development

Potential improvements:

- Enhanced caller intelligence.
- Expanded verified business directory.
- Improved spam detection.
- More advanced location-sharing controls.
- Better map experiences.
- Improved notification delivery.
- Additional security features.
- More comprehensive moderation tools.
- Further localization.
- Performance optimization.

---

## 🤝 Contributing

Contributions, suggestions, and bug reports are welcome.

1. Fork the repository.
2. Create a new branch.
3. Make your changes.
4. Test your implementation.
5. Submit a pull request.

```bash
git checkout -b feature/your-feature-name
```

Please keep contributions focused, maintainable, secure, and consistent with the existing architecture.

---

## ⚠️ Disclaimer

LocateBD is an independent software project.

It is not affiliated with or officially endorsed by Grameenphone, Robi, Airtel, Banglalink, Teletalk, or any Bangladesh telecommunications operator.

Phone-number intelligence is limited to legitimately available numbering information, public business information, and community-submitted reports.

LocateBD does not provide unauthorized subscriber identity lookup, mobile network tower tracking, or covert GPS tracking.

All location-sharing functionality is intended for voluntary, consent-based use.

---

## 👨‍💻 Developer

**Developed by Mohammad Arman**

- GitHub: [@Mohammadarman1357](https://github.com/Mohammadarman1357)
- Project Repository: [LocateBD](https://github.com/Mohammadarman1357/LocateBD)

---

## 📄 License

No license has been specified yet.

Unless a license is added to this repository, all rights are reserved by the copyright holder. Please contact the repository owner before redistributing or using the source code outside the permissions granted by GitHub.

---

<p align="center">
  <strong>LocateBD — Know Your Numbers. Stay Connected.</strong>
  <br/>
  Built with ❤️ for Bangladesh.
</p>
