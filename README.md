# 📱 NFC Pay

> **Tap. Pay. Done.**  
> A production-ready Android contactless payment app built with Jetpack Compose, HCE (Host Card Emulation), and the Monochrome Liquid Glass 2026 design system.

---

## ✨ Features

| Feature | Description |
|---|---|
| 🪙 **NFC HCE** | ISO 7816-4 Host Card Emulation — phone acts as a payment card |
| 💳 **Card Reader** | Reads NFC/IsoDep payment cards via foreground dispatch |
| 💸 **Send by ID** | 2-step flow: 6-digit ID verification → amount with custom numpad |
| 📷 **Dynamic QR** | Time-limited (60s) encrypted QR codes for receiving payments |
| 📊 **Balance Card** | 7-day mini chart, show/hide toggle, multi-wallet tabs |
| 🔐 **Security** | AES-256 session tokens, zero balance on chip, mutual auth |
| 🎨 **Design** | Monochrome Liquid Glass 2026 – pure dark, glass cards, micro-animations |

---

## 🏗️ Tech Stack

```
Language   : Kotlin 1.9.22
UI         : Jetpack Compose + Material3
Navigation : Navigation Compose 2.7.7
State      : ViewModel + StateFlow + collectAsStateWithLifecycle
NFC        : HostApduService (HCE) + NfcAdapter foreground dispatch
QR         : ZXing Core 3.5.3
Build      : Gradle 8.6 + AGP 8.2.2
CI/CD      : GitHub Actions
Min SDK    : 26 (Android 8.0)
Target SDK : 34 (Android 14)
```

---

## 🚀 Quick Start

### Prerequisites
- Android Studio Hedgehog (2023.1.1) or later
- JDK 17
- Android SDK 34
- A physical device with NFC (for HCE testing)

### 1. Clone & open
```bash
git clone https://github.com/YOUR_USERNAME/nfcpay.git
cd nfcpay
```

### 2. Generate Gradle wrapper jar (one-time)
```bash
# Requires Gradle installed locally (e.g. via SDKMAN or Homebrew)
gradle wrapper --gradle-version=8.6
```

### 3. Build debug APK
```bash
./gradlew assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk
```

### 4. Install on device
```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

---

## 🤖 GitHub Actions CI/CD

Every push to `main` or `develop` automatically:

1. Checks out the repository
2. Sets up JDK 17 (Temurin)
3. Installs Gradle 8.6
4. Builds the debug APK
5. Uploads the APK as a workflow artifact (14-day retention)

### Workflow file
`.github/workflows/build.yml`

### Download the built APK
1. Go to **Actions** tab in your GitHub repository  
2. Click the latest workflow run  
3. Download **`nfcpay-debug-{run_number}`** from the Artifacts section

### Release signing (optional)
To build a signed release APK, add these secrets to your GitHub repository:
```
KEYSTORE_BASE64   – base64-encoded .jks file
KEY_ALIAS         – signing key alias
KEY_PASSWORD      – key password
STORE_PASSWORD    – keystore password
```

---

## 📁 Project Structure

```
nfcpay/
├── .github/workflows/build.yml       # CI/CD pipeline
├── app/
│   ├── src/main/
│   │   ├── AndroidManifest.xml       # NFC permissions + HCE service
│   │   ├── java/com/nfcpay/app/
│   │   │   ├── MainActivity.kt       # NFC foreground dispatch host
│   │   │   ├── NfcPayApplication.kt  # App + notification channels
│   │   │   ├── navigation/
│   │   │   │   └── NavGraph.kt       # All routes + transitions
│   │   │   ├── nfc/
│   │   │   │   └── NfcPayService.kt  # HCE HostApduService (ISO 7816-4)
│   │   │   ├── data/models/
│   │   │   │   └── Models.kt         # User, Wallet, Transaction, etc.
│   │   │   ├── viewmodel/
│   │   │   │   └── AppViewModel.kt   # State + business logic
│   │   │   └── ui/
│   │   │       ├── theme/            # Color, Type, Theme (Liquid Glass)
│   │   │       ├── components/       # GlassCard, MorphingButton, Animations
│   │   │       └── screens/          # Splash, Onboarding, Login, Home,
│   │   │                             # Send, NfcPay, Transactions, QR, Profile
│   │   └── res/
│   │       ├── xml/apduservice.xml   # HCE AID definitions
│   │       ├── xml/nfc_tech_filter.xml
│   │       └── values/strings.xml
│   └── build.gradle
├── build.gradle
├── settings.gradle
└── gradle.properties
```

---

## 🎨 Design System – Monochrome Liquid Glass 2026

### Color Palette
| Token | Hex | Usage |
|---|---|---|
| `DeepBackground` | `#0A0A0A` | Main background |
| `MediumBackground` | `#111111` | Cards, containers |
| `SurfaceBackground` | `#1A1A1A` | Buttons, interactive |
| `TextPrimary` | `#FFFFFF` | Headings, balances |
| `TextMuted` | `#A3A3A3` | Labels, hints |
| `ColorSuccess` | `#22C55E` | Incoming, approved |
| `ColorError` | `#EF4444` | Outgoing, failed |
| `ColorPending` | `#F59E0B` | Pending, warning |

### Glass Levels
```kotlin
GlassLevel.LIGHT   // 3% white alpha – dividers
GlassLevel.MEDIUM  // 5% white alpha – main cards
GlassLevel.HEAVY   // 7% white alpha – modals
```

### Key Components
- **`GlassCard`** – semi-transparent card with border
- **`MorphingButton`** – idle → loading → success/error morph
- **`NfcRipples`** – 3-ring staggered NFC animation
- **`MiniLineChart`** – animated 7-day balance sparkline
- **`AnimatedCheckmark`** / **`AnimatedXMark`** – draw-on animations
- **`NumpadKey`** – haptic-feedback numpad for amount entry

---

## 🔒 NFC HCE Architecture

```
Terminal                    Phone (NfcPayService)
   │                              │
   │── SELECT AID F001020304 ────►│
   │◄── FCI Template + 9000 ──────│ (app selected)
   │                              │
   │── GET CHALLENGE (84) ────────►│
   │◄── 8-byte nonce + 9000 ──────│
   │                              │
   │── DEBIT [amount] (D0) ───────►│
   │◄── 16-byte auth token + 9000 ─│ (SHA-256 session token)
   │                              │
   │── (optional) VERIFY PIN (20)─►│
   │◄── 9000 ─────────────────────│
```

> **Security note**: No actual funds are stored on the chip. All balances live server-side. The card holds only an encrypted session token per transaction.

---

## 🧪 Testing NFC HCE

### Physical device (recommended)
1. Enable NFC in Settings
2. Set NFC Pay as default payment app: **Settings → NFC → Contactless payments**
3. Hold phone near a payment terminal or another NFC-enabled phone running an NFC reader app

### Simulate in emulator (limited)
- Android Emulator does not support NFC hardware
- Use `adb shell am broadcast` to simulate intents for basic UI testing

### Test with NFCman reader
Use the companion NFCman reader tool (included in source zip) to act as a terminal and send APDU commands to the HCE service.

---

## 📦 APK Size Breakdown (debug)
| Component | Approximate size |
|---|---|
| Compose UI + Material3 | ~8 MB |
| Kotlin stdlib | ~1.5 MB |
| ZXing QR | ~300 KB |
| App code | ~400 KB |
| **Total** | **~10–12 MB** |

---

## 📄 License

```
Copyright 2026 NFC Pay

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
```

---

*Built with Jetpack Compose · NFC HCE · Monochrome Liquid Glass 2026*
