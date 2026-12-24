---
title: GitHub Workflows
icon: fontawesome/brands/github
---

# GitHub Actions Workflows

This document describes each GitHub Actions workflow in `.github/workflows/`, covering what it does, when it runs, and which tools it relies on.

## Android Build

**Workflow file:** `android-ci.yml`

**Trigger:** Pull requests targeting `main` that touch any of the following paths:

- `common/config/**`
- `common/**/*.gradle.kts`
- `android/config/**`
- `android/src/**`
- `android/**/*.gradle.kts`

**Runner:** `ubuntu-24.04`

**Purpose:** Check that the Android plugin builds and its unit tests pass after each PR submission.

**What it does:** Builds a debug Android AAR by invoking the `buildAndroidDebug` Gradle task from the `common` project directory, then runs `./gradlew :android:printTestSummary`, which runs the Android unit tests, creates the coverage report and prints the TEST RESULTS and CODE COVERAGE tables. The JUnit XML results are uploaded as the `android-test-results` artifact even when tests fail, and the job then fails if any test failed. Before running the build, the workflow sets up the full toolchain: Node.js 24 (via the shared `install-node` composite action, which uses `actions/setup-node`, or a manual tarball download when run locally with [act](https://github.com/nektos/act)), JDK 17 (Temurin distribution), and the Android SDK.

**Steps summary:**

| Step | Description |
|------|-------------|
| Checkout | Checks out the repository |
| Install Node | Uses the shared `.github/actions/install-node` composite action |
| Set up JDK | Installs Temurin JDK 17 with Gradle caching |
| Setup Android SDK | Installs the Android SDK via `android-actions/setup-android` |
| Make Gradle wrapper executable | `chmod +x common/gradlew` |
| Build Android debug | Runs `./gradlew buildAndroidDebug` from `common/` |
| Run Android unit tests | Runs `./gradlew :android:printTestSummary` from `common/` (continues on error) |
| Upload Android test results | Uploads `android/build/test-results/testDebugUnitTest/` |
| Fail job if tests failed | Re-fails the job after the upload |

## Android Code Style

**Workflow file:** `android-style.yml`

**Trigger:** Pull requests targeting `main` that touch any of the following paths:

- `android/src/**/*.java`
- `android/src/**/*.kt`
- `android/src/**/*.xml`

**Runner:** `ubuntu-24.04`

**What it does:** Enforces code style on all Android source files. Four independent checks are run in sequence:

1. **ktlint** - validates Kotlin source files against the project's ktlint rules. `*Plugin.kt` files are excluded.
2. **Checkstyle** - validates Java source files using the project's Checkstyle configuration at `.github/config/checkstyle.xml`. Checkstyle is downloaded directly from its GitHub releases at version 12.3.1.
3. **Prettier + XML plugin** - validates Android XML resource files using Prettier with the `@prettier/plugin-xml` plugin, configured by `.github/config/prettier.xml.json`.
4. **editorconfig-checker** - verifies that all `.java`, `.kt`, and `.xml` files comply with the repository's EditorConfig rules (final newlines, no trailing whitespace).

**Steps summary:**

| Step | Description |
|------|-------------|
| Checkout | Checks out the repository |
| Set up Java | Installs Temurin JDK 21 |
| Install ktlint | Uses the shared `.github/actions/install-ktlint` composite action |
| Run ktlint | Lints `android/src/**/*.kt`, excluding `*Plugin.kt` |
| Run Checkstyle | Downloads and runs Checkstyle 12.3.1 against `android/src` |
| Install Node | Uses the shared `.github/actions/install-node` composite action |
| Install Prettier and XML plugin | Runs `npm install --save-dev prettier @prettier/plugin-xml` |
| Check XML formatting | Runs `npx prettier --check` on `android/src/**/*.xml` |
| Install editorconfig-checker | Uses the shared `.github/actions/install-ec` composite action |
| Verify EditorConfig | Runs `editorconfig-checker` on all `.java`, `.kt`, and `.xml` files under `android/src` |

## Auto Label Issues

**Workflow file:** `auto-label-issues.yml`

**Trigger:** A new issue is opened.

**Runner:** `ubuntu-latest`

**Permissions:** `issues: write`, `contents: read`

**Secrets:** `GEMINI_API_KEY`

**What it does:** Labels each new issue using Google Gemini. The workflow reads the label names and descriptions from `.github/config/labels.yml`, sends them to Gemini together with the issue title and body, and asks for a JSON array of label names. A response schema limits the answer to the configured labels. The workflow tries `gemini-2.5-flash` first and falls back to `gemini-2.5-flash-lite`. Each model gets up to 5 attempts, with exponential backoff, for transient errors (timeouts, rate limiting, server and network errors). If both models keep failing with transient errors, the issue is left unlabeled and the run ends with a warning instead of failing. Any other error fails the run. The selected labels are applied with `gh issue edit`.

**Steps summary:**

| Step | Description |
|------|-------------|
| Checkout | Checks out the repository |
| Set up Python | Installs Python 3.x |
| Install Dependencies | Runs `pip install pyyaml google-genai` |
| Load Labels Configuration | Reads `.github/config/labels.yml` and outputs the label names and descriptions as JSON |
| Analyze Issue with Gemini | Asks Gemini for matching labels, with retries and a fallback model |
| Apply Labels to Issue | Runs `gh issue edit --add-label` when Gemini selected at least one label |

## Documentation

**Workflow file:** `docs.yml`

**Trigger:** Pushes to `main` that touch any of the following paths:

- `docs/content/**`
- `.github/workflows/docs.yml`
- `docs/zensical.toml`

**Runner:** `ubuntu-24.04`

**Permissions:** `contents: read`, `pages: write`, `id-token: write`

**Concurrency:** Only one deployment runs at a time (`group: pages`); any in-progress run is cancelled when a new one starts.

**What it does:** Builds and deploys the project's documentation site to GitHub Pages using the [Zensical](https://pypi.org/project/zensical/) static site generator. The built site is written to `docs/site/`, uploaded as a Pages artifact, and then deployed.

**Steps summary:**

| Step | Description |
|------|-------------|
| Configure Pages | Configures the GitHub Pages environment |
| Checkout | Checks out documentation and its configuration using sparse checkout |
| Setup Python | Installs Python 3.x |
| Install Dependencies | Runs `pip install zensical` |
| Build Documentation | Runs `zensical build --clean --config-file docs/zensical.toml` |
| Upload Pages | Uploads `docs/site` as a Pages artifact |
| Deploy Pages | Deploys the uploaded artifact to GitHub Pages |

## GDScript Code Style

**Workflow file:** `gdscript-style.yml`

**Trigger:** Pull requests targeting `main` that touch any of the following paths:

- `addon/src/**/*.gd`
- `demo/**/*.gd`

**Runner:** `ubuntu-24.04`

**What it does:** Validates GDScript formatting across the addon and demo directories using two tools:

1. **gdformat** (from [gdtoolkit](https://github.com/Scony/godot-gdscript-toolkit)) - checks formatting compliance with `--check` (dry run). The `.gdformatrc` configuration file is copied from `.github/config/` to the working directory before checking. Certain auto-generated files are excluded: `AdmobPlugin.gd` and `MediationNetwork.gd` in the addon. Files under `demo/addons/` are also excluded.
2. **editorconfig-checker** - verifies final newlines and no trailing whitespace on all `.gd` files (same exclusion for `demo/addons/`).

**Steps summary:**

| Step | Description |
|------|-------------|
| Checkout | Checks out the repository |
| Install gdtoolkit | Creates a Python venv at `/opt/gdtoolkit`, installs `gdtoolkit`, adds it to `$GITHUB_PATH` |
| Verify Formatting | Copies `.gdformatrc`, runs `gdformat --check` on addon and demo `.gd` files |
| Install editorconfig-checker | Uses the shared `.github/actions/install-ec` composite action |
| Verify EditorConfig | Runs `editorconfig-checker` on all `.gd` files in addon and demo |

## Gradle Kotlin DSL Style

**Workflow file:** `gradle-kts-style.yml`

**Trigger:** Pull requests targeting `main` that touch any of the following paths:

- `**/*.gradle.kts`

**Runner:** `ubuntu-24.04`

**What it does:** Validates formatting of all Gradle Kotlin DSL build files using two tools:

1. **ktlint 1.8.0** - checks all `*.gradle.kts` files at the root of `addon/`, `android/`, and `common/`.
2. **editorconfig-checker 3.6.1** - verifies final newlines and no trailing whitespace on the same set of files.

**Steps summary:**

| Step | Description |
|------|-------------|
| Checkout | Checks out the repository |
| Install Node | Uses the shared `.github/actions/install-node` composite action |
| Set up JDK | Installs Temurin JDK 17 |
| Install ktlint | Uses the shared `.github/actions/install-ktlint` composite action with version `1.8.0` |
| Run ktlint | Runs `ktlint` on all `*.gradle.kts` files in `addon/`, `android/`, and `common/` |
| Install editorconfig-checker | Uses the shared `.github/actions/install-ec` composite action with version `3.6.1` |
| Verify EditorConfig | Runs `editorconfig-checker` on the same set of files |

## iOS Build

**Workflow file:** `ios-ci.yml`

**Trigger:** Pull requests targeting `main` that touch any of the following paths:

- `common/config/**`
- `common/**/*.gradle.kts`
- `ios/config/**`
- `ios/src/**`
- `ios/**/*.gradle.kts`
- `ios/*.xcodeproj/**`

**Runner:** `macos-latest`

**Timeout:** 60 minutes for the job

**Purpose:** Check that the iOS plugin builds and its unit tests pass after each PR submission.

**What it does:** Builds a debug iOS xcframework by running the `buildiOSDebug` Gradle task from the `common` project directory. This task downloads the Godot headers, validates the Godot, Swift and platform versions, and depends on GDScript generation, iOS config generation and SPM dependency management before running the Xcode build itself. The workflow then runs `./gradlew :ios:testiOS`, which runs the iOS unit tests on the test destination configured in `ios/config/ios.properties` and prints the TEST RESULTS table. The test results are uploaded as the `ios-test-results` artifact even when tests fail, and the job then fails if any test failed.

**Steps summary:**

| Step | Description |
|------|-------------|
| Checkout | Checks out the repository |
| Install Node | Uses the shared `.github/actions/install-node` composite action |
| Read iOS config | Reads `test_destination_name` from `ios/config/ios.properties` |
| Set up JDK | Installs Temurin JDK 17 with Gradle caching |
| Make Gradle wrapper executable | `chmod +x common/gradlew` |
| Build iOS debug | Runs `./gradlew buildiOSDebug` from `common/` (20-minute timeout) |
| Run iOS unit tests | Runs `./gradlew :ios:testiOS` from `common/` (30-minute timeout, continues on error) |
| Upload iOS test results | Uploads `ios/build/TestResults/` |
| Fail job if tests failed | Re-fails the job after the upload |

## iOS Code Style

**Workflow file:** `ios-style.yml`

**Trigger:** Pull requests targeting `main` that touch any of the following paths:

- `ios/src/**/*.m`
- `ios/src/**/*.mm`
- `ios/src/**/*.h`
- `ios/src/**/*.swift`

**Runner:** `macos-latest`

**What it does:** Validates code style on all iOS source files. Three independent checks are run:

1. **SwiftLint** - lints Swift files under `ios/src/` using the configuration at `.github/config/.swiftlint.yml`. Output is formatted for GitHub Actions annotations.
2. **clang-format** - performs a dry-run check (`--dry-run --Werror`) on all Objective-C and Objective-C++ files (`.m`, `.mm`, `.h`) using the style rules in `.github/config/.clang-format`.
3. **editorconfig-checker** - verifies final newlines and no trailing whitespace on all `.m`, `.mm`, `.h`, and `.swift` files (installed via Homebrew).

**Steps summary:**

| Step | Description |
|------|-------------|
| Checkout | Checks out the repository |
| Install SwiftLint | Runs `brew install swiftlint` |
| Install clang-format | Runs `brew install clang-format` |
| Run SwiftLint | Runs `swiftlint lint` on all `*.swift` files under `ios/src` |
| Run clang-format check | Runs `clang-format --dry-run --Werror` on all `.m`, `.mm`, `.h` files under `ios/src` |
| Install editorconfig-checker | Runs `brew install editorconfig-checker` |
| Verify EditorConfig | Runs `editorconfig-checker` on all iOS source files |

## Integration CI

**Workflow file:** `integration-ci.yml`

**Trigger:** Pull requests targeting `main` that touch any of the following paths:

- `common/config/**`
- `common/**/*.gradle.kts`
- `common/build-logic/src/**`
- `addon/config/**`
- `addon/src/**`
- `addon/**/*.gradle.kts`

**Runner:** `ubuntu-24.04`

**What it does:** Runs `./gradlew :addon:runIntegrationTests` from `common/`, which downloads the Godot editor for the configured Godot version, runs the headless integration tests and prints the TEST RESULTS table (see [Testing](testing.md#integration-tests-headless-godot)). The JUnit XML results are uploaded as the `integration-test-results` artifact even when tests fail, and the job then fails if any test failed. The step is skipped (and the job passes) when `integrationTests.enabled` is not `true`.

**Steps summary:**

| Step | Description |
|------|-------------|
| Checkout | Checks out the repository |
| Set up JDK | Installs Temurin JDK 17 |
| Make Gradle wrapper executable | `chmod +x common/gradlew` |
| Run integration tests | Runs `./gradlew :addon:runIntegrationTests` (continues on error) |
| Upload integration test results | Uploads `addon/build/test-results/integrationTest/` |
| Fail job if tests failed | Re-fails the job after the upload |

## Label Sync

**Workflow file:** `label-sync.yml`

**Trigger:** Pushes to `main` that touch `.github/config/labels.yml`.

**Runner:** `ubuntu-latest`

**Permissions:** `issues: write`

**What it does:** Syncs the repository's issue labels with `.github/config/labels.yml` using [EndBug/label-sync](https://github.com/EndBug/label-sync). Labels in the file are created or updated, and labels that are not in the file are deleted (`delete-other-labels: true`). The same file lists the labels that the [Auto Label Issues](#auto-label-issues) workflow can apply.

**Steps summary:**

| Step | Description |
|------|-------------|
| Checkout | Checks out only `.github/config/labels.yml` using sparse checkout |
| Label Sync | Runs `EndBug/label-sync@v2` with `.github/config/labels.yml` |

## Properties File Style

**Workflow file:** `properties-style.yml`

**Trigger:** Pull requests targeting `main` that touch any of the following paths:

- `common/config/*.properties`
- `ios/config/*.properties`

**Runner:** `ubuntu-24.04`

**What it does:** Validates that all `.properties` configuration files comply with the repository's EditorConfig rules (final newlines and no trailing whitespace) using **editorconfig-checker**.

**Steps summary:**

| Step | Description |
|------|-------------|
| Checkout | Checks out the repository |
| Install editorconfig-checker | Uses the shared `.github/actions/install-ec` composite action |
| Validate properties formatting | Runs `editorconfig-checker` on `common/config/*.properties` and `ios/config/*.properties` |

## Release on Milestone

**Workflow file:** `release-on-milestone.yml`

**Trigger:** A milestone is closed, or the workflow is run manually (`workflow_dispatch`) with a `version` input such as `1.0`.

**Runner:** `macos-latest`

**Permissions:** `contents: write`

**What it does:** Builds the release archives and creates a draft GitHub release. The job is skipped in the template repository. It first checks that `pluginVersion` in `common/config/plugin.properties` matches the milestone title (or the `version` input), and fails if they differ. It then runs `./gradlew createArchives` from `common/` and writes `release/gmp-release.json`, which the [GMP Menu](https://github.com/godot-mobile-plugins/gmp-menu) catalog reads to list the release with its minimum Godot version and supported platforms. Finally, it creates a draft release tagged `v<version>`, with the Android, iOS and Multi archives and `gmp-release.json` attached. The release notes list the milestone's closed issues and the Godot version the release was tested against. See [Releases](releases.md) for the release checklist.

**Steps summary:**

| Step | Description |
|------|-------------|
| Checkout | Checks out the repository with full history (`fetch-depth: 0`) |
| Read plugin config | Reads `pluginNodeName`, `pluginVersion`, `godotVersion` and `godotReleaseType` from `common/config/` |
| Validate plugin version matches milestone or input | Fails if `pluginVersion` differs from the milestone title or `version` input |
| Install Node | Uses the shared `.github/actions/install-node` composite action |
| Set up JDK | Installs Temurin JDK 17 with Gradle caching |
| Grant execute permission for Gradle wrapper | `chmod +x common/gradlew` |
| Setup Android SDK | Installs the Android SDK via `android-actions/setup-android` |
| Run createArchives | Runs `./gradlew createArchives` from `common/` |
| Locate release archives | Finds the Android, iOS and Multi zip files in `release/` |
| Write gmp-release.json | Writes `release/gmp-release.json` for the GMP Menu catalog |
| Create draft release | Runs `gh release create --draft` with the archives and `gmp-release.json` attached |

## Script Code Style

**Workflow file:** `script-style.yml`

**Trigger:** Pull requests targeting `main` that touch any of the following paths:

- `script/**/*.sh`
- `script/**/*.rb`

**Runner:** `ubuntu-24.04`

**What it does:** Validates coding style for all shell and Ruby scripts under `script/`. Three tools are run in sequence:

1. **ShellCheck** (v0.11.0) - static analysis for shell scripts (`*.sh`). Downloaded as a pre-built binary.
2. **RuboCop** (1.85.0) - lints Ruby scripts using the configuration at `.github/config/.rubocop.yml`.
3. **editorconfig-checker** - verifies final newlines and no trailing whitespace on all `.sh` and `.rb` files.

**Steps summary:**

| Step | Description |
|------|-------------|
| Checkout | Checks out the repository |
| Install Node | Uses the shared `.github/actions/install-node` composite action |
| Install ShellCheck | Downloads ShellCheck v0.11.0 binary and adds it to `$GITHUB_PATH` |
| Run ShellCheck | Runs `shellcheck` on all `*.sh` files under `script/` |
| Set up Ruby | Installs Ruby 3.2 via `ruby/setup-ruby` with bundler cache |
| Install RuboCop | Runs `gem install rubocop -v 1.85.0` |
| Run RuboCop | Runs `rubocop --config .github/config/.rubocop.yml script` |
| Install editorconfig-checker | Uses the shared `.github/actions/install-ec` composite action |
| Verify EditorConfig | Runs `editorconfig-checker` on all `.sh` and `.rb` files under `script/` |

## YAML Style

**Workflow file:** `yaml-style.yml`

**Trigger:** Pull requests targeting `main` that touch any of the following paths:

- `.github/**/*.yml`
- `.github/**/*.yaml`

**Runner:** `ubuntu-latest`

**What it does:** Checks the YAML files under `.github/` (workflows, composite actions, issue and discussion templates, configuration) with two tools:

1. **yamllint** - checks YAML style using the configuration at `.github/config/.yamllint.yml`.
2. **actionlint** - checks GitHub Actions workflow syntax and expressions.

**Steps summary:**

| Step | Description |
|------|-------------|
| Checkout | Checks out the repository |
| Install Linting Tools | Installs yamllint and downloads actionlint |
| Run yamllint | Runs `yamllint .github/ --config-file .github/config/.yamllint.yml` |
| Run actionlint | Runs `actionlint` from the repository root |

To fix YAML formatting locally, run `yamlfix` with the configuration at `.github/config/.yamlfix.toml`.

## Shared Composite Actions

Several workflows reference local composite actions under `.github/actions/` rather than repeating installation steps inline. The following shared actions are used across multiple workflows:

| Action | Used by |
|--------|---------|
| `install-node` | `android-ci`, `android-style`, `gradle-kts-style`, `ios-ci`, `release-on-milestone`, `script-style` |
| `install-ktlint` | `android-style`, `gradle-kts-style` |
| `install-ec` | `android-style`, `gdscript-style`, `gradle-kts-style`, `properties-style`, `script-style` |
