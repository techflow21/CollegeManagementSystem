package com.college.collegemanagementsystem.util;

import com.college.collegemanagementsystem.exception.BusinessException;

import java.time.LocalDate;
import java.util.regex.Pattern;

public class Validator {
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@([A-Za-z0-9.-]+\\.[A-Za-z]{2,})$");

    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^\\+?[1-9]\\d{1,14}$"); // E.164 format

    public static void validateNotBlank(String value, String fieldName) throws BusinessException {
        if (value == null || value.trim().isEmpty()) {
            throw new BusinessException(fieldName + " cannot be empty");
        }
    }

    public static void validateEmail(String email, String fieldName) throws BusinessException {
        if (email != null && !email.trim().isEmpty()) {
            if (!EMAIL_PATTERN.matcher(email.trim()).matches()) {
                throw new BusinessException(fieldName + " is not valid");
            }
        }
    }

    public static void validatePhone(String phone, String fieldName) throws BusinessException {
        if (phone != null && !phone.trim().isEmpty()) {
            if (!PHONE_PATTERN.matcher(phone.trim().replaceAll("\\s+", "")).matches()) {
                throw new BusinessException(fieldName + " is not valid. Use E.164 format (e.g., +1234567890)");
            }
        }
    }

    public static void validateDateNotFuture(LocalDate date, String fieldName) throws BusinessException {
        if (date != null && date.isAfter(LocalDate.now())) {
            throw new BusinessException(fieldName + " cannot be in the future");
        }
    }

    public static void validateDateRange(LocalDate startDate, LocalDate endDate, String startName, String endName)
            throws BusinessException {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new BusinessException(startName + " cannot be after " + endName);
        }
    }

    public static void validatePositiveNumber(Number value, String fieldName) throws BusinessException {
        if (value == null || value.doubleValue() <= 0) {
            throw new BusinessException(fieldName + " must be a positive number");
        }
    }

    public static void validateInRange(Number value, double min, double max, String fieldName) throws BusinessException {
        if (value == null || value.doubleValue() < min || value.doubleValue() > max) {
            throw new BusinessException(fieldName + " must be between " + min + " and " + max);
        }
    }

    public static void validateLength(String value, int min, int max, String fieldName) throws BusinessException {
        if (value == null || value.length() < min || value.length() > max) {
            throw new BusinessException(fieldName + " must be between " + min + " and " + max + " characters");
        }
    }

    public static void validateNotNull(Object value, String fieldName) throws BusinessException {
        if (value == null) {
            throw new BusinessException(fieldName + " cannot be null");
        }
    }

}
