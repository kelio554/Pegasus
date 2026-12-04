# Pegasus

Pegasus is a standalone Android app that lets an AI agent control the phone it is installed on through Android Accessibility and screen capture, using a local Termux bridge.

It is deliberately separate from OmniLink. Pegasus has no device discovery, Bluetooth pairing, LAN peer server, remote-phone connection, or phone-to-phone file transfer.

## What it does

- Capture the current Android screen after the user approves Android's MediaProjection prompt.
- Tap and swipe at screen coordinates.
- Type text into the currently focused field.
- Send Android navigation keys (Back, Home, Recents, Notifications, Quick Settings).
- Open an app by package name or open an HTTP(S) URL.
- Read basic device status and invoke supported local device controls.
- Expose a loopback-only HTTP API for the Termux CLI.

## Security and permissions

The HTTP bridge binds only to 127.0.0.1:43823, not to Wi-Fi or mobile-network interfaces. Pair Termux using the six-digit PIN shown in the app; the CLI stores a random bearer token under ~/.config/pegasus/token.

The phone owner must explicitly enable Pegasus Accessibility in Android Settings and approve each screen-capture session. Android secure screens and apps that block accessibility actions remain protected.

## Build

    gradle --no-daemon testDebugUnitTest assembleDebug

APK output: android/app/build/outputs/apk/debug/app-debug.apk.

## Termux

Install the CLI:

    mkdir -p ~/.local/bin
    cp termux/pegasus ~/.local/bin/pegasus
    chmod +x ~/.local/bin/pegasus

Open Pegasus on the phone, enable Accessibility, approve screen capture, then run:

    pegasus health
    pegasus pair
    pegasus status
    pegasus screen
    pegasus tap 500 900
    pegasus swipe 500 1200 500 300
    pegasus type "Hello"
    pegasus key BACK
    pegasus open https://example.com

The CLI communicates with the Android app over loopback on the same phone. A remote AI agent can invoke the CLI only through an authorized local tool/Termux execution path; the local HTTP port is not exposed to the internet or LAN.
