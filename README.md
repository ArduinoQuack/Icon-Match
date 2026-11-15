# Icon Match

Keeps app icons in the OneGlass style on rooted Samsung phones. Uses the installed icon pack first and creates a matching logo when an icon is missing.

## Download

Get the APK from [Releases](https://github.com/ArduinoQuack/Icon-Match/releases).

## Setup

1. Install OneGlass and Icon Match.
2. Open Icon Match and grant root access.
3. Use **Apply to all** to match installed apps.
4. Turn on automatic matching for new apps.

Good Lock's icon theme can stay off. Choose another icon opens the OneGlass library. Individual apps can be skipped or restored.

For missing logos, configure your own OpenAI-compatible service in Settings. The default model is GPT-6.1 Sol. API credentials are not included.

## Compatibility

Developed for a rooted Galaxy S24+ running Android 16 / One UI 8.5. Samsung's icon handling varies between versions.

Clock and Calendar are confirmed working. Version 0.16 changes how One UI Home refreshes ordinary icons; the Maps and RVX fix still needs confirmation on the phone. A successful framework check does not guarantee the visible launcher tile has updated.

Applying a batch reloads One UI Home, so it may redraw. Restore icons in Icon Match before clearing its data or uninstalling it.

## Build

Requires Python 3, a JDK, Android SDK platform 36 and build-tools 36.0.0.

```sh
python3 build.py --sdk /path/to/android-sdk --jdk /path/to/jdk
```

The build includes two resource-only rendering packages. They are signed with the app and installed through root. Signing keys, API keys, Samsung framework sources and OneGlass artwork are excluded.
