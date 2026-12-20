# Dim

A Quick Settings tile that dims the screen below the stock minimum brightness on rooted Android phones.

It applies a color scale matrix through SurfaceFlinger (`service call SurfaceFlinger 1015`), the same kind of transform Android's Extra dim uses, so it works on ROMs where the OEM removed or disabled Extra dim. Tested on a OnePlus 10T (OxygenOS 15, Android 15, Magisk).

## Requirements

- Android 10 or newer
- Root (`su`, e.g. Magisk)

## Usage

1. Install the APK and add the **Dim** tile to Quick Settings.
2. Tap the tile. Grant root on first use.
3. Long-press the tile, or open **Dim** from the app drawer, to set brightness (2 to 100 %) and warmth. Slider changes apply on release while dimming is on.

## Limits

- The matrix does not survive a reboot. After a reboot the tile shows Off.
- Android's own color transforms (night light, possibly OEM eye-comfort modes) use the same SurfaceFlinger matrix. Toggling one of them may cancel the dimming; tap the tile twice to restore it. Turning Dim off may also clear such a transform until the system reapplies it.
- Software dimming leaves fewer gray levels (at 30 %, about 77 of 256 per channel), so dark gradients can band.

## Build

Uses Ubuntu's Android packages and the API 23 platform jar. The API 24+ classes the app needs (`TileService`, `Tile`) are compile-time stubs in `stubs/` and are not packaged.

```sh
sudo apt install default-jdk-headless aapt apksigner zipalign dalvik-exchange android-sdk-platform-23
./build.sh   # outputs out/Dim.apk; creates dim.keystore on first run
```

The keystore is not in the repository. An APK signed with a different key cannot update an installed copy: uninstall it first.

## License

MIT
