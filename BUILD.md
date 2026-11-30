# BUILD.md — SeeLess AI Speech

## Prerequisites (Local Mac)

| Tool | Requirement |
|------|-------------|
| JDK | **17** (Temurin recommended) or 21 |
| Android SDK | API **35** platform + Build-Tools 35.x |
| Android Studio | Optional but recommended (sets SDK) |
| Gradle | **Do not** rely on global Gradle — use **`./gradlew`** only |
| Gradle Wrapper | **8.9** (bundled in `android/`) |

### One-time Android SDK packages

```text
platforms;android-35
build-tools;35.0.0
platform-tools
```

Create `android/local.properties` (not committed):

```properties
sdk.dir=/path/to/Android/sdk
```

On macOS with Android Studio default:

```properties
sdk.dir=/Users/YOU/Library/Android/sdk
```

## Environment check

```bash
./tools/check-build-env.sh
```

## Build debug APK

```bash
cd android
./gradlew :app:assembleDebug
```

APK output:

```text
android/app/build/outputs/apk/debug/app-debug.apk
```

## Clean / rebuild

```bash
cd android
./gradlew clean :app:assembleDebug
```

## Memory / OOM troubleshooting

Default `android/gradle.properties`:

```properties
org.gradle.jvmargs=-Xmx2g -XX:MaxMetaspaceSize=512m
```

If Metaspace OOM on a constrained machine, raise only on that machine (do not lower project defaults to extreme values that break Kotlin compile):

```bash
./gradlew :app:assembleDebug -Dorg.gradle.jvmargs="-Xmx4g -XX:MaxMetaspaceSize=1g"
```

Never commit machine-specific SDK paths or Gradle caches.

## Official build entry

Always:

```bash
./gradlew
```

Not `gradle` from PATH, unless regenerating the wrapper intentionally.
