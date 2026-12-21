package validation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Field checks shared by all services. Each returns null if valid, or a message. */
public final class Validator {
    private Validator() { }   // never created with new

    // ----- text -----
    public static String required(String value, String field) {
        return value == null || value.trim().isEmpty() ? field + " is required." : null;
    }

    /** A person's name: letters (any language), spaces, . ' - and no digits. */
    public static String name(String value, String field) {
        String error = required(value, field);
        if (error != null) {
            return error;
        }
        return value.trim().matches("\\p{L}[\\p{L}\\p{M} .'-]*")
                ? null : field + " must contain letters only.";
    }

 public static String phone(String value) {
    if (value == null || value.isBlank())
        return "Phone number is required.";

    String phone = value.trim();

    if (!phone.matches("\\+?[0-9]{7,15}") || phone.matches("\\+?0+"))
        return "Invalid phone number.";

    return null;
}

   public static String password(String value) {
    if (value == null || value.isBlank())
        return "Password is required.";

    return value.length() >= 8 ? null
            : "Password must be at least 8 characters.";
}

    /** Use on a text field before converting it to a number. */
    public static String number(String text, String field) {
        return text != null && text.trim().matches("\\d{1,9}(\\.\\d{1,2})?")
                ? null : field + " must be a number.";
    }

    public static String wholeNumber(String text, String field) {
        return text != null && text.trim().matches("\\d{1,9}")
                ? null : field + " must be a whole number.";
    }

    // ----- numbers -----
    public static String positive(int value, String field) {
        return value > 0 ? null : field + " must be more than zero.";
    }

    public static String positive(BigDecimal value, String field) {
        return value != null && value.signum() > 0 ? null : field + " must be more than zero.";
    }

    public static String notNegative(int value, String field) {
        return value >= 0 ? null : field + " cannot be negative.";
    }

    public static String range(double value, double min, double max, String field) {
        return value >= min && value <= max
                ? null : field + " must be between " + min + " and " + max + ".";
    }

    // ----- dates and times -----
    public static String notFuture(LocalDate date, String field) {
        if (date == null) {
            return field + " is required.";
        }
        return date.isAfter(LocalDate.now()) ? field + " cannot be in the future." : null;
    }

    public static String birthDate(LocalDate date) {
        String error = notFuture(date, "Birth date");
        if (error != null) {
            return error;
        }
        return date.isBefore(LocalDate.now().minusYears(130)) ? "Birth date is too old." : null;
    }

    public static String future(LocalDateTime time, String field) {
        if (time == null) {
            return field + " is required.";
        }
        return time.isAfter(LocalDateTime.now()) ? null : field + " must be in the future.";
    }

    public static String timeOrder(LocalTime start, LocalTime end) {
        if (start == null || end == null) {
            return "Start and end time are required.";
        }
        return end.isAfter(start) ? null : "End time must be after start time.";
    }

    public static String dateRange(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            return "Both dates are required.";
        }
        return to.isBefore(from) ? "End date cannot be before start date." : null;
    }

    // ----- combine -----
    /** Returns the first message that is not null. */
    public static String firstError(String... results) {
        for (String result : results) {
            if (result != null) {
                return result;
            }
        }
        return null;
    }
}