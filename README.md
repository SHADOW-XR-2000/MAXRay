# MaxRay

Android Trusted Web Activity (TWA) launcher for MAX.

## Application

Package: com.shadowxr.maxray

Website: https://web.max.ru/

## Technology

- Kotlin
- Android SDK 35
- JDK 17
- Gradle 8.9
- Trusted Web Activity via Android Browser Helper / Chrome

## Access control

Before opening MAX:

1. Check VPN.
2. Check system proxy.
3. Determine public IP country.
4. Compare country with custom allowlist.

If any check fails, access is blocked.

## Region

45 allowed countries.

Country codes are configured in:

RegionConfig.ALLOWED_COUNTRIES

## Signing

One release keystore must be used for
all future application updates.

Never commit the keystore to GitHub.

## GitHub Secrets

ANDROID_KEYSTORE_BASE64
ANDROID_KEYSTORE_PASSWORD
ANDROID_KEY_ALIAS
ANDROID_KEY_PASSWORD

## Build

Debug:

gradle assembleDebug

Release:

gradle assembleRelease

## Release

Push a version tag:

v1.0.0

GitHub Actions will build and publish
a signed APK.

## Limitations

VPN and proxy detection is best-effort.

IP geolocation is approximate.

TWA requires reciprocal Digital Asset Links:
the app declares https://web.max.ru and the website
must publish the matching app package and signing
certificate at https://web.max.ru/.well-known/assetlinks.json.
If verification fails, Chrome falls back to a Custom Tab
with browser UI. This repository cannot configure max.ru.

Web Push is handled by Chrome and the MAX website,
not by an app-owned Firebase service.

Client-side access checks are not
tamper-proof.