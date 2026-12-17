[![Leo Version](https://jitpack.io/v/com.leovp/android.svg)](https://jitpack.io/#com.leovp/android)
[![Kotlin Version](https://img.shields.io/badge/Kotlin-2.3.10-blue)](https://kotlinlang.org)
[![AGP](https://img.shields.io/badge/AGP-9.1.0-orange)](https://developer.android.com/studio/releases/gradle-plugin)
[![Gradle](https://img.shields.io/badge/Gradle-9.4.0-green)](https://gradle.org)

[![Android Studio](https://img.shields.io/badge/Android_Studio_Panda_2_|_2025.3.2-green)](https://developer.android.com/studio)
[![Build Java Version](https://img.shields.io/badge/JDK-17.0.6-green)](https://www.oracle.com/java/technologies/javase/jdk17-archive-downloads.html)
[![Compatibility Java Version](https://img.shields.io/badge/Compatibility_Java_-17-green)](https://www.oracle.com/java/technologies/javase/jdk11-archive-downloads.html)
[![NDK](https://img.shields.io/badge/NDK-25.2.9519653-green)](https://developer.android.com/ndk/downloads)

[![CodeFactor](https://www.codefactor.io/repository/github/yhz61010/androidshowcase/badge)](https://www.codefactor.io/repository/github/yhz61010/androidshowcase)
[![AI-Assisted](https://img.shields.io/badge/AI--Assisted_Since-2026--03--26-blueviolet)](#ai-assisted-development)

An Android kotlin showcase project by using Jetpack Compose UI.

Using `Android + Jetpack Compose UI + Kotlin + ktlint + Detekt + Gradle Kotlin DSL + Version Catalog(TOML)`

## AI-Assisted Development

> **Since `2026-03-26`, this project has officially adopted AI-assisted development and code review.**

That date marks commit [`b2b1eb7`](../../commit/b2b1eb7) ("Add framework documentation and local IDE settings"), which brought the AI collaboration setup into version control. From that point on, features, refactorings and reviews have been carried out with AI agents in the loop, driven by specifications that live next to the code:

- [`CLAUDE.md`](CLAUDE.md) - repository guide for Claude Code: build commands, module architecture, MVI/navigation conventions and the project-specific pitfalls.
- [`00-skills/`](00-skills) - the framework and coding standard of this project, the general Android specification, and the project generator skill (added on `2026-04-01`, renamed from `.skills/` on `2026-04-02`).
- `.claude/settings.local.json` - the agent tool permissions used while working on this repository.

Conventions in effect: commit messages and code comments are written in English, while newly authored project documentation (`CLAUDE.md`, `00-skills/`) is written in Chinese.

## Attention
Project configurations:
- `minSdk` is `25` (Android 7.1.1)
- `targetSdk` is `36` (Android 16 - Baklava)

## Features
- 100% Kotlin-only template.
- 100% Gradle Kotlin DSL setup.
- Dependency versions managed via `Gradle Version Catalog`.
- Sample Espresso, Instrumentation & JUnit tests.
- Kotlin Static Analysis via detekt and ktlint.

## Gradle Setup
This template is using [**Gradle Kotlin DSL**](https://docs.gradle.org/current/userguide/kotlin_dsl.html) as well as the [Plugin DSL](https://docs.gradle.org/current/userguide/plugins.html#sec:plugins_block) to setup the build.

Dependencies are centralized inside the `Gradle Version Catalog` in the [libs.versions.toml](gradle/libs.versions.toml) file in the `gradle` folder.

## Static Analysis
This template is using [**detekt**](https://github.com/detekt/detekt) to analyze the source code, 
with the configuration that is stored in the [detekt.yml](config/detekt.yml) file (the file has been generated with the `detektGenerateConfig` task). 
It also uses the **detekt-formatting** plugin which includes the ktlint rules (see https://detekt.dev/docs/rules/formatting/).

###  Runs the ktlint formatter on all kotlin sources in this project.
```kotlin
./gradlew ktlintFormat
```

### Displays the dependency updates for the project.
```kotlin
./gradlew dependencyUpdates
```

### Runs ktlint on all kotlin sources in this project.
```kotlin
./gradlew ktlintCheck
```

### Runs detekt
```kotlin
./gradlew detekt
```

### Check All
```kotlin
./gradlew staticCheck
```

### Gradle plugin for updating a project version catalog 
[version-catalog-update-plugin](https://github.com/littlerobots/version-catalog-update-plugin)

## How to enable and run jacoco
1. Add following line before `plugins` in your module-level `build.gradle.kts`:
```kotlin
apply(from = "../config/jacoco.gradle.kts")
```
2. Add `jacoco` plugin to the module which you want to check. Modify your module-level `build.gradle.kts` as following:
```kotlin
plugins {
    // Your other plugins.
    jacoco
}
```
3. After `Sync` project, you'll get two tasks `jacocoTestReport` and `jacocoCoverageVerification`.
Run them as you wish.

## Enable sonarqube
Add `sonarqube` plugin to the module which you want to check. Modify your module-level `build.gradle.kts` as following:
```kotlin
plugins {
    // Your other plugins.
    alias(libs.plugins.sonarqube)
}
```
