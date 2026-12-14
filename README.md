# PROJECT OMNIREMOTE — Chrono Control

A local-first Android universal-control platform. The smartphone is the controller; integrations expose only capabilities that are genuinely available.

## Current foundation (0.1.0)
- Native Android application shell with custom OMNIREMOTE branding and launcher icon.
- Built-in IR emitter detection through Android Consumer IR APIs, including supported carrier ranges and a validated raw-timing transmission interface.
- Local DNS-SD/mDNS discovery for Cast, AirPlay, HomeKit, HTTP and Roku service advertisements.
- Inventory of already-paired Bluetooth devices.
- No simulated devices, fake connection states, or bundled credentials.

## Infrared reality
Infrared is a physical signalling method, not a universal command language. The phone needs an actual IR emitter and the appliance must accept IR. Correct protocol, carrier and model-specific command codes are also required. The app does not guess codes or claim every appliance is controllable. Verified manufacturer/model profiles are a planned next step.

Phones without an IR emitter cannot transmit IR through software alone. NFC is not a general-purpose remote-control transmitter. Wi-Fi/Bluetooth control likewise requires an exposed protocol or authorized interface on the target device.

## Build
Requirements: Android Studio or Gradle with JDK 17 and Android SDK Platform 35.
```bash
gradle assembleDebug
```
APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Roadmap
1. Foundation: real hardware inventory, runtime permissions, network discovery and IR capability detection.
2. Control adapters: verified IR code profiles, vendor/local APIs, TV and media controls.
3. Bluetooth: active BLE/classic discovery, explicit pairing and scoped permissions.
4. Automation: local routines, scenes, schedules and audit history.
5. Assistant/integrations: natural-language intent parsing with confirmation gates; authorized computer, camera, vehicle and service APIs.

## Architecture direction
Discovery providers feed a normalized device registry. Each device exposes explicit capabilities; adapters translate approved actions into protocol-specific messages. A command is only marked successful after a real transport response or verifiable state change. Credentials belong in Android Keystore-backed storage, never source code.

## Compatibility promise
“Universal” is the expansion goal, not a technically honest guarantee that every historical device can be controlled. A device with no receiver, usable protocol, documented API, matching IR codes, or user-granted authorization cannot be controlled by an ordinary phone. We will maximize coverage through modular adapters and verified profiles without pretending otherwise.
