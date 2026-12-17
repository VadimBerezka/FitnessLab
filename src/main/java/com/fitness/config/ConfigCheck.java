package com.fitness.config;

public final class ConfigCheck {
    private ConfigCheck() { }
    public static void main(String[] args) {
        if (args.length != 1) throw new IllegalArgumentException("Передайте путь к .properties");
        AppConfig config = ConfigLoader.load(args[0]);
        String secret = System.getenv("FITNESS_ADMIN_SECRET");
        if (secret == null || secret.isBlank()) throw new IllegalArgumentException("Не передан тестовый секрет из Jenkins Credentials");
        if (!authorizeTrainingEdit(secret, secret)) throw new IllegalArgumentException("Тестовая административная операция запрещена");
        System.out.println("Конфигурация проверена: env=" + config.environment() + ", maxParticipants=" + config.maxParticipants() + ", durationMinutes=" + config.durationMinutes());
        System.out.println("Тестовая административная операция изменения учебной записи разрешена; значение секрета скрыто.");
    }

    static boolean authorizeTrainingEdit(String suppliedSecret, String expectedSecret) {
        return expectedSecret != null && !expectedSecret.isBlank() && expectedSecret.equals(suppliedSecret);
    }
}
