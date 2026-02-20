package com.example.iksnavigationapp.input;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * This class handles user input and provides the current date and time.
 */
public class InputHandler {
    /**
     * Returns the current date and time formatted as a string.
     */
    public static String getFormattedDateTime() {
        LocalDateTime obj = LocalDateTime.now();

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");

        return (obj.format(formatter));
    }

    /**
     * Returns the current hour.
     */
    public static int getCurrentHour() {

        LocalDateTime obj = LocalDateTime.now();
        return obj.getHour();
    }
}
