# PROJECT OMNIREMOTE — Chrono Control

A local-first Android controller framework. Discovery finds reachable devices; protocol-specific adapters expose only capabilities that genuinely exist.

## Implemented
- Native Android application shell and custom launcher icon.
- Android Consumer IR hardware detection, carrier checks and bounded transmission.
- Encoders for NEC, Samsung 32-bit, Sony SIRC 12/15/20-bit, Philips RC-5 and RC-6 mode 0.
- IR family/protocol selector with hexadecimal address and command entry.
- Local DNS-SD discovery for Cast, AirPlay, HomeKit, HTTP and Roku advertisements.
- Inventory of already-paired Bluetooth devices.
- Honest hardware/protocol compatibility reporting.

## Device codes are not the same as protocols
NEC, Samsung, Sony SIRC, RC-5 and RC-6 describe how signals are encoded. Actual address/customer codes and command values vary by manufacturer, product family and model. Air conditioners commonly use long stateful frames, not the short command format currently implemented.

This release includes protocol encoders and a manual selector, **not a complete verified manufacturer/model database**. A global code library requires sourcing and validating each code set and checking redistribution licenses. Future profile packs must carry manufacturer, model range, protocol, address, command map, source, license and verification status. Do not present guessed codes as verified.

## Hardware constraints
- Android Consumer IR requires a real IR emitter and supports carrier ranges reported by the phone.
- The target needs an IR receiver and matching code set.
- Android Consumer IR only transmits patterns shorter than two seconds.
- Phones without an IR emitter need compatible external IR hardware, such as a supported network IR blaster. Software cannot create an emitter.

## Build
JDK 17, Android SDK Platform 35 and Gradle:
```bash
gradle assembleDebug
```
APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Next integrations
1. Verified manufacturer/model profile packs and stateful AC encoders.
2. Supported external IR blasters with explicit pairing.
3. Vendor/local network APIs for TVs, speakers, streaming devices and smart-home hubs.
4. BLE GATT service profiles and explicit Bluetooth pairing/control.
5. Authorized computer, camera and vehicle APIs.
6. Local scenes, schedules and automation with confirmation gates.

Credentials belong in Android Keystore-backed storage. No credential scraping, pairing bypass or unauthorized control. Transmission success is not proof of target state.

## Compatibility promise
Universal is an expansion goal, not a guarantee that every proprietary or historical device can be controlled by an ordinary phone. Devices without a receiver, supported interface, compatible codes or user authorization remain unsupported.
