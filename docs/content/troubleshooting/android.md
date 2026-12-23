---
title: Android troubleshooting
icon: fontawesome/brands/android
---

# <img src="../images/icon.png" width="20"> Troubleshooting for Android

- Download Android export template and enable gradle build from export settings
- **Missing APP ID:**
- If your game crashes due to missing APP ID, then make sure that you
	- enter your Admob APP ID in the Admob node and pay attention to the Android Export section
	- or enter it in the `android_export.cfg` file as described in the [File-based Export](../export.md) section.
- **`Transform's input file does not exist: ...AdmobPlugin-debug.aar`** (or `AdmobPlugin-release.aar`):
	- the plugin's Android library is missing from your project. It must be at
		`addons/AdmobPlugin/bin/debug/AdmobPlugin-debug.aar` and `addons/AdmobPlugin/bin/release/AdmobPlugin-release.aar`
	- reinstall the plugin and [verify the installation](../getting-started/installation.md#verifying-the-installation)
	- make sure that the plugin version supports your Godot version. See
		[Choosing a version](../getting-started/installation.md#choosing-a-version)
- **Plugin doesn't initialize** (the log shows `AdmobPlugin plugin not initialized`):
	- check that **Use Gradle Build** is enabled in your Android export preset
	- check that both `.aar` files are installed, as described above

 **Troubleshooting:**
 
- Logs: `adb logcat | grep 'godot'` (Linux), `adb.exe logcat | select-string "godot"` (Windows)
- You may find the following resources helpful:
    - [Exporting for Android - Godot Docs](https://docs.godotengine.org/en/stable/tutorials/export/exporting_for_android.html)
    - [Android Debug Bridge (ADB)](https://developer.android.com/tools/adb)
    - [Android Studio Debugging](https://developer.android.com/studio/debug)
    - [Android Developer Courses](https://developer.android.com/courses)
