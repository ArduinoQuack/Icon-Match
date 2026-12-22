# Icon Match

Automatically match your app icons to OneGlass on Samsung One UI.

[Download](https://github.com/ArduinoQuack/Icon-Match/releases) · [Report a bug](https://github.com/ArduinoQuack/Icon-Match/issues)

## Features

- Apply matching icons to all your apps at once.
- Automatically match new apps when you install them.
- Generate missing logos with AI using the same glass frame.
- Browse the full OneGlass library and choose icons yourself.
- Hide system apps and apps that are already matched.
- Keep an app’s original icon or restore previous changes.

## Requirements

- A rooted Samsung phone running One UI.
- OneGlass installed.
- A Gemini or OpenAI-compatible API connection for AI generation.

## Getting started

1. Install the APK from [Releases](https://github.com/ArduinoQuack/Icon-Match/releases).
2. Open Icon Match and grant root access.
3. Tap **Apply to all**.
4. Enable automatic matching to handle apps you install later.

You don’t need to apply an icon theme through Good Lock. Configure your AI service and model in Settings to generate icons missing from the pack. You can enter the connection details or import a JSON configuration file.

To remove Icon Match, restore your icons in the app before uninstalling.

## Building

Requires Python 3, a JDK, Android SDK platform 36 and build-tools 36.0.0.

```sh
python3 build.py --sdk /path/to/android-sdk --jdk /path/to/jdk
```

## Credits

[OneGlass](https://play.google.com/store/search?q=OneGlass&c=apps) supplies the icon style and library. Icon Match is an independent project; OneGlass artwork is not included in this repository.
