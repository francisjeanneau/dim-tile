# Dim

Two Quick Settings tiles for Android:

- **Dim** dims the screen below the stock minimum brightness. Needs root.
- **Caffeine** keeps the screen on for a set time, then turns itself off. No root needed.

The two tiles are independent.

Dim applies a color scale matrix through SurfaceFlinger (`service call SurfaceFlinger 1015`), the same kind of transform Android's Extra dim uses, so it works on ROMs where the OEM removed or disabled Extra dim. Tested on a OnePlus 10T (OxygenOS 15, Android 15, Magisk).

## Requirements

- Android 10 or newer
- Root (`su`, e.g. Magisk) for the Dim tile

## Usage

1. Install the APK and add the **Dim** and/or **Caffeine** tiles to Quick Settings.
2. **Dim:** tap to toggle. Grant root on first use. Long-press the tile, or open **Dim** from the app drawer, to set brightness (2 to 100 %) and warmth. Slider changes apply on release while dimming is on.
3. **Caffeine:** each tap moves to the next duration: 5, 15, 30, 60 min, then off. The tile shows the end time. Turning the screen off (power button) also ends it. When it ends, the screen follows the normal timeout from that moment.

## Limits

- Dim does not survive a reboot. After a reboot the tile shows Off.
- Android's own color transforms (night light, possibly OEM eye-comfort modes) use the same SurfaceFlinger matrix. Toggling one of them may cancel the dimming; tap the Dim tile twice to restore it. Turning Dim off may also clear such a transform until the system reapplies it.
- Software dimming leaves fewer gray levels (at 30 %, about 77 of 256 per channel), so dark gradients can band.
- Caffeine runs as a foreground service. If Android refuses to start it from the tile, the app turns off battery optimization for itself with root (`cmd deviceidle whitelist +dev.dimtile`) and retries. Without root, set the app's battery usage to Unrestricted. Aggressive OEM task killers can end Caffeine early; it never runs past its timer.
- Caffeine's notification only appears if you allow notifications for the app; it works either way.

## Build

Needs aapt (v1), dx, zipalign, apksigner, a JDK and an API 34 `android.jar` (Android SDK `platforms/android-34`).

```sh
sudo apt install default-jdk-headless aapt apksigner zipalign dalvik-exchange
ANDROID_JAR=/path/to/android-34/android.jar ./build.sh   # outputs out/Dim.apk; creates dim.keystore on first run
```

The keystore is not in the repository. An APK signed with a different key cannot update an installed copy: uninstall it first.

## License

MIT
