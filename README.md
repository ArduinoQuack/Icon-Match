# Icon Match 0.16

Install over 0.15 and open once. Previously applied/error entries are queued once for cached reapplication and the corrected refresh. Artwork, connection, signing identity and user choices are retained; kept/restored apps remain excluded.

0.15 is confirmed on the device to change Clock and Calendar. Maps and RVX passed the separate framework icon loader but their visible home icons stayed unchanged. The old flow activated the metadata package before writing PNGs, sent only a generic later broadcast, and marked each row Applied before the coalesced refresh. Ordinary icons can remain in the launcher's cached model even when the framework loader returns the new PNG. The previous verification did not inspect the live home process.

After successful file/loader verification, rows now stay Applying until their post-write refresh succeeds. Refresh alternates between two app-owned, equally configured native-file metadata packages so the actual Samsung icon setting changes even when Icon Match was already active. Both use the same PNG directory and static Clock/Calendar policy. It then sends the theme broadcast and requests a One UI Home process reload using am force-stop. The launcher is reopened by Android when needed; the module does not navigate away from the current app. Layout databases, favorites, widgets, cache files, preferences and component enabled states are never edited. Reload is grouped every eight pending icons, before an uncached AI task, and at the end of a pass. It can cause Home to redraw when next shown.

The root command validates the setting change and checks the launcher reload command exit status. This is stronger refresh delivery, not a screenshot-based assertion that a particular visible tile changed. Failure leaves Apply needing attention and preserves the refresh queue. Refresh diagnostics are appended to each target's Details. Undo removes its pending refresh and reloads the restored icons; later external theme selections remain preserved.

PNG filenames now cover disabled launcher aliases and alias target activities as well as enabled entries and the application class. These files remain individually journaled and restorable. No component is enabled/disabled by Icon Match. Strict exact-file/visible pixel proof and the Samsung night-layer reference are unchanged.

The two companions are resource-only, signed with Icon Match's certificate and installed automatically with root. They have no code, services or receivers. Native theme setting/prefix constants are resolved from the device. The 0.14 obsolete-setting backup migration, original theme lease, crash recovery and per-icon PNG journals are retained. Both rendering package names count as owned for Apply/rollback/Undo.

Host validation covers renderer alternation, respecting external themes, pre-AI/batch refresh planning, preserving the selected twin during Apply/rollback and restoring the original theme after the last Undo; existing activation recovery, file transaction and strict pixel tests; Android compilation, APK signatures/zip alignment, identical companion metadata and UI behavioral checks. No Samsung phone is attached: actual visible Maps/RVX refresh needs device confirmation. No screenshot or live One UI cache verification has been performed here.

Keep OneGlass installed. Good Lock's icon theme can stay off. GPT-6.1 Sol, full-library picker and existing UI remain. Restore icons before clearing data or uninstalling Icon Match; native overrides can outlive private journals. After all icons are restored the inert rendering companions can be removed separately.

No API key, signing key, vendor source or paid artwork is distributed.

Build with JDK and Android SDK platform 36/build-tools 36.0.0:
python3 build.py --sdk /path/to/sdk --jdk /path/to/jdk
Separate --ecj, --android-jar and --build-tools paths are supported. The build signs both resource-only renderers before embedding them in the main APK.
