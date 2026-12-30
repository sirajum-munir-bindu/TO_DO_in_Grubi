package com.etpm.config

import com.etpm.errors.BadRequestException
import groovy.transform.CompileStatic

import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.regex.Pattern

@CompileStatic
class ValidationUtil {
    private static final Pattern EMAIL_REGEX = Pattern.compile('^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$')

    static UUID parseUuid(String raw, String fieldName = 'id') {
        if (raw == null || raw.trim().isEmpty()) {
            throw new BadRequestException("Invalid UUID format for ${fieldName}", 'INVALID_UUID')
        }
        try {
            return UUID.fromString(raw.trim())
        } catch (IllegalArgumentException ignored) {
            throw new BadRequestException("Invalid UUID format for ${fieldName}", 'INVALID_UUID')
        }
    }

    static UUID parseOptionalUuid(Object raw, String fieldName) {
        if (raw == null) {
            return null
        }
        String s = raw.toString().trim()
        if (s.isEmpty()) {
            return null
        }
        return parseUuid(s, fieldName)
    }

    static LocalDate parseOptionalLocalDate(Object raw, String fieldName) {
        if (raw == null) {
            return null
        }
        if (raw instanceof LocalDate) {
            return (LocalDate) raw
        }
        String s = raw.toString().trim()
        if (s.isEmpty()) {
            return null
        }
        try {
            return LocalDate.parse(s)
        } catch (DateTimeParseException ignored) {
            throw new BadRequestException("Invalid date format for ${fieldName} (expected YYYY-MM-DD)", 'VALIDATION_ERROR')
        }
    }

    static String requireNonBlank(String value, String fieldName, int maxLen) {
        String trimmed = value == null ? '' : value.trim()
        if (trimmed.isEmpty()) {
            throw new BadRequestException("${fieldName} is required", 'VALIDATION_ERROR')
        }
        if (trimmed.length() > maxLen) {
            throw new BadRequestException("${fieldName} must not exceed ${maxLen} characters", 'VALIDATION_ERROR')
        }
        return trimmed
    }

    static String validateEmail(String raw) {
        String email = raw == null ? '' : raw.trim().toLowerCase(Locale.ROOT)
        if (!EMAIL_REGEX.matcher(email).matches() || email.length() > 255) {
            throw new BadRequestException('A valid email address is required', 'VALIDATION_ERROR')
        }
        return email
    }

    static void validatePassword(String raw, int minLength = 10) {
        String pwd = raw ?: ''
        if (pwd.length() < minLength) {
            throw new BadRequestException("Password must be at least ${minLength} characters long", 'WEAK_PASSWORD')
        }
        boolean hasUpper = false
        boolean hasLower = false
        boolean hasDigit = false
        for (int i = 0; i < pwd.length(); i++) {
            char c = pwd.charAt(i)
            if (Character.isUpperCase(c)) hasUpper = true
            else if (Character.isLowerCase(c)) hasLower = true
            else if (Character.isDigit(c)) hasDigit = true
        }
        if (!(hasUpper && hasLower && hasDigit)) {
            throw new BadRequestException(
                'Password must include uppercase letters, lowercase letters, and at least one digit',
                'WEAK_PASSWORD'
            )
        }
    }

    static void validateDateRange(LocalDate start, LocalDate end, String startLabel, String endLabel) {
        if (start != null && end != null && end.isBefore(start)) {
            throw new BadRequestException("${endLabel} cannot be earlier than ${startLabel}", 'INVALID_DATE_RANGE')
        }
    }

    static int[] clampPagination(int page, int pageSize) {
        int safePage = Math.max(1, page)
        int safeSize = Math.min(100, Math.max(1, pageSize))
        return [safePage, safeSize] as int[]
    }
}
