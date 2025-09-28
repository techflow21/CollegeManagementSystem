package com.college.collegemanagementsystem.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

public class DateUtil {
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ENGLISH);
    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.ENGLISH);

    /**
     * Converts a LocalDate to a formatted string
     * @param date The date to format
     * @return Formatted date string, or empty string if date is null
     */
    public static String formatDate(LocalDate date) {
        if (date == null) {
            return "";
        }
        return DATE_FORMATTER.format(date);
    }

    /**
     * Converts a LocalDateTime to a formatted string
     * @param dateTime The date time to format
     * @return Formatted date time string, or empty string if dateTime is null
     */
    public static String formatDateTime(LocalDateTime dateTime) {
        if (dateTime == null) {
            return "";
        }
        return DATE_TIME_FORMATTER.format(dateTime);
    }

    /**
     * Parses a date string to LocalDate
     * @param dateString The date string to parse
     * @return Parsed LocalDate, or null if parsing fails
     */
    public static LocalDate parseDate(String dateString) {
        if (dateString == null || dateString.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(dateString.trim(), DATE_FORMATTER);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /**
     * Parses a date time string to LocalDateTime
     * @param dateTimeString The date time string to parse
     * @return Parsed LocalDateTime, or null if parsing fails
     */
    public static LocalDateTime parseDateTime(String dateTimeString) {
        if (dateTimeString == null || dateTimeString.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDateTime.parse(dateTimeString.trim(), DATE_TIME_FORMATTER);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /**
     * Gets the current date as a formatted string
     * @return Current date string
     */
    public static String getCurrentDate() {
        return formatDate(LocalDate.now());
    }

    /**
     * Gets the current date time as a formatted string
     * @return Current date time string
     */
    public static String getCurrentDateTime() {
        return formatDateTime(LocalDateTime.now());
    }

    /**
     * Checks if a date is in the future
     * @param date The date to check
     * @return true if date is in the future, false otherwise
     */
    public static boolean isFutureDate(LocalDate date) {
        if (date == null) {
            return false;
        }
        return date.isAfter(LocalDate.now());
    }

    /**
     * Checks if a date range is valid (start date <= end date)
     * @param startDate The start date
     * @param endDate The end date
     * @return true if valid, false otherwise
     */
    public static boolean isValidDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            return false;
        }
        return !startDate.isAfter(endDate);
    }

    /**
     * Formats a month-year string for chart display
     * @param yearMonth The year-month string (e.g., "2023-10")
     * @return Formatted string (e.g., "Oct 2023")
     */
    public static String formatYearMonth(String yearMonth) {
        if (yearMonth == null || !yearMonth.matches("\\d{4}-\\d{2}")) {
            return yearMonth;
        }

        try {
            LocalDate date = LocalDate.parse(yearMonth + "-01");
            return date.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH));
        } catch (DateTimeParseException e) {
            return yearMonth;
        }
    }
}