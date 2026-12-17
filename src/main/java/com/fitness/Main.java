package com.fitness;

import com.fitness.config.AppConfig;
import com.fitness.config.ConfigLoader;
import com.fitness.model.Client;
import com.fitness.model.Trainer;
import com.fitness.model.Training;
import com.fitness.notification.ConsoleNotificationService;
import com.fitness.notification.NotificationService;
import com.fitness.repository.InMemoryTrainingRepository;
import com.fitness.repository.TrainingRepository;
import com.fitness.service.TrainingService;
import io.micrometer.prometheusmetrics.PrometheusConfig;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import java.time.LocalTime;
import java.util.Arrays;

public class Main {
    public static void main(String[] args) throws Exception {
        String configPath = System.getProperty("app.config");
        if (configPath == null || configPath.isBlank()) {
            configPath = args.length > 0 && !args[0].startsWith("--")
                    ? args[0]
                    : "config/" + System.getenv().getOrDefault("APP_ENV", "dev") + ".properties";
        }
        boolean runOnce = Arrays.asList(args).contains("--once");
        AppConfig config = ConfigLoader.load(configPath);

        PrometheusMeterRegistry meterRegistry = new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);
        MetricsServer metricsServer = new MetricsServer(meterRegistry, config.metricsPort());
        try {
            TrainingRepository repository = new InMemoryTrainingRepository();
            NotificationService notifier = new ConsoleNotificationService();
            TrainingService service = new TrainingService(repository, notifier, meterRegistry,
                    config.maxActiveBookingsPerClient());

            Trainer trainer = new Trainer("T1", "Alex", "Fitness");
            int requiredTrainings = config.maxActiveBookingsPerClient() + 1;
            for (int i = 1; i <= requiredTrainings; i++) {
                Training training = new Training("TR" + i, "Session" + i, trainer,
                        config.maxParticipants(), config.durationMinutes());
                repository.save(training);
            }

            LocalTime startsAt = LocalTime.of(18, 0);
            System.out.println("Training schedule: " + startsAt + "-" + startsAt.plusMinutes(config.durationMinutes())
                    + " (" + config.durationMinutes() + " minutes)");
            System.out.println("--- Deployment smoke demo: environment=" + config.environment()
                    + ", trainingCapacity=" + config.maxParticipants()
                    + ", clientBookingLimit=" + config.maxActiveBookingsPerClient() + " ---");

            Client firstClient = new Client("C1", "Client1");
            int successfulClientBookings = 0;
            boolean firstBooking = service.enrollClient("TR1", firstClient);
            verify(firstBooking, true, "first client booking");
            successfulClientBookings++;
            System.out.println("Smoke check passed: first booking accepted");

            boolean duplicateBooking = service.enrollClient("TR1", firstClient);
            verify(duplicateBooking, false, "duplicate booking");
            System.out.println("Smoke check passed: duplicate booking rejected");

            for (int i = 2; i <= config.maxActiveBookingsPerClient(); i++) {
                boolean accepted = service.enrollClient("TR" + i, firstClient);
                verify(accepted, true, "client booking " + i);
                successfulClientBookings++;
                System.out.println("Smoke check passed: active booking " + i + " accepted");
            }

            boolean overClientLimit = service.enrollClient("TR" + requiredTrainings, firstClient);
            verify(overClientLimit, false, "client active booking limit");
            System.out.println("Smoke check passed: client booking limit enforced");

            for (int i = 2; i <= config.maxParticipants(); i++) {
                boolean accepted = service.enrollClient("TR1", new Client("C" + i, "Client" + i));
                verify(accepted, true, "training participant " + i);
            }
            boolean overCapacity = service.enrollClient("TR1",
                    new Client("C-over", "OverCapacityClient"));
            verify(overCapacity, false, "training capacity");
            System.out.println("Smoke check passed: training capacity enforced");

            System.out.println("Metrics endpoint: http://localhost:" + metricsServer.getPort() + "/metrics");
            System.out.println("SMOKE_TEST_OK environment=" + config.environment()
                    + " maxParticipants=" + config.maxParticipants()
                    + " maxActiveBookingsPerClient=" + config.maxActiveBookingsPerClient()
                    + " acceptedClientBookings=" + successfulClientBookings);
            if (!runOnce) {
                System.out.println("Press Enter to exit...");
                System.in.read();
            }
        } finally {
            metricsServer.stop();
        }
    }

    private static void verify(boolean actual, boolean expected, String checkName) {
        if (actual != expected) throw new IllegalStateException("Smoke test failed: " + checkName);
    }
}
