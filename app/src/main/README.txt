Android Launcher Icon Set
=========================
Target:  Android 7.0 (API 24) minSdk, hybrid format
         (PNG legacy + adaptive XML for Android 8.0+ / API 26).
Design:  green diagonal-gradient squircle with white math block
         (X, minus, fraction line, equals) and a long shadow to bottom-right.

------------------------------------------------------------------------
IMPORTANT: unzip at  app/src/main/   (NOT inside res/)
------------------------------------------------------------------------

The archive contains a top-level  res/  folder plus a few loose files.
When you unzip at  app/src/main/  everything lands in the right place:

  app/src/main/
  ├─ res/
  │   ├─ drawable/ic_launcher_background.xml      adaptive bg (vector gradient)
  │   ├─ values/colors.xml                        ic_launcher_background color
  │   ├─ mipmap-mdpi/      ic_launcher.png (48), ic_launcher_round.png (48),
  │   │                    ic_launcher_foreground.png (108)
  │   ├─ mipmap-hdpi/      ... 72 / 162
  │   ├─ mipmap-xhdpi/     ... 96 / 216
  │   ├─ mipmap-xxhdpi/    ... 144 / 324
  │   ├─ mipmap-xxxhdpi/   ... 192 / 432
  │   └─ mipmap-anydpi-v26/ ic_launcher.xml, ic_launcher_round.xml
  │                         (reference @drawable/ic_launcher_background
  │                          + @mipmap/ic_launcher_foreground)
  ├─ ic_launcher-playstore.png                   Play Store 512x512 (NOT a
  │                                              resource — do NOT move into res/)
  ├─ preview/contact_sheet.png                   visual reference only
  └─ README.txt

------------------------------------------------------------------------
Why ic_launcher-playstore.png must NOT be inside res/
------------------------------------------------------------------------
Android Gradle Plugin 8.x strictly validates every directory under res/.
"playstore" is not a valid resource-type qualifier, so AGP rejects it with
"the file name must end with .xml". The Play Store icon is not an app
resource at all — Google Play requires a 512x512 PNG uploaded directly to
the Play Console. Keep this file at app/src/main/ (the location AS itself
uses) or upload it to the Play Console; do not place it under res/.

------------------------------------------------------------------------
Manifest entries (AndroidManifest.xml)
------------------------------------------------------------------------
<application
    android:icon="@mipmap/ic_launcher"
    android:roundIcon="@mipmap/ic_launcher_round"
    ... >

------------------------------------------------------------------------
How Android picks the icon
------------------------------------------------------------------------
API 24-25 (Android 7):  mipmap-<density>/ic_launcher.png and
                        ic_launcher_round.png (round supported since API 23).
API 26+ (Android 8+):   mipmap-anydpi-v26/ic_launcher.xml. The background is
                        a vector drawable (diagonal gradient), the foreground
                        is a density-specific PNG. The system applies its own
                        mask (circle / squircle / rounded square).

------------------------------------------------------------------------
Notes
------------------------------------------------------------------------
- minSdk 24 supports vector drawables with gradients natively, so the
  adaptive background is a ~650-byte XML vector instead of 5 PNG files.
- The adaptive foreground stays PNG because the design (gradient squircle +
  long shadow + white math block) is impractical to vectorize cleanly.
- The long shadow may be partially clipped by aggressive launcher masks
  (circle) on some devices; this is expected for long-shadow icons.
