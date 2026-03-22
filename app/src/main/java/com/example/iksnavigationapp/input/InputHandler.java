package com.example.iksnavigationapp.input;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * InputHandler handles retrieving and formatting system date and time information.
 */
public class InputHandler {
    /**
     * Obtains the current system time and formats it as a string (dd-MM-yyyy HH:mm:ss).
     * @return The formatted date and time string.
     */
    public static String getFormattedDateTime() {
        LocalDateTime obj = LocalDateTime.now();

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");

        return (obj.format(formatter));
    }

    /**
     * Extracts the current hour of the day from the system clock.
     * @return The current hour as an integer (0-23).
     */
    public static int getCurrentHour() {

        LocalDateTime obj = LocalDateTime.now();
        return obj.getHour();
    }
}
