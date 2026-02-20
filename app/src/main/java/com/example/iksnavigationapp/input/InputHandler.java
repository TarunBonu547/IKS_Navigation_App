package com.example.iksnavigationapp.input;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class InputHandler {
    public static String getFormattedDateTime() {
        LocalDateTime obj = LocalDateTime.now();

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");

        return (obj.format(formatter));
    }

    public static int getCurrentHour() {

        LocalDateTime obj = LocalDateTime.now();
        return obj.getHour();
    }
}
