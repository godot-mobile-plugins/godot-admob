---
title: Testing
icon: fontawesome/solid/vial
---

# <img src="../images/icon.png" width="24"> Testing

## Testing in Demo App

1. **Install plugin to demo:**
   ```bash
   ./script/build.sh -D
   ```

2. **Open demo project:**
   ```bash
   cd demo
   godot project.godot
   ```

3. **Configure test ads:**
    - Use test ad unit IDs from Google AdMob documentation
    - Edit `demo/main.gd` or relevant scene scripts

4. **Run and test features:**
    - Banner ads
    - Interstitial ads
    - Rewarded ads
    - App open ads
    - Native ads

## Android Testing

```bash
# Build and install
./script/build.sh -caD

# Export Android build from Godot
# Install on device/emulator
adb install demo/export/android/demo.apk

# View logs
adb logcat | grep -i AdmobPlugin
```

## iOS Testing (macOS only)

```bash
# Build and install
./script/build.sh -I -D

# Open in Xcode
cd demo
open ios/demo.xcodeproj

# Build and run on simulator/device from Xcode
```

## Automated Testing

Run all commands from the `common/` directory.

| Suite | Command | Results |
|-------|---------|---------|
| Android unit tests | `./gradlew :android:testDebugUnitTest` | `android/build/test-results/testDebugUnitTest/` |
| iOS unit tests (macOS only) | `./gradlew :ios:testiOS` | `ios/build/TestResults/` |
| Integration tests (headless Godot) | `./gradlew :addon:runIntegrationTests` | `addon/build/test-results/integrationTest/` |

Each task prints a TEST RESULTS table when it finishes and fails the build if any test failed.

### Integration Tests (headless Godot)

The integration tests start the Godot editor binary in headless mode (no window) and check the plugin's GDScript side: that the generated addon files load without errors, and that the `Admob` node behaves correctly when the mobile (Android/iOS) part of the plugin is missing, as on desktop. They do not need the Android SDK, Xcode or a device. Supported on macOS and Linux.

The tests run when `integrationTests.enabled=true` is set in `common/config/build.properties`. When the key is `false` or absent, `runIntegrationTests` only prints a notice.

The Godot version comes from `common/config/godot.properties`. The editor is downloaded once into `addon/godot-editor/<version>-<releaseType>/<platform>/`. Set `godot.editor.dir` in `common/local.properties` to keep it elsewhere (see [Local Configuration](configuration.md#local-configuration)).

| Step | Gradle Task | Description |
|------|-------------|-------------|
| 1 | `downloadGodotEditor` | Downloads the Godot editor from `godotengine/godot-builds` releases. Skipped when it is already cached. |
| 2 | `prepareIntegrationTestProject` | Generates the addon GDScript and assembles a Godot project in `addon/build/integration-test/project/` from `addon/src/test/integration/` plus the generated `addons/` folders. The demo project is not used. |
| 3 | `runIntegrationTests` | Imports the project so global classes are registered, then runs `res://runner/IntegrationTestRunner.gd`. The runner writes one JUnit XML file per suite. |

Errors and warnings that a test triggers on purpose (for example, a method called while the native plugin is missing) are printed by Godot as `ERROR:` or `WARNING:` lines. They are expected when the test passes.

```text
addon/src/test/integration/
├-- project.godot                    # Minimal project settings for the test project
├-- runner/
│   ├-- IntegrationTestRunner.gd     # Entry point: finds suites, runs tests, writes JUnit XML
│   ├-- IntegrationTest.gd           # Base class for test suites (assertions, expect_error)
│   └-- ErrorCollector.gd            # Captures engine errors so unexpected ones fail the test
└-- tests/
    ├-- test_admob_loading.gd          # Addon files load without errors
    └-- test_admob_without_native.gd   # Behavior when the mobile plugin is missing
```

To add a suite, add a `test_<topic>.gd` file to `addon/src/test/integration/tests/` that `extends IntegrationTest`, and add methods whose names start with `test_`. Tests may use `await`; optional `before_each()` and `after_each()` run around every test.

```gdscript
extends IntegrationTest


func test_node_can_be_added_to_tree() -> void:
	var __node: Admob = Admob.new()
	tree.root.add_child(__node)
	await wait_frames()
	expect_warning("singleton not found")  # Expected: no native plugin on desktop
	assert_true(__node.is_inside_tree())
	__node.free()
```

Available helpers: `assert_true`, `assert_false`, `assert_eq`, `assert_not_null`, `expect_error(substring, count = 1)`, `expect_warning(substring, count = 1)`, `wait_frames(count = 1)` and the `tree` (`SceneTree`) property.

Every engine error logged during a test fails the test unless the test consumes it with `expect_error()`. Warnings don't fail a test; use `expect_warning()` to check that one was logged.
