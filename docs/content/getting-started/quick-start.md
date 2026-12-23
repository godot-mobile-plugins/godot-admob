---
title: Quick start
icon: fontawesome/solid/rocket
---

# <img src="../images/icon.png" width="20"> Quick Start

Add `Admob` node to your main scene and populate the ID fields of the node

- Debug IDs will only be used when your Godot app is run in debug mode
- Real IDs will only be used when the `is_real` field of the node is set to `true`
- `is_real` can also be changed at runtime, for example to use test ads in a sandbox build:
	- ads loaded after the change use the matching ad unit IDs and test device settings
	- ads that are already loaded keep their IDs; remove them and load them again to switch them
	- if `auto_configure_on_initialize` is disabled, call `set_request_configuration()` after changing `is_real`

There is also a [demo](https://github.com/godot-mobile-plugins/godot-admob/tree/main/demo) which can help you get started quickly.