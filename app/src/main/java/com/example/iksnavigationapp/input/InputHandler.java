package com.example.iksnavigationapp.input;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * InputHandler provides utility methods for retrieving and formatting time-related information.
 * It is used throughout the app to get the current timestamp and hour for IKS calculations.
 */
public class InputHandler {
    /**
     * getFormattedDateTime returns the current system date and time as a standardized string.
     * It uses the "dd-MM-yyyy HH:mm:ss" pattern for consistent display in the UI.
     */
    public static String getFormattedDateTime() {
        LocalDateTime obj = LocalDateTime.now();

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");

        return (obj.format(formatter));
    }

    /**
     * getCurrentHour retrieves the current hour from the system time in 24-hour format.
     * This integer is primarily used to determine the active Nakshatra for navigation.
     */
    public static int getCurrentHour() {

        LocalDateTime obj = LocalDateTime.now();
        return obj.getHour();
    }
}
