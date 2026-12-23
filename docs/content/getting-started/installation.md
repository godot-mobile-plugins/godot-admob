---
title: Installation
icon: fontawesome/solid/download
---

# <img src="../images/icon.png" width="20"> Installation

_Before installing this plugin, make sure to uninstall any previous versions of the same plugin._

_If installing both Android and iOS versions of the plugin in the same project, make sure that both versions use the same addon interface version._

## <img src="../images/icon.png" width="18"> Choosing a version

Each plugin version supports specific Godot versions. Install the version that matches your project:

| Plugin version | Godot version |
|---|---|
| 7.1 | 4.8 or later |
| 7.0 | 4.7 |
| 6.0 | 4.6 |

The release notes of each [GitHub release](https://github.com/godot-mobile-plugins/godot-admob/releases)
list the Godot version it was tested with.

Each release has three archives:

| Archive | Contents |
|---|---|
| `AdmobPlugin-Android-v<version>.zip` | Android version |
| `AdmobPlugin-iOS-v<version>.zip` | iOS version |
| `AdmobPlugin-Multi-v<version>.zip` | Android and iOS versions |

There are 3 ways to install the `Admob` plugin into your project:

- Through the Godot Editor's AssetLib (offers v6.0, for Godot 4.6)
- By downloading an archive from the [Godot Asset Store](https://store.godotengine.org/asset/cengiz/admob-plugin)
	and installing it manually
- By downloading an archive from [GitHub](https://github.com/godot-mobile-plugins/godot-admob/releases)
	and installing it manually

## <img src="../images/icon.png" width="18"> Installing via AssetLib

- Search for and select the `Admob` plugin in Godot Editor
- Click the `Download` button
- On the installation dialog:
	- Keep `Change Install Folder` pointing to your project's root directory
	- Keep `Ignore asset root` checkbox checked
	- Click `Install` button
- Enable the plugin via the `Plugins` tab of `Project -> Project Settings...` menu in Godot Editor

!!! note "Installing both Android and iOS versions of the plugin in the same project"
	When installing via AssetLib, the installer may display a warning that states
	"_\[x number of\]_ files conflict with your project and won't be installed."
	You can ignore this warning since both versions use the same addon code.

## <img src="../images/icon.png" width="18"> Installing manually

- Download the release archive from the [Godot Asset Store](https://store.godotengine.org/asset/cengiz/admob-plugin)
	or from [GitHub](https://github.com/godot-mobile-plugins/godot-admob/releases)
- Unzip the release archive. It contains a single `res` folder, which stands for your project's root directory
	(`res://`)
- Copy everything inside the `res` folder into your Godot project's root directory, which is the directory that
	contains `project.godot`:
	- the `addons` folder, which contains `AdmobPlugin` and `GMPShared`
	- the `ios` folder, in the iOS and Multi archives
- Merge these folders with any existing `addons` and `ios` folders. Don't copy the `res` folder itself
- Enable the plugin via the `Plugins` tab of `Project -> Project Settings...` menu in Godot Editor
- [Verify the installation](#verifying-the-installation)

## <img src="../images/icon.png" width="18"> Verifying the installation

After installing, check that your project contains the following files.

**Android:**

- `addons/AdmobPlugin/bin/debug/AdmobPlugin-debug.aar`
- `addons/AdmobPlugin/bin/release/AdmobPlugin-release.aar`

Android plugins also require **Use Gradle Build** to be enabled in your project's Android export preset
(`Project -> Export...`). Install the Android build template when Godot prompts you to.

**iOS:**

- `ios/plugins/AdmobPlugin.gdip`
- `ios/plugins/AdmobPlugin.debug.xcframework`
- `ios/plugins/AdmobPlugin.release.xcframework`

If any of these files are missing, the export fails or the plugin doesn't initialize. For example, a missing `.aar`
file makes Android exports fail with `Transform's input file does not exist`. Reinstall the plugin so that all files
are copied. See also [Android troubleshooting](../troubleshooting/android.md).
