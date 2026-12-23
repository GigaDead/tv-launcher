# NOVA TV

NOVA TV is a native Android TV home-screen launcher. It provides a remote-control-friendly app grid, launches apps already installed on the TV, and opens Android's real Wi-Fi, Bluetooth, audio, display, storage, and system settings screens.

**This is a launcher app, not an operating system or firmware image.** It runs on top of the TV's existing Android installation. It does not replace Android, install apps from third-party sources, bypass OEM restrictions, or directly change protected hardware settings.

## Build

Requirements: JDK 17, Android SDK Platform 35, and Android Build Tools 35.0.0.

```sh
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Install on a TV

Enable developer options and USB or network debugging on the TV, connect with `adb`, then run:

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Open **NOVA TV** from the TV's app list. To use it as the Home screen, choose it when Android asks which Home app to use, or select it under the TV's default-app/Home settings if the manufacturer exposes that option. OEM firmware may prevent changing the default launcher.

## Device compatibility

The project targets Android 5.0+ (API 21+) and declares TV/remote support, covering a broad range of Android TV and Google TV devices. It cannot run on non-Android platforms such as Roku, Fire TV, webOS, or Tizen. No third-party launcher can guarantee identical behavior on every Android TV: manufacturers can block default-launcher changes or omit standard settings screens. The Haier SWTV 24AE is not yet device-certified or tested here. This project does not include Haier firmware, a device tree, a vendor kernel, or a flashable system image.
