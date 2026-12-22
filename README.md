# 🛡️ Tether — Android Anti-Theft & Offline BLE Radar Tracking

[![Download APK](https://img.shields.io/badge/Download-Latest%20APK-00C853?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Shah99r/Tether/releases/latest)
[![Android SDK](https://img.shields.io/badge/Android-API%2026%2B%20(8.0%2B)-07C160?style=for-the-badge&logo=android)](https://developer.android.com)

---

### 📱 Quick APK Download

> **[📲 Click Here to Download Latest Tether APK (GitHub Releases)](https://github.com/Shah99r/Tether/releases/latest)**  
> **[📦 Alternative Direct Download (GitHub Releases Page)](https://github.com/Shah99r/Tether/releases)**  
> *Directly installable on any Android phone running Android 8.0 (API 26) up to Android 14+ (API 34).*

---

## 📌 About Tether

**Tether** is an advanced, privacy-focused Android anti-theft, remote device command-and-control, and offline proximity tracking solution. Designed to keep your Android device secure even when disconnected from cellular networks or Wi-Fi, Tether continuously broadcasts a low-energy Bluetooth beacon and empowers a secondary phone running Tether to perform real-time, 360° compass radar tracking directly to the missing device.

In addition to offline BLE radar capabilities, Tether provides full remote SMS control for locating, triggering high-decibel sirens, locking screens, taking intruder selfies, and performing factory resets if a device is lost or stolen.

---

## ✨ Key Features

### 📡 1. Offline BLE Proximity & Radar Tracking
* **Continuous BLE Beacon Broadcaster (`BleBeaconService`)**: Low-power, persistent background Bluetooth Low Energy advertising using `connectedDevice` foreground service type, broadcasting unique 128-bit service UUIDs (`0000FE9F-0000-1000-8000-00805F9B34FB`) even when the screen is locked.
* **Background Device Discovery Prompt (`BleScannerHelper`)**: Nearby secondary devices running Tether automatically detect broadcasting beacons and prompt the owner (**"Nearby Tether Device Detected! Tap to Locate"**).
* **Live Compass Radar (`BleRadarActivity`)**:
  * **Exponential Moving Average (EMA) RSSI Smoothing**: `smoothedRssi = 0.3 * rawRssi + 0.7 * smoothedRssi` for stable signal tracking.
  * **Estimated Distance & Proximity Zones**:
    * 🟢 **Immediate (< 1.5m)** — Emerald Green
    * 🟡 **Near (1.5m – 5m)** — Amber/Yellow
    * 🔵 **Far (> 5m)** — Slate/Blue
  * **360° Sensor-Assisted Directional Arrow**: Combines device magnetometer & accelerometer (`SensorManager`) with peak BLE RSSI sector tracking to rotate a live vector arrow (`ivCompassArrow`) pointing toward the physical location of the target device as you turn and walk.
  * **Accelerating Haptic Pulses**: Subtle vibration feedback that speeds up as you approach the lost phone (`smoothedRssi > -60 dBm`).
  * **Remote Siren Trigger**: Dispatches an instant remote alarm command directly from the radar interface.

### 📱 2. Remote SMS Command & Control System
Execute anti-theft commands remotely from any phone by sending an SMS prefixed with your custom 6-digit Protection PIN to the target device:

| Command | Action |
| :--- | :--- |
| `[PIN] locate` | Returns precise GPS & network location fix with a Google Maps URL. |
| `[PIN] alarm` | Triggers a continuous max-volume siren (bypasses silent & DND modes). |
| `[PIN] stop` | Silences an active alarm or siren. |
| `[PIN] lock [passcode]` | Locks device screen immediately (+ optional new screen lock passcode). |
| `[PIN] wipe` | Performs remote factory reset / device data wipe via Device Admin. |
| `[PIN] photo` | Captures a silent selfie from the front camera and sends result log. |
| `[PIN] info` | Generates detailed report on battery %, SIM card state, carrier, and admin mode. |
| `[PIN] hide` | Hides app launcher icon from app drawer (`activity-alias` mode). |
| `[PIN] show` | Restores app launcher icon to app drawer. |
| `[PIN] ring` | Restores normal ringer profile volume. |

### 🔐 3. SIM Swap & Reboot Protection
* **Automatic SIM Signature Hashing**: Calculates cryptographic hash signatures of the SIM slot & carrier parameters (`SimChangeReceiver`).
* **Instant SIM Alert SMS**: If an unauthorized SIM card is inserted into the stolen phone, Tether automatically sends an emergency alert SMS with carrier & line details to your pre-configured Trusted Number.
* **Boot Auto-Start**: Automatically restarts background monitoring & BLE beacon broadcasting on `BOOT_COMPLETED` and `SIM_CARD_STATE_CHANGED`.

### 📸 4. Intruder Selfie & SQLite Security Audit Trail
* **Intruder Detection**: Captures a front-camera selfie when 3 incorrect PIN attempts occur on the app lock screen or via failed SMS commands.
* **Security Logs (`HistoryActivity`)**: Maintains a local SQLite database (`TetherDbHelper`) tracking security events (`CRITICAL`, `WARNING`, `INFO`), timestamps, GPS links, and photo paths.

### 🛡️ 5. Device Administrator & System Integrity
* Integrated Device Administrator Receiver (`AdminReceiver`) for enforcing remote lock and wipe policies.
* Battery optimization exemption handling for uninterrupted background execution.
* Full Android 12+ / 14 (`API 31–34`) Bluetooth permission compliance (`BLUETOOTH_ADVERTISE`, `BLUETOOTH_SCAN` with `neverForLocation`, `BLUETOOTH_CONNECT`).

---

## 🚀 Installation & Build Options

### Option A: Download APK from GitHub Releases
1. Open the [Tether GitHub Releases Page](https://github.com/Shah99r/Tether/releases/latest) on your Android device.
2. Under **Assets**, tap the `.apk` file (e.g. `PhoneGuard-v1.2.apk` or `app-release.apk`) to download.
3. If prompted, enable **"Install unknown apps"** in your browser settings.
4. Tap **Install** and launch Tether.

### Option B: Build APK Locally via Gradle / Android Studio
If you prefer to build and install the APK directly from the source code:

1. **Build Debug APK**:
   ```bash
   ./gradlew assembleDebug
   ```
   *The generated APK will be at `app/build/outputs/apk/debug/app-debug.apk`.*

2. **Install onto connected device via ADB**:
   ```bash
   adb install app/build/outputs/apk/debug/app-debug.apk
   ```

---

## ⚙️ Initial Setup Guide
1. **Set Protection PIN**: Create a 6+ digit master PIN (required for unlocking the app and authorizing remote SMS commands).
2. **Configure Trusted Number**: Enter a trusted phone number (including country code) to receive emergency SIM swap alerts, intruder selfie notifications, and location updates.
3. **Grant Security Permissions**:
   - Tap **Set Permissions** in Security Controls.
   - Grant **Device Administrator** status (enables remote lock & wipe).
   - Grant **SMS**, **Location** (Background Location), **Camera**, and **BLE Beacon** permissions.
   - Exempt Tether from **Battery Optimization** for continuous protection.

---

## 🛠️ Architecture & Tech Stack

* **Language**: 100% Java (Android SDK 34, JDK 17)
* **UI Components**: Jetpack `AppCompat`, Google `Material Components`, `ScrollView`, Custom Vector Graphics (`ic_compass_arrow.xml`)
* **Background Processing**: Android `Service` (`FOREGROUND_SERVICE_CONNECTED_DEVICE`, `FOREGROUND_SERVICE_LOCATION`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`)
* **Hardware Interop**:
  * **BLE**: `BluetoothLeAdvertiser`, `BluetoothLeScanner`, `ScanFilter`, `AdvertiseSettings`, `ParcelUuid`
  * **Sensors**: `SensorManager` (`TYPE_ROTATION_VECTOR`, `TYPE_ACCELEROMETER`, `TYPE_MAGNETIC_FIELD`)
  * **Haptics**: `Vibrator` / `VibrationEffect`
  * **Camera**: `android.hardware.camera2`
  * **Telephony & SMS**: `SmsManager`, `TelephonyManager`, `SubscriptionManager`
* **Database**: SQLite (`SQLiteOpenHelper`)

---

## 📄 License
This project is licensed under the [MIT License](LICENSE).
