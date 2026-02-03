package com.modyplusdeluxe.core;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public final class LogSink {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    public void info(String message) {
        System.out.println("[" + LocalTime.now().format(FORMATTER) + "] " + message);
    }

    public void warn(String message) {
        System.out.println("[" + LocalTime.now().format(FORMATTER) + "] WARN " + message);
    }

    public void error(String message) {
        System.err.println("[" + LocalTime.now().format(FORMATTER) + "] ERROR " + message);
    }
}
