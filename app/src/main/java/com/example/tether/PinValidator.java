package com.example.tether;

/**
 * Pure-Java PIN validation rules used by PIN setup and PIN reset screens.
 */
public final class PinValidator {

    public static final int MIN_LENGTH = 6;

    public enum Result {
        OK,
        TOO_SHORT,
        MISMATCH,
        WRONG_CURRENT
    }

    private PinValidator() {
    }

    public static Result validateSetup(String pin, String confirmPin) {
        if (pin == null || pin.length() < MIN_LENGTH) return Result.TOO_SHORT;
        if (!pin.equals(confirmPin)) return Result.MISMATCH;
        return Result.OK;
    }

    public static Result validateChange(String currentPin, String savedPin,
                                        String newPin, String confirmPin) {
        if (savedPin == null || !savedPin.equals(currentPin)) return Result.WRONG_CURRENT;
        if (newPin == null || newPin.length() < MIN_LENGTH) return Result.TOO_SHORT;
        if (!newPin.equals(confirmPin)) return Result.MISMATCH;
        return Result.OK;
    }
}
