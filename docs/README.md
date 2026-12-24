<div align="center">

![](https://raw.githubusercontent.com/godot-mobile-plugins/godot-admob/main/demo/assets/admob-android.png) &nbsp;&nbsp;&nbsp;&nbsp;&nbsp; ![](https://raw.githubusercontent.com/godot-mobile-plugins/godot-admob/main/demo/assets/admob-ios.png)

</div>

<div align="center">
	<a href="https://github.com/godot-mobile-plugins/godot-admob"><img src="https://img.shields.io/github/stars/godot-mobile-plugins/godot-admob?label=Stars&style=plastic" height="32"/></a>
	<img src="https://img.shields.io/github/v/release/godot-mobile-plugins/godot-admob?label=Latest%20Release&style=plastic" height="32"/>
	<img src="https://img.shields.io/github/downloads/godot-mobile-plugins/godot-admob/latest/total?label=Downloads&style=plastic" height="32"/>
	<img src="https://img.shields.io/github/downloads/godot-mobile-plugins/godot-admob/total?label=Total%20Downloads&style=plastic" height="32"/>
</div>

<br>

<table>
	<tr>
		<td width="99999" align="center">Development of this project is entirely funded by the community. <b><a href="https://github.com/sponsors/cengiz-pz">Consider donating to support!</a></b></td>
	</tr>
</table>

<br>

# <img src="https://raw.githubusercontent.com/godot-mobile-plugins/godot-admob/main/addon/src/main/icon.png" width="24"> Godot Admob Plugin

A Godot plugin that provides a unified GDScript interface for integrating **Google Mobile Ads SDK** on **Android** and **iOS**.

**Key Features:**
- **All ad formats** - Banner (fixed, adaptive, inline-adaptive, collapsible), Interstitial, Rewarded, Rewarded Interstitial, App Open, and Native ads
- **Rich signal coverage** - signals for load, impression, click, open, close, dismiss, reward, and failure events across all ad types
- **Node-based configuration** - all ad settings (position, size, content rating, volume, COPPA/TFUA tags, personalization state) configurable directly in the Godot Inspector
- **Ad caching** - built-in cache management with configurable cache sizes per ad type
- **Mediation support** - AdMob by default, with support for up to 15 additional ad networks
- **UMP consent flow** - built-in support for Google's User Messaging Platform for GDPR/privacy compliance
- **iOS tracking authorization** - handles ATT prompts and emits `tracking_authorization_granted` / `tracking_authorization_denied` signals
- **Flexible export configuration** - configure your AdMob app IDs via Inspector node or config files
- **Debug/production mode** - separate debug and real ad unit IDs; toggle with a single `is_real` flag

<a name="installation"></a>

## <img src="https://raw.githubusercontent.com/godot-mobile-plugins/godot-admob/main/addon/src/main/icon.png" width="20"> Installation

> **Before installing:** uninstall any previous version of this plugin. If installing both Android and iOS versions in the same project, ensure both use the same addon interface version.

**Choose a version:** v7.1 requires Godot 4.8 or later. For Godot 4.7, use v7.0. For Godot 4.6, use v6.0. Each [release](https://github.com/godot-mobile-plugins/godot-admob/releases) lists the Godot version it was tested with.

**Via GMP Menu (recommended)**
1. If your project doesn't have [GMP Menu](https://github.com/godot-mobile-plugins/gmp-menu) yet, download its archive from [GitHub](https://github.com/godot-mobile-plugins/gmp-menu/releases) or the [Godot Asset Store](https://store.godotengine.org/asset/cengiz/gmp-menu) and copy the contents of its `res` folder into your project's root directory. Enable **GMP Menu** under **Project -> Project Settings -> Plugins** if it isn't enabled.
2. Select **AdMob Plugin** from the editor's **GMP** menu. The menu lists each plugin version with the Godot versions it supports.
3. Select a version and an archive type (Android, iOS or Multi), click **Download**, then click **Install**.
4. Enable the plugin under **Project -> Project Settings -> Plugins**.

**Manually (v7.0 and later)**
1. Download the Android, iOS or Multi (both) archive from [GitHub](https://github.com/godot-mobile-plugins/godot-admob/releases).
2. Unzip it. Copy the contents of its `res` folder (`addons`, and `ios` for iOS) into your project's root directory, merging with existing folders.
3. Enable the plugin under **Project -> Project Settings -> Plugins**.
4. For Android, check that `addons/AdmobPlugin/bin/debug/` and `addons/AdmobPlugin/bin/release/` contain the `.aar` files, and enable **Use Gradle Build** in the Android export preset.

**Via the Godot Asset Store (Godot 4.7 and later)**
1. Search for `Admob` in the Godot Editor's **Asset Store** tab, select the Android, iOS or Multi version and click **Download**. You can also download the archive from the [Asset Store page](https://store.godotengine.org/asset/cengiz/admob-plugin) and install it manually.
2. In the install dialog, keep the default install folder (project root) and **Ignore asset root** checked, then click **Install**.
3. Enable the plugin under **Project -> Project Settings -> Plugins**.

**Via AssetLib (Godot 4.6 and earlier)**
1. Search for `Admob` in the Godot Editor's AssetLib and click **Download**. AssetLib has v6.0, which supports Godot 4.6; for other Godot versions, use GMP Menu or install manually. (AssetLib Links: [Android](https://godotengine.org/asset-library/asset/2548), [iOS](https://godotengine.org/asset-library/asset/3178))
2. In the install dialog, keep the default install folder (project root) and **Ignore asset root** checked, then click **Install**.
3. Enable the plugin under **Project -> Project Settings -> Plugins**.

> If the installer warns about conflicting files when adding a second platform, you can safely ignore it - both platforms share the same addon code.

See [Installation](https://godot-mobile-plugins.github.io/godot-admob/getting-started/installation.html) in the documentation for details.

<a name="quick-start"></a>

## <img src="https://raw.githubusercontent.com/godot-mobile-plugins/godot-admob/main/addon/src/main/icon.png" width="20"> Quick Start

### 1. Add the Admob node

Add an `Admob` node to your main scene. In the Inspector:
- Enter your **Android/iOS application IDs** (debug and real).
- Enter your **ad unit IDs** for each format you plan to use. Debug IDs are pre-filled with Google's test IDs.
- Set `is_real = true` only when releasing to production. Leave it `false` during development.

### 2. Initialize

```gdscript
func _ready() -> void:
    $Admob.initialization_completed.connect(_on_admob_initialized)
    $Admob.initialize()

func _on_admob_initialized(status_data: InitializationStatus) -> void:
    print("AdMob ready: ", status_data)
    _load_ads()
```

### 3. Load an ad

```gdscript
func _load_ads() -> void:
    $Admob.banner_ad_loaded.connect(_on_banner_loaded)
    $Admob.banner_ad_failed_to_load.connect(_on_banner_failed)

    var request := LoadAdRequest.new()
    $Admob.load_banner_ad(request)
```

Available load methods: `load_banner_ad()`, `load_interstitial_ad()`, `load_rewarded_ad()`, `load_rewarded_interstitial_ad()`, `load_app_open_ad()`, `load_native_ad()`

### 4. Show the ad

Once the load signal fires, call the corresponding show method with the `ad_id` from the received `AdInfo`:

```gdscript
func _on_banner_loaded(ad_info: AdInfo, response_info: ResponseInfo) -> void:
    $Admob.show_banner_ad(ad_info.get_ad_id())
```

Available show methods: `show_banner_ad(ad_id)`, `show_interstitial_ad(ad_id)`, `show_rewarded_ad(ad_id)`, `show_rewarded_interstitial_ad(ad_id)`, `show_app_open_ad()`

### Key signals

| Signal | When it fires |
|---|---|
| `initialization_completed(status_data)` | SDK initialized |
| `*_ad_loaded(ad_info, response_info)` | Ad ready to show |
| `*_ad_failed_to_load(ad_info, error_data)` | Load failed |
| `*_ad_impression(ad_info)` | Ad became visible |
| `*_ad_clicked(ad_info)` | User tapped the ad |
| `*_ad_dismissed_full_screen_content(ad_info)` | Full-screen ad closed |
| `rewarded_ad_user_earned_reward(ad_info, reward_data)` | Reward granted |
| `consent_info_updated` / `consent_form_dismissed` | UMP consent flow events |
| `tracking_authorization_granted` / `tracking_authorization_denied` | iOS ATT result |

<br>

<a name="documentation"></a>

# <img src="https://raw.githubusercontent.com/godot-mobile-plugins/godot-admob/main/addon/src/main/icon.png" width="24"> Documentation

Explore the plugin documentation for a deep dive into features:

- [https://godot-mobile-plugins.github.io/godot-admob](https://godot-mobile-plugins.github.io/godot-admob)

<br>

<a name="video-tutorials"></a>

# <img src="https://raw.githubusercontent.com/godot-mobile-plugins/godot-admob/main/addon/src/main/icon.png" width="24"> Video Tutorials

| Tutorial For Android | Consent Management | Displaying Ads on Android |
| :---: | :---: | :---: |
| by [UnderGamer](https://www.youtube.com/@UnderGamer_Official) | by [Code Artist](https://www.youtube.com/@codeartist1687) | by [Code Artist](https://www.youtube.com/@codeartist1687) |
| [<img src="https://img.youtube.com/vi/BqPo_t4v0lw/0.jpg" width="280" alt="Admob Plugin on Android">](https://www.youtube.com/watch?v=BqPo_t4v0lw) | [<img src="https://img.youtube.com/vi/MrLcPdoH-yU/0.jpg" width="280" alt="Consent Management with the Admob Plugin">](https://www.youtube.com/watch?v=MrLcPdoH-yU) | [<img src="https://img.youtube.com/vi/K13xFyOYySk/0.jpg" width="280" alt="Admob Plugin on Android">](https://www.youtube.com/watch?v=K13xFyOYySk) |

| Displaying Ads on Android |
| :---: |
| by [16BitDev](https://www.youtube.com/@16bitdev) |
| [<img src="https://img.youtube.com/vi/V9_Gpy0R3RE/0.jpg" width="280" alt="Admob Plugin on Android">](https://www.youtube.com/watch?v=V9_Gpy0R3RE) |

<br>

<a name="all-plugins"></a>

# <img src="https://raw.githubusercontent.com/godot-mobile-plugins/godot-admob/main/addon/src/main/icon.png" width="24"> All Plugins

| ✦ | Plugin | Android | iOS | Latest Release | Downloads | Stars |
| :--- | :--- | :---: | :---: | :---: | :---: | :---: |
| <img src="https://raw.githubusercontent.com/godot-mobile-plugins/godot-admob/main/addon/src/main/icon.png" width="20"> | [Admob](https://github.com/godot-mobile-plugins/godot-admob) | ✅ | ✅ | <a href="https://github.com/godot-mobile-plugins/godot-admob/releases"><img src="https://img.shields.io/github/release-date/godot-mobile-plugins/godot-admob?label=%20" /><img src="https://img.shields.io/github/v/release/godot-mobile-plugins/godot-admob?label=%20" hspace="4" /></a> | <a href="#"><img src="https://img.shields.io/github/downloads/godot-mobile-plugins/godot-admob/latest/total?label=latest" /><img src="https://img.shields.io/github/downloads/godot-mobile-plugins/godot-admob/total?label=total" hspace="4" /></a> | <a href="https://github.com/godot-mobile-plugins/godot-admob/stargazers"><img src="https://img.shields.io/github/stars/godot-mobile-plugins/godot-admob?style=plastic&label=%20" /></a> |
| <img src="https://raw.githubusercontent.com/godot-mobile-plugins/godot-connection-state/main/addon/src/main/icon.png" width="20"> | [Connection State](https://github.com/godot-mobile-plugins/godot-connection-state) | ✅ | ✅ | <a href="https://github.com/godot-mobile-plugins/godot-connection-state/releases"><img src="https://img.shields.io/github/release-date/godot-mobile-plugins/godot-connection-state?label=%20" /><img src="https://img.shields.io/github/v/release/godot-mobile-plugins/godot-connection-state?label=%20" hspace="4" /></a> | <a href="#"><img src="https://img.shields.io/github/downloads/godot-mobile-plugins/godot-connection-state/latest/total?label=latest" /><img src="https://img.shields.io/github/downloads/godot-mobile-plugins/godot-connection-state/total?label=total" hspace="4" /></a> | <a href="https://github.com/godot-mobile-plugins/godot-connection-state/stargazers"><img src="https://img.shields.io/github/stars/godot-mobile-plugins/godot-connection-state?style=plastic&label=%20" /></a> |
| <img src="https://raw.githubusercontent.com/godot-mobile-plugins/godot-deeplink/main/addon/src/main/icon.png" width="20"> | [Deeplink](https://github.com/godot-mobile-plugins/godot-deeplink) | ✅ | ✅ | <a href="https://github.com/godot-mobile-plugins/godot-deeplink/releases"><img src="https://img.shields.io/github/release-date/godot-mobile-plugins/godot-deeplink?label=%20" /><img src="https://img.shields.io/github/v/release/godot-mobile-plugins/godot-deeplink?label=%20" hspace="4" /></a> | <a href="#"><img src="https://img.shields.io/github/downloads/godot-mobile-plugins/godot-deeplink/latest/total?label=latest" /><img src="https://img.shields.io/github/downloads/godot-mobile-plugins/godot-deeplink/total?label=total" hspace="4" /></a> | <a href="https://github.com/godot-mobile-plugins/godot-deeplink/stargazers"><img src="https://img.shields.io/github/stars/godot-mobile-plugins/godot-deeplink?style=plastic&label=%20" /></a> |
| <img src="https://raw.githubusercontent.com/godot-mobile-plugins/godot-firebase/main/addon/src/main/icon.png" width="20"> | [Firebase](https://github.com/godot-mobile-plugins/godot-firebase) | ✅ | ✅ | <a href="https://github.com/godot-mobile-plugins/godot-firebase/releases"><img src="https://img.shields.io/github/release-date/godot-mobile-plugins/godot-firebase?label=%20" /><img src="https://img.shields.io/github/v/release/godot-mobile-plugins/godot-firebase?label=%20" hspace="4" /></a> | <a href="#"><img src="https://img.shields.io/github/downloads/godot-mobile-plugins/godot-firebase/latest/total?label=latest" /><img src="https://img.shields.io/github/downloads/godot-mobile-plugins/godot-firebase/total?label=total" hspace="4" /></a> | <a href="https://github.com/godot-mobile-plugins/godot-firebase/stargazers"><img src="https://img.shields.io/github/stars/godot-mobile-plugins/godot-firebase?style=plastic&label=%20" /></a> |
| <img src="https://raw.githubusercontent.com/godot-mobile-plugins/godot-inapp-review/main/addon/src/main/icon.png" width="20"> | [In-App Review](https://github.com/godot-mobile-plugins/godot-inapp-review) | ✅ | ✅ | <a href="https://github.com/godot-mobile-plugins/godot-inapp-review/releases"><img src="https://img.shields.io/github/release-date/godot-mobile-plugins/godot-inapp-review?label=%20" /><img src="https://img.shields.io/github/v/release/godot-mobile-plugins/godot-inapp-review?label=%20" hspace="4" /></a> | <a href="#"><img src="https://img.shields.io/github/downloads/godot-mobile-plugins/godot-inapp-review/latest/total?label=latest" /><img src="https://img.shields.io/github/downloads/godot-mobile-plugins/godot-inapp-review/total?label=total" hspace="4" /></a> | <a href="https://github.com/godot-mobile-plugins/godot-inapp-review/stargazers"><img src="https://img.shields.io/github/stars/godot-mobile-plugins/godot-inapp-review?style=plastic&label=%20" /></a> |
| <img src="https://raw.githubusercontent.com/godot-mobile-plugins/godot-native-camera/main/addon/src/main/icon.png" width="20"> | [Native Camera](https://github.com/godot-mobile-plugins/godot-native-camera) | ✅ | ✅ | <a href="https://github.com/godot-mobile-plugins/godot-native-camera/releases"><img src="https://img.shields.io/github/release-date/godot-mobile-plugins/godot-native-camera?label=%20" /><img src="https://img.shields.io/github/v/release/godot-mobile-plugins/godot-native-camera?label=%20" hspace="4" /></a> | <a href="#"><img src="https://img.shields.io/github/downloads/godot-mobile-plugins/godot-native-camera/latest/total?label=latest" /><img src="https://img.shields.io/github/downloads/godot-mobile-plugins/godot-native-camera/total?label=total" hspace="4" /></a> | <a href="https://github.com/godot-mobile-plugins/godot-native-camera/stargazers"><img src="https://img.shields.io/github/stars/godot-mobile-plugins/godot-native-camera?style=plastic&label=%20" /></a> |
| <img src="https://raw.githubusercontent.com/godot-mobile-plugins/godot-notification-scheduler/main/addon/src/main/icon.png" width="20"> | [Notification Scheduler](https://github.com/godot-mobile-plugins/godot-notification-scheduler) | ✅ | ✅ | <a href="https://github.com/godot-mobile-plugins/godot-notification-scheduler/releases"><img src="https://img.shields.io/github/release-date/godot-mobile-plugins/godot-notification-scheduler?label=%20" /><img src="https://img.shields.io/github/v/release/godot-mobile-plugins/godot-notification-scheduler?label=%20" hspace="4" /></a> | <a href="#"><img src="https://img.shields.io/github/downloads/godot-mobile-plugins/godot-notification-scheduler/latest/total?label=latest" /><img src="https://img.shields.io/github/downloads/godot-mobile-plugins/godot-notification-scheduler/total?label=total" hspace="4" /></a> | <a href="https://github.com/godot-mobile-plugins/godot-notification-scheduler/stargazers"><img src="https://img.shields.io/github/stars/godot-mobile-plugins/godot-notification-scheduler?style=plastic&label=%20" /></a> |
| <img src="https://raw.githubusercontent.com/godot-mobile-plugins/godot-oauth2/main/addon/src/main/icon.png" width="20"> | [OAuth 2.0](https://github.com/godot-mobile-plugins/godot-oauth2) | ✅ | ✅ | <a href="https://github.com/godot-mobile-plugins/godot-oauth2/releases"><img src="https://img.shields.io/github/release-date/godot-mobile-plugins/godot-oauth2?label=%20" /><img src="https://img.shields.io/github/v/release/godot-mobile-plugins/godot-oauth2?label=%20" hspace="4" /></a> | <a href="#"><img src="https://img.shields.io/github/downloads/godot-mobile-plugins/godot-oauth2/latest/total?label=latest" /><img src="https://img.shields.io/github/downloads/godot-mobile-plugins/godot-oauth2/total?label=total" hspace="4" /></a> | <a href="https://github.com/godot-mobile-plugins/godot-oauth2/stargazers"><img src="https://img.shields.io/github/stars/godot-mobile-plugins/godot-oauth2?style=plastic&label=%20" /></a> |
| <img src="https://raw.githubusercontent.com/godot-mobile-plugins/godot-qr/main/addon/src/main/icon.png" width="20"> | [QR](https://github.com/godot-mobile-plugins/godot-qr) | ✅ | ✅ | <a href="https://github.com/godot-mobile-plugins/godot-qr/releases"><img src="https://img.shields.io/github/release-date/godot-mobile-plugins/godot-qr?label=%20" /><img src="https://img.shields.io/github/v/release/godot-mobile-plugins/godot-qr?label=%20" hspace="4" /></a> | <a href="#"><img src="https://img.shields.io/github/downloads/godot-mobile-plugins/godot-qr/latest/total?label=latest" /><img src="https://img.shields.io/github/downloads/godot-mobile-plugins/godot-qr/total?label=total" hspace="4" /></a> | <a href="https://github.com/godot-mobile-plugins/godot-qr/stargazers"><img src="https://img.shields.io/github/stars/godot-mobile-plugins/godot-qr?style=plastic&label=%20" /></a> |
| <img src="https://raw.githubusercontent.com/godot-mobile-plugins/godot-share/main/addon/src/main/icon.png" width="20"> | [Share](https://github.com/godot-mobile-plugins/godot-share) | ✅ | ✅ | <a href="https://github.com/godot-mobile-plugins/godot-share/releases"><img src="https://img.shields.io/github/release-date/godot-mobile-plugins/godot-share?label=%20" /><img src="https://img.shields.io/github/v/release/godot-mobile-plugins/godot-share?label=%20" hspace="4" /></a> | <a href="#"><img src="https://img.shields.io/github/downloads/godot-mobile-plugins/godot-share/latest/total?label=latest" /><img src="https://img.shields.io/github/downloads/godot-mobile-plugins/godot-share/total?label=total" hspace="4" /></a> | <a href="https://github.com/godot-mobile-plugins/godot-share/stargazers"><img src="https://img.shields.io/github/stars/godot-mobile-plugins/godot-share?style=plastic&label=%20" /></a> |
| <img src="https://raw.githubusercontent.com/godot-mobile-plugins/godot-vision/main/addon/src/main/icon.png" width="20"> | [Vision](https://github.com/godot-mobile-plugins/godot-vision) | ✅ | ✅ | <a href="https://github.com/godot-mobile-plugins/godot-vision/releases"><img src="https://img.shields.io/github/release-date/godot-mobile-plugins/godot-vision?label=%20" /><img src="https://img.shields.io/github/v/release/godot-mobile-plugins/godot-vision?label=%20" hspace="4" /></a> | <a href="#"><img src="https://img.shields.io/github/downloads/godot-mobile-plugins/godot-vision/latest/total?label=latest" /><img src="https://img.shields.io/github/downloads/godot-mobile-plugins/godot-vision/total?label=total" hspace="4" /></a> | <a href="https://github.com/godot-mobile-plugins/godot-vision/stargazers"><img src="https://img.shields.io/github/stars/godot-mobile-plugins/godot-vision?style=plastic&label=%20" /></a> |

<br>

<a name="credits"></a>

# <img src="https://raw.githubusercontent.com/godot-mobile-plugins/godot-admob/main/addon/src/main/icon.png" width="24"> Credits

Developed by [Cengiz](https://github.com/cengiz-pz)

Based on [Godot Mobile Plugin Template v9](https://github.com/godot-mobile-plugins/godot-plugin-template/tree/v9)

Original repository: [Godot Admob Plugin](https://github.com/godot-mobile-plugins/godot-admob)

<br>

<a name="contributing"></a>

# <img src="https://raw.githubusercontent.com/godot-mobile-plugins/godot-admob/main/addon/src/main/icon.png" width="24"> Contributing

See [our guide](https://godot-mobile-plugins.github.io/godot-admob/contributing/) if you would like to contribute to this project.

<br>

# 💖 Support the Project

If this plugin has helped you, consider supporting its development! Every bit of support helps keep the plugin updated and bug-free.

| ✦ | Ways to Help | How to do it |
| :--- | :--- | :--- |
|✨⭐| **Spread the Word** | [Star this repo](https://github.com/godot-mobile-plugins/godot-admob/stargazers) to help others find it. |
|💡✨| **Give Feedback** | [Open an issue](https://github.com/godot-mobile-plugins/godot-admob/issues) or [suggest a feature](https://github.com/godot-mobile-plugins/godot-admob/issues/new). |
|🧩| **Contribute** | [Submit a PR](https://github.com/godot-mobile-plugins/godot-admob?tab=contributing-ov-file) to help improve the codebase. |
|❤️| **Buy a Coffee** | Support the maintainers on GitHub Sponsors or other platforms. |

<br>

## ⭐ Star History

[![Star History Chart](https://api.star-history.com/svg?repos=godot-mobile-plugins/godot-admob&type=date&theme=dark&legend=top-left)](https://www.star-history.com/?repos=godot-mobile-plugins%2Fgodot-admob&type=date&theme=dark&legend=top-left)
