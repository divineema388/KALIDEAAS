# DEA Labs Land Chat (Android — Java + XML)

Offline-first LAN chat application with Crimson Noir design system.
- **Package**: `com.dealabs.landchat`
- **Min SDK**: 24 (Android 7.0) | **Target SDK**: 34 (Android 14)
- **Architecture**: Java 17 + XML (Material Components 1.12.0), Room DB, TCP Sockets (Port 5000), NSD/mDNS + UDP Broadcast Discovery, AES-256-GCM Encryption, SoundPool Audio Engine, Foreground Service.

## Open in Android Studio
1. Open the `android/` directory in Android Studio Ladybug or newer.
2. Sync Gradle (JDK 17).
3. Run on two physical devices on the same Wi-Fi router or mobile hotspot.

## Replacing Custom Sounds
All sound packs live in `app/src/main/res/raw/`. See `res/raw/README_SOUNDS.txt` for naming conventions.
