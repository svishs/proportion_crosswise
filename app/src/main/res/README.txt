Android Launcher Icon Set
=========================
Target: Android 7.0 (API 24) minSdk, hybrid format (PNG legacy + adaptive XML
        for forward-compat with Android 8.0+ / API 26).
Design: green diagonal-gradient squircle with white math block (X, minus,
        fraction line, equals) and a long shadow to bottom-right.

Structure (drop these folders into app/src/main/res/):

  drawable/
      ic_launcher_background.xml          adaptive background (vector, gradient)
  values/
      colors.xml                          ic_launcher_background color resource
  mipmap-mdpi/        ic_launcher.png (48), ic_launcher_round.png (48),
                      ic_launcher_foreground.png (108)
  mipmap-hdpi/        ... 72 / 162
  mipmap-xhdpi/       ... 96 / 216
  mipmap-xxhdpi/      ... 144 / 324
  mipmap-xxxhdpi/     ... 192 / 432
  mipmap-anydpi-v26/  ic_launcher.xml, ic_launcher_round.xml
                      (reference @drawable/ic_launcher_background +
                       @mipmap/ic_launcher_foreground)

  playstore/ic_launcher_playstore_512.png   -> upload to Google Play Console
  preview/contact_sheet.png                 -> visual reference (not in app)
  README.txt

How Android picks the icon:
  - API 24-25 (Android 7): uses mipmap-<density>/ic_launcher.png and
    ic_launcher_round.png (round supported since API 23).
  - API 26+ (Android 8+): uses mipmap-anydpi-v26/ic_launcher.xml. The background
    is a vector drawable (diagonal gradient), the foreground is a density-specific
    PNG. The system applies its own mask (circle / squircle / rounded square).

Manifest entries (AndroidManifest.xml):
  <application
      android:icon="@mipmap/ic_launcher"
      android:roundIcon="@mipmap/ic_launcher_round"
      ... >

Note on the Play Store icon:
  Google Play requires a 512x512 PNG/JPEG uploaded directly to the Play Console;
  there is no XML for it. res/playstore/ is not a standard Android resource
  directory. The included playstore/ic_launcher_playstore_512.png is a ready
  upload copy; move it to app/src/main/ or upload it to the Play Console.

Notes:
  - minSdk 24 supports vector drawables with gradients natively, so the adaptive
    background is a small XML vector (~400 bytes) instead of 5 PNG files.
  - The adaptive foreground stays PNG because the design (gradient squircle +
    long shadow + white math block) is impractical to vectorize cleanly.
  - The long shadow may be partially clipped by aggressive launcher masks
    (circle) on some devices; this is expected for long-shadow icons.
