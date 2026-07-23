package com.growthradar.common.util;

import com.growthradar.common.exception.ValidationException;

import java.util.UUID;

/**
 * Utility methods for UUID handling.
 */
public final class UuidUtils {

    private UuidUtils() {}

    /**
     * Parse a UUID string, throwing ValidationException (400) on malformed input
     * rather than IllegalArgumentException (500).
     */
    public static UUID parse(String value) {
        if (value == null || value.isBlank()) {
            throw new ValidationException("UUID value must not be blank");
        }
        try {
            return UUID.fromString(value.trim());
        } catch (IllegalArgumentException ex) {
            throw new ValidationException("Invalid UUID format: " + value);
        }
    }

    public static boolean isValid(String value) {
        if (value == null || value.isBlank()) return false;
        try {
            UUID.fromString(value.trim());
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
