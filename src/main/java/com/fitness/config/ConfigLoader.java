package com.fitness.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class ConfigLoader {
    private ConfigLoader() { }

    public static AppConfig load(String file) {
        Properties properties = new Properties();
        try (var input = Files.newInputStream(Path.of(file))) {
            properties.load(input);
        } catch (IOException e) {
            throw new IllegalArgumentException("Не удалось загрузить конфигурацию: " + file, e);
        }
        String environment = required(properties, "app.environment");
        if (!environment.equals("dev") && !environment.equals("test")) {
            throw new IllegalArgumentException("app.environment должен быть dev или test");
        }
        int maxParticipants = positiveInt(properties, "fitness.maxParticipants");
        int durationMinutes = positiveInt(properties, "fitness.durationMinutes");
        int metricsPort = port(properties, "metrics.port");
        return new AppConfig(environment, maxParticipants, durationMinutes, metricsPort);
    }

    private static String required(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Обязательный параметр отсутствует: " + key);
        return value.trim();
    }

    private static int positiveInt(Properties properties, String key) {
        String value = required(properties, key);
        try {
            int parsed = Integer.parseInt(value);
            if (parsed <= 0) throw new IllegalArgumentException(key + " должен быть больше нуля");
            return parsed;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(key + " должен быть целым числом", e);
        }
    }

    private static int port(Properties properties, String key) {
        String value = properties.getProperty(key, "0").trim();
        try {
            int parsed = Integer.parseInt(value);
            if (parsed < 0 || parsed > 65535) throw new IllegalArgumentException(key + " должен быть от 0 до 65535");
            return parsed;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(key + " должен быть целым числом", e);
        }
    }
}
