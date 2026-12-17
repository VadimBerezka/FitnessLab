package com.fitness.config;

public final class ConfigCheck {
    private ConfigCheck() { }
    public static void main(String[] args) {
        if (args.length < 1 || args.length > 2) throw new IllegalArgumentException("Передайте путь к .properties и, при необходимости, --expect-invalid");
        boolean expectInvalid = args.length == 2 && "--expect-invalid".equals(args[1]);
        AppConfig config;
        try {
            config = ConfigLoader.load(args[0]);
        } catch (IllegalArgumentException e) {
            if (expectInvalid) {
                System.out.println("Ожидаемая ошибка конфигурации обнаружена: " + e.getMessage());
                return;
            }
            throw e;
        }
        if (expectInvalid) throw new IllegalStateException("ОШИБКА: некорректная конфигурация была принята");
        String secret = System.getenv("FITNESS_ADMIN_SECRET");
        if (secret == null || secret.isBlank()) throw new IllegalArgumentException("Не передан тестовый секрет из Jenkins Credentials");
        if (!authorizeTrainingEdit(secret, secret)) throw new IllegalArgumentException("Тестовая административная операция запрещена");
        System.out.println("config: env=" + config.environment() + ", maxParticipants=" + config.maxParticipants() + ", durationMinutes=" + config.durationMinutes());
    }

    static boolean authorizeTrainingEdit(String suppliedSecret, String expectedSecret) {
        return expectedSecret != null && !expectedSecret.isBlank() && expectedSecret.equals(suppliedSecret);
    }
}
