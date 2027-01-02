# PekComics

Android app for reading comics and seeing when new ones come out.

It is at its start. You choose the folder where you keep your comics, and the app
shows their covers and how far you have read each one. It opens CBZ, CBR
and PDF files.

| | |
|---|---|
| **Language** | Kotlin |
| **UI** | Jetpack Compose, Material 3 |
| **DI** | Hilt (KSP) |
| **Build** | Gradle, Java 17, minSdk 26, targetSdk 36 |

## Getting started

The code that all Pek apps share is in its own repository,
[pek-platform](https://github.com/AxmedStark/pek-platform). This one links to a
commit of it, in the folder `pek-platform`. Load it after cloning, and again
whenever a pull changed the link:

```bash
git submodule update --init
```

Download `google-services.json` from the Firebase console into `app/`. It is
gitignored. Without access to the project, this placeholder is enough to build and
test, only the sign-in does not work:

```bash
cp .github/ci/firebase-placeholder.json app/google-services.json
```

```bash
./gradlew assembleDevDebug
```

## Common commands

```bash
./gradlew assembleDevDebug          # build for development
./gradlew test                      # all unit tests
./gradlew :core:archive:connectedDebugAndroidTest  # CBR files, needs an emulator or a phone
./gradlew lintDevDebug              # lint
./gradlew detekt                    # Kotlin code checks, rules in pek-platform/config/detekt.yml
./gradlew spotlessApply             # format the code, rules in .editorconfig
./gradlew :koverHtmlReportCoverage  # test coverage, opens from build/reports/kover/htmlCoverage
./gradlew assembleProdRelease       # minified release build
```

To change shared code, open a pull request in
[pek-platform](https://github.com/AxmedStark/pek-platform#change-something), then
move the link here. Dependabot suggests that once a week.

## Changes

Every change is a pull request to `main`. It raises the version in
`version.properties` and adds an entry to [CHANGELOG.md](CHANGELOG.md).

Three GitHub Actions workflows:

| Workflow | Trigger | What it does |
|---|---|---|
| [`pr.yml`](.github/workflows/pr.yml) | PR / push to `main` | code format and detekt, and three jobs at the same time: all tests with coverage, `devDebug` with lint, and `prodRelease` with R8. `Build, test and lint` passes when all three did |
| [`qa.yml`](.github/workflows/qa.yml) | tag `test-*` | build `devDebug` and `prodDebug` and send both to the testers |
| [`release.yml`](.github/workflows/release.yml) | tag `rel-*`, or manual | check the commit, build a **signed** `bundleProdRelease`, verify the signature, wait for approval, upload to Google Play |

`main` is protected: nobody can push to it or delete it, and a pull request needs
`Build, test and lint` and `detekt`.

## Test builds for QA

Push a tag `test-<version>.<build number>`, on any commit, also before the merge:

```bash
git tag test-0.1.21.1 && git push origin test-0.1.21.1
```

The testers get `devDebug` and `prodDebug` in Firebase App Tester, with the tag and
the changes of this version. Raise the last number for the next build:
`test-0.1.21.2`. The version must match `version.properties`. A `test-` tag never
reaches Google Play.

Set up once:

1. In the Firebase console, add two Android apps, `az.pekstudios.pekcomics` and `az.pekstudios.pekcomics.debug`. Then App Distribution → **Get started**, once for each of them (choose the app at the top).
2. In Google Cloud Shell, in a clone of this repo. Run it again to add testers:

```bash
bash .github/scripts/setup-qa-build.sh <project-id> <tester email>
```

3. Settings → Environments → `qa`, open only to tags `test-*`. Add four **variables**:

| Variable | Where it comes from |
|---|---|
| `GCP_WORKLOAD_IDENTITY_PROVIDER` | the script prints it |
| `GCP_QA_SERVICE_ACCOUNT` | the script prints it |
| `FIREBASE_APP_ID_DEV` | Firebase console → Project settings → the app `az.pekstudios.pekcomics.debug` → App ID |
| `FIREBASE_APP_ID_PROD` | the same for `az.pekstudios.pekcomics` |

4. Add a debug key, so that a new test build installs over the last one:

```bash
base64 -i ~/.android/debug.keystore | gh secret set QA_KEYSTORE_BASE64 --env qa --repo AxmedStark/PekComics
```

5. Add the Firebase config, so that the sign-in works in the test builds:

```bash
base64 -i app/google-services.json | gh secret set GOOGLE_SERVICES_JSON_BASE64 --env qa --repo AxmedStark/PekComics
```

## Releases

Push a tag `rel-<version>.<build number>` on a commit of `main`:

```bash
git tag rel-0.1.21.1 && git push origin rel-0.1.21.1
```

Wait for the build, then open the run on GitHub and approve the upload.

The release is refused if the commit is not on `main`, CI has not passed on it, the
tag does not match `version.properties`, `CHANGELOG.md` has no entry for the version,
or the environment `play-store` has no reviewer. The rules are in
`.github/scripts/check-release.sh`.

The last number of the tag is the build number, from 1 to 999. Raise it for every
upload of the same version, because Google Play takes each `versionCode` only once.
It has nothing to do with the numbers of the `test-` tags. A tag goes to the
**internal** track. Run the workflow by hand, with a new build number, to choose
another. Production goes to 10% of users first unless you choose another share.

These secrets are needed once:

| Secret | Where | How to produce it |
|---|---|---|
| `PEKCOMICS_KEYSTORE_BASE64` | Secrets and variables → Actions | `base64 -i upload.jks \| pbcopy` |
| `PEKCOMICS_KEYSTORE_PASSWORD` | the same | Keystore password |
| `PEKCOMICS_KEY_ALIAS` | the same | Signing key alias |
| `PEKCOMICS_KEY_PASSWORD` | the same | Signing key password |
| `PLAY_SERVICE_ACCOUNT_JSON` | Environments → `play-store` | JSON key of a Google Cloud service account that is invited in Play Console → Users and permissions (paste the whole file) |

## License

All rights reserved. The code is public so that you can read it, but it is not open
source: please don't copy, change, publish or reuse it. See [LICENSE](LICENSE).
