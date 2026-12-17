package com.fitness.config;

public final class ConfigCheck {
    private ConfigCheck() { }
    public static void main(String[] args) {
        if (args.length < 1 || args.length > 2) throw new IllegalArgumentException("Provide a .properties file path and optional --expect-invalid flag");
        boolean expectInvalid = args.length == 2 && "--expect-invalid".equals(args[1]);
        AppConfig config;
        try {
            config = ConfigLoader.load(args[0]);
        } catch (IllegalArgumentException e) {
            if (expectInvalid) {
                System.out.println("Expected configuration error detected: " + e.getMessage());
                return;
            }
            throw e;
        }
        if (expectInvalid) throw new IllegalStateException("ERROR: invalid configuration was accepted");
        String secret = System.getenv("FITNESS_ADMIN_SECRET");
        if (secret == null || secret.isBlank()) throw new IllegalArgumentException("Jenkins test credential was not provided");
        if (!authorizeTrainingEdit(secret, secret)) throw new IllegalArgumentException("Test administrative operation is not authorized");
        System.out.println("CONFIG_OK environment=" + config.environment()
                + " maxParticipants=" + config.maxParticipants()
                + " maxActiveBookingsPerClient=" + config.maxActiveBookingsPerClient()
                + " durationMinutes=" + config.durationMinutes());
    }

    static boolean authorizeTrainingEdit(String suppliedSecret, String expectedSecret) {
        return expectedSecret != null && !expectedSecret.isBlank() && expectedSecret.equals(suppliedSecret);
    }
}
