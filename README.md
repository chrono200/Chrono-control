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


## Bluetooth speaker test path
The Android app now opens the system Bluetooth pairing screen, queries the public A2DP profile for connected audio sinks and streaming state, sends standard media-button events to Android's active media session, and adjusts the phone's music-stream volume. Android routes the phone's audio to the connected A2DP speaker. Android documents A2DP as the Bluetooth audio-streaming profile and exposes connection/playing-state queries; media key dispatch is a separate Android audio-session mechanism.

**Important:** these are controls for audio playing on the phone and sent to the speaker. They do not control the speaker's own USB/SD-card MP3 player, FM radio or standalone playback mode. Those modes need the exact speaker model and a vendor-specific documented command protocol. A speaker being connected over Bluetooth does not imply it accepts remote commands for its internal player.

### Manual hardware test
1. Install the debug APK after a successful build.
2. Turn on the speaker and choose its Bluetooth input mode.
3. Pair/connect it from the app's Bluetooth settings shortcut.
4. Return to OMNIREMOTE and refresh the A2DP status. Confirm the speaker name appears as connected.
5. Start an audio track on the phone using any local music player (not YouTube).
6. Confirm sound comes from the speaker; try volume up/down, play/pause, next and previous.
7. Confirm the A2DP status changes to playing while audio is streaming.

If the speaker is currently in its built-in MP3/USB/TF mode rather than Bluetooth input mode, switch it to Bluetooth mode for this A2DP test. To control its built-in MP3 mode instead, obtain the exact brand/model printed on the speaker and investigate its supported remote protocol.

## References
- Android A2DP profile API: https://developer.android.com/reference/android/bluetooth/BluetoothA2dp
- Android media-key dispatch API: https://developer.android.com/reference/android/media/AudioManager#dispatchMediaKeyEvent(android.view.KeyEvent)
- Open-source IR database (MIT): https://github.com/flipperdevices/IRDB
- Community IR protocol database: https://github.com/probonopd/irdb
