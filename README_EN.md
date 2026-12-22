# Orfeusz Radio Chat

[Magyar változat (Hungarian)](README.md)

**Android app for radio-based text messaging and GPS position sharing.**

Orfeusz Radio Chat (OR) is a standalone Android application built on the audio modem of the original [Rattlegram](https://github.com/aicodix/rattlegram). It extends Rattlegram's radio text transmission with a practical radio-oriented interface, background reception, private messaging and position sharing.

> **Status:** The `1.0.0` debug build has been completed on the development branch. The `main` branch and release tag remain unchanged.

## Screenshots

The following screenshots show the current application interface and its main features.

**✨ On-device AI image enhancement – 5–10 seconds**

After an image is received, Orfeusz enhances it using AI running locally on the receiving Android device, typically in **5–10 seconds**. Processing takes place on the phone: no internet connection is required, and the image is not sent to an external AI cloud service.

**AI model:** GaterV3 Restore · **format:** ONNX · **precision:** FP32 (32-bit floating point) · **model author:** Philip Hofmann · **model licence:** CC BY 4.0. The GaterV3 architecture is MIT-licensed. [Model and release information](https://github.com/Phhofm/models/releases/tag/1xgaterv3_r_restore).

| Messages and radio communication | Application interface |
|---|---|
| ![Message list and conversation view](docs/Screenshot_20261213_091939_Orfeusz%20Radio%20Chat.jpg) | ![Application interface](docs/Screenshot_20261213_091945_Orfeusz%20Radio%20Chat.jpg) |
| ![Application screen](docs/Screenshot_20261213_091951_Orfeusz%20Radio%20Chat.jpg) | ![Application screen](docs/Screenshot_20261213_091958_Orfeusz%20Radio%20Chat.jpg) |

| Opening content in another app | Additional application features |
|---|---|
| ![Intent resolver and app integration](docs/Screenshot_20261213_092008_IntentResolver.jpg) | ![Application screen](docs/Screenshot_20261213_092017_Orfeusz%20Radio%20Chat.jpg) |
| ![Additional application feature](docs/Screenshot_20261213_092023_Orfeusz%20Radio%20Chat.jpg) | |

## What does Orfeusz add to the original Rattlegram?

The original Rattlegram provides the audio-frequency modem transmission. Orfeusz Radio Chat builds on it and adds the following application-level features:

- **Background reception:** A foreground Android service keeps reception active when the app is not on screen. A persistent Android notification and microphone permission are required. Device battery optimization settings may affect operation.
- **Message log:** Received and sent messages, sender callsigns and timestamps are displayed in an easy-to-read chat-bubble interface.
- **Private chat:** Supports private conversations between two stations.
- **On-device AI image enhancement:** received pictures are enhanced locally on the Android device using AI, typically in **5–10 seconds**, without an internet connection or external AI cloud service.
- **Message delivery confirmation:** Private chats provide feedback when a message has arrived on the recipient's device.
- **Ping:** Sends short radio test messages and indicates incoming pings.
- **GPS position transmission:** The device's current coordinates can be sent manually over radio.
- **Incoming position handling:** Received coordinates are saved by callsign and displayed on the radar.
- **Offline radar:** A radar-style view of received stations around the user's own position, usable without a network connection.
- **Organic Maps export:** All current partner positions can be exported to a GPX file with their callsigns. Orfeusz opens Organic Maps directly; if it is not installed, the app redirects the user to the Play Store.
- **Compass:** The radar view can be oriented to north or to the direction of travel.
- **Station management:** Received stations have separate markers. The user can select a station whose distance and connection they want to monitor.
- **Flexible audio settings:** Configurable audio input source, receive and transmit channels, sample rate, carrier frequency and transmission mode.
- **Receive-level indicator:** Visual feedback showing the incoming audio signal level.
- **Vibration and sound notifications:** Vibration alerts for incoming messages can be configured.
- **Multilingual interface:** Hungarian, English, German and Russian language resources.

## Orfeusz vs. the original Rattlegram

| Feature | Original Rattlegram | Orfeusz Radio Chat |
|---|---|---|
| Rattlegram audio modem | Yes | Yes, based on the original modem |
| Radio text messaging | Yes | Yes |
| On-device AI image enhancement | No | Yes, locally in 5–10 seconds |
| Ping | Yes | Yes |
| Message log and chat bubbles | Basic interface | Extended interface |
| Private chat between two stations | No | Yes |
| Message delivery confirmation in private chat | No | Yes |
| Background reception service | Not part of the original app | Yes |
| GPS position send/receive | No | Yes |
| Export of named partner positions to Organic Maps | No | Yes |
| Offline radar | No | Yes |
| Distance and compass | No | Yes |
| Per-station markers | No | Yes |
| Advanced audio and vibration settings | Basic modem settings | Extended settings |

The difference between the two applications is in their application-level features. OR does not claim to provide greater range, better sensitivity or different radio performance than the original Rattlegram modem.

## Important limitations

- GPS position transmission is currently a **manual operation**; automatic, scheduled position transmission is not available.
- Position sharing is transmitted as radio data; it is not an internet-based location service.
- The offline radar is not a downloadable map package. It displays the user's and partner stations' positions, directions and distances.
- Organic Maps is a separate application and must be installed. Orfeusz passes named partner positions to it in GPX format.
- Background reception requires microphone permission and the foreground service required by Android. Some manufacturers' battery optimization restrictions may interrupt it.
- Sharing the audio modem with the original Rattlegram does not mean that unmodified versions of that application can interpret OR's own GPS data format.

## Download

The development branch debug APK can be downloaded from the artifacts of the [GitHub Actions build](https://github.com/szotsy/Orfeusz-Rattlegram/actions/runs/48234462830). This is not yet a public release.

## Requirements

- Android 6.0 (API 23) or later.
- Microphone permission for radio reception.
- Location permission for GPS features.
- Organic Maps is required to import partner positions. If it is not installed, Orfeusz redirects the user to the Play Store.

## Build

The project can be built using the Gradle Wrapper. The required tools are Android SDK 36, Android NDK `28.2.13676358` and CMake `3.22.1`.

Build a debug APK:

```bash
./gradlew assembleDebug
```

The GitHub Actions workflow automatically creates a debug build. A signing key configured in the repository secrets is required to sign a release build.

## Original project and licenses

Orfeusz Radio Chat is based on the Android/C++ source code of [Rattlegram by Ahmet Inan](https://github.com/aicodix/rattlegram).

- Original project: [aicodix/rattlegram](https://github.com/aicodix/rattlegram)
- Integrated upstream version: **1.19**
- Integrated commit: `c850991f74970b382790d87565388adadb3ea95a`
- Original Rattlegram license: **0BSD**
- License for Orfeusz's own original additions: **GNU GPL-3.0-only**

The GPL-3.0 license does not override the original Rattlegram 0BSD license or the licenses of other third-party components. Copyright and license notices must be preserved. See:

- [LICENSE](LICENSE) – full GPL-3.0 text
- [LICENSES.md](LICENSES.md) – license scope
- [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) – third-party components and attributions
- [UPSTREAM.md](UPSTREAM.md) – exact upstream source version and integration details
- [UPSTREAM_README.md](UPSTREAM_README.md) – original project README

## Privacy

The app uses microphone audio to decode Rattlegram transmissions. Reception uses a temporary in-memory buffer; microphone audio is not saved as an audio recording. Decoded messages and shared coordinates are stored locally as required for the app's operation.

## Contributing

Please report bugs or suggest improvements through [GitHub Issues](https://github.com/szotsy/Orfeusz-Rattlegram/issues).
