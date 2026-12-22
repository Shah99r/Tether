# JUnit Test Report — Tether (Android Anti-Theft App)

**Course:** Software Construction and Development (SCD)  
**Student:** Wasiq Ashfaq — 242230  
**Project:** Tether — Android Anti-Theft & Offline BLE Radar Tracking  
**Test Framework:** JUnit 4.13.2 (JUnit 4)  
**Test File:** `tests/TetherTest.java`  
**Date:** 22 December 2026

## 1. Objective

This report documents the automated JUnit 4 unit testing performed on the **Tether** Android anti-theft application. The purpose is to verify the core business logic of the app — BLE proximity/radar calculations, BLE beacon payload generation, remote SMS command parsing, PIN validation, location formatting/selection, SIM signature hashing, and the security-log model — using repeatable JVM unit tests that need no emulator or physical device.

## 2. Design for Testability

Pure-Java logic that was previously embedded inside Android components was extracted into two plain Java classes without changing the app behaviour:

- **`TetherLogic.java`** — RSSI EMA smoothing, distance estimation, proximity zones/colours, vibration interval, compass sector/arrow calculations, BLE payload formatting, SMS command parsing/severity, Google Maps link formatting, location freshness/accuracy selection, and SHA-256 hashing.
- **`PinValidator.java`** — PIN setup and PIN change validation rules.

The Android components (`BleRadarActivity`, `Prefs`, `SmsCommandReceiver`, `PinActivity`, `ResetPinActivity`, `LocationHelper`, `SimChangeReceiver`) now delegate to these classes. `SecurityLog` is already a pure model and is tested directly.

Test file (all 59 test cases): `tests/TetherTest.java` (class `com.example.tether.TetherTest`)  
Test runner script: `tests/run-tests.sh`  
JUnit dependency and test source folder configured in `app/build.gradle`: `testImplementation 'junit:junit:4.13.2'`, `java.srcDirs = ['../tests']`

## 3. Test Environment

| Item | Detail |
| --- | --- |
| Language | Java (Android `sourceCompatibility` / `targetCompatibility` 17) |
| Test framework | JUnit 4.13.2 + Hamcrest Core 1.3 |
| Build configuration | Gradle 8.7, Android Gradle Plugin 8.5.2 |
| Device / emulator | Not required — local JVM unit tests |
| Test file | `tests/TetherTest.java` (single test class `com.example.tether.TetherTest`) |
| Test runner | `org.junit.runner.JUnitCore com.example.tether.TetherTest` |
| Operating system | Linux |

## 4. Test Suite Summary

All 59 test cases are defined in a single JUnit test file: `tests/TetherTest.java` (`com.example.tether.TetherTest`). They are grouped below by area for readability.

| Test group (in `TetherTest.java`) | Area covered | Tests | Passed | Failed | Status |
| --- | --- | ---: | ---: | ---: | --- |
| Security log model tests | Security audit log model | 4 | 4 | 0 | PASS |
| BLE radar logic tests | BLE proximity radar calculations | 17 | 17 | 0 | PASS |
| BLE payload tests | BLE beacon payload generation | 5 | 5 | 0 | PASS |
| SMS command logic tests | Remote SMS command parsing and authorization | 11 | 11 | 0 | PASS |
| PIN validator tests | PIN setup and PIN change validation | 10 | 10 | 0 | PASS |
| Location logic tests | Location link formatting and best-location selection | 8 | 8 | 0 | PASS |
| SHA-256 hashing tests | SHA-256 SIM signature hashing | 4 | 4 | 0 | PASS |
| **Total** | **All areas** | **59** | **59** | **0** | **PASS** |

**Result:** 59 run, 59 passed, 0 failed, 0 ignored — **100% pass rate**.

### Console output

```text
JUnit version 4.13.2
...........................................................
Time: 0.076

OK (59 tests)
```

## 5. Detailed Test Cases

All 59 test cases are methods of `TetherTest` in `tests/TetherTest.java`. "Result" shows the actual outcome of the recorded run.

### 5.1 Security log model tests (4 tests)

| ID | Test case | Input / scenario | Expected result | Result |
| --- | --- | --- | --- | --- |
| TC-01 | `gettersReturnConstructorValues` | Create log with id=7, event type, severity, details, link, photo, timestamp | All seven getters return the constructor values | PASS |
| TC-02 | `allowsNullOptionalFields` | details / locationLink / photoPath set to null | Null optional fields are returned as null | PASS |
| TC-03 | `preservesSeverityCaseExactly` | severity = "CRITICAL" and "INFO" | Severity string is preserved exactly | PASS |
| TC-04 | `preservesTimestampBoundaryValues` | timestamp = 0L and Long.MAX_VALUE | Boundary timestamps are preserved | PASS |

### 5.2 BLE radar logic tests (17 tests)

| ID | Test case | Input / scenario | Expected result | Result |
| --- | --- | --- | --- | --- |
| TC-05 | `smoothRssiFirstSampleReturnsRawValue` | smoothRssi(previous=0, raw=-55) | Returns -55.0 (first sample not smoothed) | PASS |
| TC-06 | `smoothRssiAppliesEmaWeights` | smoothRssi(previous=-50, raw=-70) | Returns -56.0 (0.3 * raw + 0.7 * previous) | PASS |
| TC-07 | `smoothRssiMovesGraduallyTowardNewReading` | Apply EMA twice: previous=-50, raw=-70 | Second smoothed value lies between first value and -70 | PASS |
| TC-08 | `distanceAtReferencePowerIsOneMeter` | estimateDistanceMeters(-59 dBm) | Returns 1.0 m (TX power reference) | PASS |
| TC-09 | `strongerSignalGivesSmallerDistance` | Compare distance at -50 dBm vs -70 dBm | distance(-50) < distance(-70) | PASS |
| TC-10 | `proximityLabelImmediateBelowOnePointFiveMeters` | distance = 1.49 m | Returns "Immediate (< 1.5m)" | PASS |
| TC-11 | `proximityLabelAtExactImmediateBoundaryIsNear` | distance = 1.5 m (boundary) | Returns "Near (1.5m – 5m)" | PASS |
| TC-12 | `proximityLabelAtExactNearBoundaryIsNear` | distance = 5.0 m (boundary) | Returns "Near (1.5m – 5m)" | PASS |
| TC-13 | `proximityLabelFarAboveFiveMeters` | distance = 5.01 m | Returns "Far (> 5m)" | PASS |
| TC-14 | `proximityColorMatchesEachZone` | distances 0.5 m, 3.0 m, 8.0 m | Colors #00C853, #FFC107, #455A64 respectively | PASS |
| TC-15 | `shouldVibrateOnlyAboveThreshold` | RSSI values -59.9, -60.0, -70.0 dBm | true, false, false (threshold is > -60 dBm) | PASS |
| TC-16 | `vibrationIntervalUsesFormulaWhenAboveMinimum` | RSSI values -50 and -59 dBm | Intervals 300 ms and 435 ms ((|rssi| - 30) * 15) | PASS |
| TC-17 | `vibrationIntervalIsClampedToMinimum` | RSSI values -30 and -25 dBm | Both intervals clamped to the 150 ms minimum | PASS |
| TC-18 | `sectorIndexMapsAzimuthToTenDegreeSector` | Azimuths 0, 9.9, 10, 359.9, 360 degrees | Sector indexes 0, 0, 1, 35, 0 | PASS |
| TC-19 | `sectorIndexWrapsNegativeAzimuth` | Azimuths -10 and -370 degrees | Both map to sector 35 | PASS |
| TC-20 | `peakAzimuthIsCenterOfSector` | Sector indexes 0 and 35 | Peak azimuths 5.0 and 355.0 degrees | PASS |
| TC-21 | `arrowRotationTargetWrapsAroundZero` | (peak, current) = (350,10), (10,350), (100,100) | Target rotations 340, 20, 0 degrees | PASS |

### 5.3 BLE payload tests (5 tests)

| ID | Test case | Input / scenario | Expected result | Result |
| --- | --- | --- | --- | --- |
| TC-22 | `usesFirstSixCharactersOfSimSignatureUppercased` | simSig="a1b2c3d4e5", model="Pixel 8" | Returns "Tether-A1B2C3" | PASS |
| TC-23 | `signatureOfExactlySixCharactersIsAccepted` | simSig="123456", model="Pixel 8" | Returns "Tether-123456" | PASS |
| TC-24 | `signatureShorterThanSixFallsBackToModel` | simSig="abc", model="Pixel 8 Pro" | Returns "Tether-Pixel8Pro" | PASS |
| TC-25 | `nullSignatureFallsBackToSanitizedModel` | simSig=null, model="SM-S918B" | Returns "Tether-SMS918B" | PASS |
| TC-26 | `returnsDefaultWhenSignatureAndModelMissing` | simSig and model null or empty | Returns "Tether-Beacon" | PASS |

### 5.4 SMS command logic tests (11 tests)

| ID | Test case | Input / scenario | Expected result | Result |
| --- | --- | --- | --- | --- |
| TC-27 | `authorizesBodyStartingWithPin` | pin="123456", body="123456 alarm" | Returns true | PASS |
| TC-28 | `authorizesWithSurroundingWhitespace` | body="   123456 locate   " | Returns true (body is trimmed) | PASS |
| TC-29 | `rejectsWrongPin` | body="654321 alarm" | Returns false | PASS |
| TC-30 | `rejectsMissingPinOrBody` | empty pin, null pin, or null body | Returns false in all cases | PASS |
| TC-31 | `extractsLowercaseCommand` | body="123456  ALARM" and "123456 LoCaTe" | Extracts "alarm" and "locate" | PASS |
| TC-32 | `extractsArgumentAfterCommand` | body="123456 lock 9876" | Extracts argument "9876" | PASS |
| TC-33 | `extractArgumentEmptyWhenNoArgument` | body="123456 alarm" | Argument is empty string | PASS |
| TC-34 | `extractCommandEmptyWhenOnlyPinGiven` | body="123456" and "   123456   " | Command is empty string | PASS |
| TC-35 | `unauthorizedBodyExtractsNothing` | body="999999 alarm" / "999999 lock 1234" | Command and argument both empty | PASS |
| TC-36 | `classifiesDangerousCommandsAsWarning` | commands wipe, lock, alarm, siren, LOCK | Severity "WARNING" for all | PASS |
| TC-37 | `classifiesNonDangerousAndUnknownCommandsAsInfo` | commands locate, stop, info, ring, unknown, null | Severity "INFO" for all | PASS |

### 5.5 PIN validator tests (10 tests)

| ID | Test case | Input / scenario | Expected result | Result |
| --- | --- | --- | --- | --- |
| TC-38 | `setupAcceptsMinimumSixCharacterPin` | validateSetup("123456", "123456") | Result OK | PASS |
| TC-39 | `setupRejectsFiveCharacterPinAsTooShort` | validateSetup("12345", "12345") | Result TOO_SHORT | PASS |
| TC-40 | `setupRejectsMismatchedPins` | validateSetup("123456", "123457") | Result MISMATCH | PASS |
| TC-41 | `setupChecksLengthBeforeMismatch` | validateSetup("12345", "99999") | Result TOO_SHORT (length checked first) | PASS |
| TC-42 | `setupRejectsNullPin` | validateSetup(null, null) | Result TOO_SHORT | PASS |
| TC-43 | `changeRejectsWrongCurrentPin` | current="000000", saved="123456" | Result WRONG_CURRENT | PASS |
| TC-44 | `changeRejectsShortNewPin` | newPin="abcde", confirm="abcde" | Result TOO_SHORT | PASS |
| TC-45 | `changeRejectsMismatchedConfirmation` | newPin="abcdef", confirm="abcdeg" | Result MISMATCH | PASS |
| TC-46 | `changeAcceptsValidNewPin` | current="123456", newPin="abcdef", confirm="abcdef" | Result OK | PASS |
| TC-47 | `changeRejectsNullSavedPin` | savedPin=null | Result WRONG_CURRENT | PASS |

### 5.6 Location logic tests (8 tests)

| ID | Test case | Input / scenario | Expected result | Result |
| --- | --- | --- | --- | --- |
| TC-48 | `formatLinkIncludesCoordinatesAndAccuracy` | (31.5204, 74.3587, accuracy 12.8 m) | Google Maps URL ending with "(±12m)" | PASS |
| TC-49 | `formatLinkTruncatesAccuracyTowardZero` | accuracy 4.9 m and 0.9 m | Accuracy shown as "+/-4m" and "+/-0m" | PASS |
| TC-50 | `formatLinkHandlesNegativeCoordinates` | (-33.8688, -151.2093, accuracy 25 m) | Google Maps URL with negative coordinates and "(±25m)" | PASS |
| TC-51 | `freshLocationBeatsStaleLocationEvenIfLessAccurate` | A: fresh (10 s old, 100 m accuracy); B: stale (120 s old, 5 m accuracy) | A is better; reverse comparison returns false | PASS |
| TC-52 | `moreAccurateLocationWinsWhenBothFresh` | Both fresh: accuracy 10 m vs 20 m | 10 m location is better; reverse returns false | PASS |
| TC-53 | `moreAccurateLocationWinsWhenBothStale` | Both stale: accuracy 15 m vs 5 m | 5 m location is better; reverse returns false | PASS |
| TC-54 | `freshnessBoundaryAtExactlySixtySecondsIsNotFresh` | A: 60,000 ms old (50 m); B: 60,001 ms old (10 m) | Neither counts as fresh, so B wins on accuracy | PASS |
| TC-55 | `equalAccuracyFavorsFirstLocation` | Both fresh with equal 10 m accuracy | First location is better (true) | PASS |

### 5.7 SHA-256 hashing tests (4 tests)

| ID | Test case | Input / scenario | Expected result | Result |
| --- | --- | --- | --- | --- |
| TC-56 | `sha256MatchesKnownVectorForAbc` | input "abc" | ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad | PASS |
| TC-57 | `sha256MatchesKnownVectorForEmptyString` | input "" (empty string) | e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855 | PASS |
| TC-58 | `sha256ProducesSixtyFourLowercaseHexCharacters` | input "Tether-SIM-123456" | Length 64 and matches [0-9a-f]{64} | PASS |
| TC-59 | `sha256IsDeterministicAndChangesWithInput` | Same SIM signature twice; then a different operator code | Same hash for same input; different hash for different input | PASS |

## 6. How to Run the Tests

**Recommended (no Android SDK required) — from the `Tether` folder:**

```bash
bash tests/run-tests.sh
```

**Gradle / Android Studio:** right-click `tests/TetherTest.java` and run the tests, or:

```bash
./gradlew testDebugUnitTest --tests "com.example.tether.TetherTest"
```

**Manual JUnitCore run (used to record the results in this report):**

```bash
javac -encoding UTF-8 -cp junit-4.13.2.jar:hamcrest-core-1.3.jar \
  -d build/test-classes \
  app/src/main/java/com/example/tether/TetherLogic.java \
  app/src/main/java/com/example/tether/PinValidator.java \
  app/src/main/java/com/example/tether/SecurityLog.java \
  tests/TetherTest.java

java -cp build/test-classes:junit-4.13.2.jar:hamcrest-core-1.3.jar \
  org.junit.runner.JUnitCore com.example.tether.TetherTest
```

## 7. Conclusion

All **59 JUnit test cases passed** with zero failures and zero errors, giving a **100% pass rate**. The suite exercises the critical logic of Tether, including boundary conditions (proximity-zone limits, 6-character PIN minimum, 60-second location freshness boundary, vibration minimum interval, negative angles, and missing inputs). Extracting the pure logic into `TetherLogic` and `PinValidator` kept the Android UI and services unchanged while making the behaviour fully verifiable with standard JUnit 4 tests.
