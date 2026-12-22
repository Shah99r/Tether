package com.example.tether;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class TetherTest {

    @Test
    public void gettersReturnConstructorValues() {
        SecurityLog log = new SecurityLog(7L, "SMS_COMMAND", "WARNING",
                "Command 'lock' executed", "https://maps.google.com/?q=31.5204,74.3587", "/tmp/photo.jpg",
                1700000000000L);

        assertEquals(7L, log.getId());
        assertEquals("SMS_COMMAND", log.getEventType());
        assertEquals("WARNING", log.getSeverity());
        assertEquals("Command 'lock' executed", log.getDetails());
        assertEquals("https://maps.google.com/?q=31.5204,74.3587", log.getLocationLink());
        assertEquals("/tmp/photo.jpg", log.getPhotoPath());
        assertEquals(1700000000000L, log.getTimestamp());
    }

    @Test
    public void allowsNullOptionalFields() {
        SecurityLog log = new SecurityLog(1L, "APP_UNLOCKED", "INFO", null, null, null, 500L);

        assertNull(log.getDetails());
        assertNull(log.getLocationLink());
        assertNull(log.getPhotoPath());
        assertEquals("APP_UNLOCKED", log.getEventType());
    }

    @Test
    public void preservesSeverityCaseExactly() {
        SecurityLog critical = new SecurityLog(2L, "SMS_PIN_BREACH", "CRITICAL", "x", null, null, 1L);
        SecurityLog info = new SecurityLog(3L, "APP_UNLOCKED", "INFO", "x", null, null, 1L);

        assertEquals("CRITICAL", critical.getSeverity());
        assertEquals("INFO", info.getSeverity());
    }

    @Test
    public void preservesTimestampBoundaryValues() {
        SecurityLog epoch = new SecurityLog(4L, "A", "INFO", "d", null, null, 0L);
        SecurityLog max = new SecurityLog(5L, "B", "INFO", "d", null, null, Long.MAX_VALUE);

        assertEquals(0L, epoch.getTimestamp());
        assertEquals(Long.MAX_VALUE, max.getTimestamp());
    }

    private static final double DELTA = 1e-9;

    @Test
    public void smoothRssiFirstSampleReturnsRawValue() {
        assertEquals(-55.0, TetherLogic.smoothRssi(0, -55), DELTA);
    }

    @Test
    public void smoothRssiAppliesEmaWeights() {
        assertEquals(-56.0, TetherLogic.smoothRssi(-50.0, -70), DELTA);
    }

    @Test
    public void smoothRssiMovesGraduallyTowardNewReading() {
        double first = TetherLogic.smoothRssi(-50.0, -70);
        double second = TetherLogic.smoothRssi(first, -70);

        assertTrue(second < first);
        assertTrue(second > -70.0);
    }

    @Test
    public void distanceAtReferencePowerIsOneMeter() {
        assertEquals(1.0, TetherLogic.estimateDistanceMeters(-59.0), DELTA);
    }

    @Test
    public void strongerSignalGivesSmallerDistance() {
        assertTrue(TetherLogic.estimateDistanceMeters(-50.0)
                < TetherLogic.estimateDistanceMeters(-70.0));
    }

    @Test
    public void proximityLabelImmediateBelowOnePointFiveMeters() {
        assertEquals(TetherLogic.ZONE_IMMEDIATE, TetherLogic.proximityLabel(1.49));
    }

    @Test
    public void proximityLabelAtExactImmediateBoundaryIsNear() {
        assertEquals(TetherLogic.ZONE_NEAR, TetherLogic.proximityLabel(1.5));
    }

    @Test
    public void proximityLabelAtExactNearBoundaryIsNear() {
        assertEquals(TetherLogic.ZONE_NEAR, TetherLogic.proximityLabel(5.0));
    }

    @Test
    public void proximityLabelFarAboveFiveMeters() {
        assertEquals(TetherLogic.ZONE_FAR, TetherLogic.proximityLabel(5.01));
    }

    @Test
    public void proximityColorMatchesEachZone() {
        assertEquals(TetherLogic.COLOR_IMMEDIATE, TetherLogic.proximityColor(0.5));
        assertEquals(TetherLogic.COLOR_NEAR, TetherLogic.proximityColor(3.0));
        assertEquals(TetherLogic.COLOR_FAR, TetherLogic.proximityColor(8.0));
    }

    @Test
    public void shouldVibrateOnlyAboveThreshold() {
        assertTrue(TetherLogic.shouldVibrate(-59.9));
        assertFalse(TetherLogic.shouldVibrate(-60.0));
        assertFalse(TetherLogic.shouldVibrate(-70.0));
    }

    @Test
    public void vibrationIntervalUsesFormulaWhenAboveMinimum() {
        assertEquals(300L, TetherLogic.vibrationIntervalMs(-50.0));
        assertEquals(435L, TetherLogic.vibrationIntervalMs(-59.0));
    }

    @Test
    public void vibrationIntervalIsClampedToMinimum() {
        assertEquals(150L, TetherLogic.vibrationIntervalMs(-30.0));
        assertEquals(150L, TetherLogic.vibrationIntervalMs(-25.0));
    }

    @Test
    public void sectorIndexMapsAzimuthToTenDegreeSector() {
        assertEquals(0, TetherLogic.sectorIndex(0f));
        assertEquals(0, TetherLogic.sectorIndex(9.9f));
        assertEquals(1, TetherLogic.sectorIndex(10f));
        assertEquals(35, TetherLogic.sectorIndex(359.9f));
        assertEquals(0, TetherLogic.sectorIndex(360f));
    }

    @Test
    public void sectorIndexWrapsNegativeAzimuth() {
        assertEquals(35, TetherLogic.sectorIndex(-10f));
        assertEquals(35, TetherLogic.sectorIndex(-370f));
    }

    @Test
    public void peakAzimuthIsCenterOfSector() {
        assertEquals(5.0f, TetherLogic.peakAzimuth(0), 0.0001f);
        assertEquals(355.0f, TetherLogic.peakAzimuth(35), 0.0001f);
    }

    @Test
    public void arrowRotationTargetWrapsAroundZero() {
        assertEquals(340.0f, TetherLogic.arrowRotationTarget(350f, 10f), 0.0001f);
        assertEquals(20.0f, TetherLogic.arrowRotationTarget(10f, 350f), 0.0001f);
        assertEquals(0.0f, TetherLogic.arrowRotationTarget(100f, 100f), 0.0001f);
    }

    @Test
    public void usesFirstSixCharactersOfSimSignatureUppercased() {
        assertEquals("Tether-A1B2C3", TetherLogic.blePayload("a1b2c3d4e5", "Pixel 8"));
    }

    @Test
    public void signatureOfExactlySixCharactersIsAccepted() {
        assertEquals("Tether-123456", TetherLogic.blePayload("123456", "Pixel 8"));
    }

    @Test
    public void signatureShorterThanSixFallsBackToModel() {
        assertEquals("Tether-Pixel8Pro", TetherLogic.blePayload("abc", "Pixel 8 Pro"));
    }

    @Test
    public void nullSignatureFallsBackToSanitizedModel() {
        assertEquals("Tether-SMS918B", TetherLogic.blePayload(null, "SM-S918B"));
    }

    @Test
    public void returnsDefaultWhenSignatureAndModelMissing() {
        assertEquals("Tether-Beacon", TetherLogic.blePayload(null, null));
        assertEquals("Tether-Beacon", TetherLogic.blePayload("", ""));
    }

    private static final String PIN = "123456";

    @Test
    public void authorizesBodyStartingWithPin() {
        assertTrue(TetherLogic.isCommandAuthorized(PIN, PIN + " alarm"));
    }

    @Test
    public void authorizesWithSurroundingWhitespace() {
        assertTrue(TetherLogic.isCommandAuthorized(PIN, "   " + PIN + " locate   "));
    }

    @Test
    public void rejectsWrongPin() {
        assertFalse(TetherLogic.isCommandAuthorized(PIN, "654321 alarm"));
    }

    @Test
    public void rejectsMissingPinOrBody() {
        assertFalse(TetherLogic.isCommandAuthorized("", PIN + " alarm"));
        assertFalse(TetherLogic.isCommandAuthorized(null, PIN + " alarm"));
        assertFalse(TetherLogic.isCommandAuthorized(PIN, null));
    }

    @Test
    public void extractsLowercaseCommand() {
        assertEquals("alarm", TetherLogic.extractCommand(PIN, "   " + PIN + "  ALARM "));
        assertEquals("locate", TetherLogic.extractCommand(PIN, PIN + " LoCaTe"));
    }

    @Test
    public void extractsArgumentAfterCommand() {
        assertEquals("9876", TetherLogic.extractArgument(PIN, PIN + " lock 9876"));
    }

    @Test
    public void extractArgumentEmptyWhenNoArgument() {
        assertEquals("", TetherLogic.extractArgument(PIN, PIN + " alarm"));
    }

    @Test
    public void extractCommandEmptyWhenOnlyPinGiven() {
        assertEquals("", TetherLogic.extractCommand(PIN, PIN));
        assertEquals("", TetherLogic.extractCommand(PIN, "   " + PIN + "   "));
    }

    @Test
    public void unauthorizedBodyExtractsNothing() {
        assertEquals("", TetherLogic.extractCommand(PIN, "999999 alarm"));
        assertEquals("", TetherLogic.extractArgument(PIN, "999999 lock 1234"));
    }

    @Test
    public void classifiesDangerousCommandsAsWarning() {
        assertEquals("WARNING", TetherLogic.commandSeverity("wipe"));
        assertEquals("WARNING", TetherLogic.commandSeverity("lock"));
        assertEquals("WARNING", TetherLogic.commandSeverity("alarm"));
        assertEquals("WARNING", TetherLogic.commandSeverity("siren"));
        assertEquals("WARNING", TetherLogic.commandSeverity("LOCK"));
    }

    @Test
    public void classifiesNonDangerousAndUnknownCommandsAsInfo() {
        assertEquals("INFO", TetherLogic.commandSeverity("locate"));
        assertEquals("INFO", TetherLogic.commandSeverity("stop"));
        assertEquals("INFO", TetherLogic.commandSeverity("info"));
        assertEquals("INFO", TetherLogic.commandSeverity("ring"));
        assertEquals("INFO", TetherLogic.commandSeverity("unknown"));
        assertEquals("INFO", TetherLogic.commandSeverity(null));
    }

    @Test
    public void setupAcceptsMinimumSixCharacterPin() {
        assertEquals(PinValidator.Result.OK, PinValidator.validateSetup("123456", "123456"));
    }

    @Test
    public void setupRejectsFiveCharacterPinAsTooShort() {
        assertEquals(PinValidator.Result.TOO_SHORT, PinValidator.validateSetup("12345", "12345"));
    }

    @Test
    public void setupRejectsMismatchedPins() {
        assertEquals(PinValidator.Result.MISMATCH, PinValidator.validateSetup("123456", "123457"));
    }

    @Test
    public void setupChecksLengthBeforeMismatch() {
        assertEquals(PinValidator.Result.TOO_SHORT, PinValidator.validateSetup("12345", "99999"));
    }

    @Test
    public void setupRejectsNullPin() {
        assertEquals(PinValidator.Result.TOO_SHORT, PinValidator.validateSetup(null, null));
    }

    @Test
    public void changeRejectsWrongCurrentPin() {
        assertEquals(PinValidator.Result.WRONG_CURRENT,
                PinValidator.validateChange("000000", "123456", "abcdef", "abcdef"));
    }

    @Test
    public void changeRejectsShortNewPin() {
        assertEquals(PinValidator.Result.TOO_SHORT,
                PinValidator.validateChange("123456", "123456", "abcde", "abcde"));
    }

    @Test
    public void changeRejectsMismatchedConfirmation() {
        assertEquals(PinValidator.Result.MISMATCH,
                PinValidator.validateChange("123456", "123456", "abcdef", "abcdeg"));
    }

    @Test
    public void changeAcceptsValidNewPin() {
        assertEquals(PinValidator.Result.OK,
                PinValidator.validateChange("123456", "123456", "abcdef", "abcdef"));
    }

    @Test
    public void changeRejectsNullSavedPin() {
        assertEquals(PinValidator.Result.WRONG_CURRENT,
                PinValidator.validateChange("123456", null, "abcdef", "abcdef"));
    }

    private static final long NOW = 1_000_000_000L;

    @Test
    public void formatLinkIncludesCoordinatesAndAccuracy() {
        assertEquals("https://maps.google.com/?q=31.5204,74.3587 (\u00b112m)",
                TetherLogic.formatLocationLink(31.5204, 74.3587, 12.8f));
    }

    @Test
    public void formatLinkTruncatesAccuracyTowardZero() {
        assertEquals("https://maps.google.com/?q=0.0,0.0 (\u00b14m)",
                TetherLogic.formatLocationLink(0.0, 0.0, 4.9f));
        assertEquals("https://maps.google.com/?q=0.0,0.0 (\u00b10m)",
                TetherLogic.formatLocationLink(0.0, 0.0, 0.9f));
    }

    @Test
    public void formatLinkHandlesNegativeCoordinates() {
        assertEquals("https://maps.google.com/?q=-33.8688,-151.2093 (\u00b125m)",
                TetherLogic.formatLocationLink(-33.8688, -151.2093, 25f));
    }

    @Test
    public void freshLocationBeatsStaleLocationEvenIfLessAccurate() {
        assertTrue(TetherLogic.isBetterLocation(
                NOW - 10_000L, 100f, NOW - 120_000L, 5f, NOW));
        assertFalse(TetherLogic.isBetterLocation(
                NOW - 120_000L, 5f, NOW - 10_000L, 100f, NOW));
    }

    @Test
    public void moreAccurateLocationWinsWhenBothFresh() {
        assertTrue(TetherLogic.isBetterLocation(NOW - 5_000L, 10f, NOW - 8_000L, 20f, NOW));
        assertFalse(TetherLogic.isBetterLocation(NOW - 5_000L, 20f, NOW - 8_000L, 10f, NOW));
    }

    @Test
    public void moreAccurateLocationWinsWhenBothStale() {
        assertFalse(TetherLogic.isBetterLocation(NOW - 120_000L, 15f, NOW - 130_000L, 5f, NOW));
        assertTrue(TetherLogic.isBetterLocation(NOW - 120_000L, 5f, NOW - 130_000L, 15f, NOW));
    }

    @Test
    public void freshnessBoundaryAtExactlySixtySecondsIsNotFresh() {
        assertFalse(TetherLogic.isBetterLocation(NOW - 60_000L, 50f, NOW - 60_001L, 10f, NOW));
        assertTrue(TetherLogic.isBetterLocation(NOW - 60_001L, 10f, NOW - 60_000L, 50f, NOW));
    }

    @Test
    public void equalAccuracyFavorsFirstLocation() {
        assertTrue(TetherLogic.isBetterLocation(NOW - 5_000L, 10f, NOW - 6_000L, 10f, NOW));
    }

    @Test
    public void sha256MatchesKnownVectorForAbc() {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                TetherLogic.sha256Hex("abc"));
    }

    @Test
    public void sha256MatchesKnownVectorForEmptyString() {
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                TetherLogic.sha256Hex(""));
    }

    @Test
    public void sha256ProducesSixtyFourLowercaseHexCharacters() {
        String hash = TetherLogic.sha256Hex("Tether-SIM-123456");

        assertEquals(64, hash.length());
        assertTrue(hash.matches("[0-9a-f]{64}"));
    }

    @Test
    public void sha256IsDeterministicAndChangesWithInput() {
        assertEquals(TetherLogic.sha256Hex("41001|icc-1|03001234567"),
                TetherLogic.sha256Hex("41001|icc-1|03001234567"));
        assertNotEquals(TetherLogic.sha256Hex("41001|icc-1|03001234567"),
                TetherLogic.sha256Hex("41002|icc-1|03001234567"));
    }
}
