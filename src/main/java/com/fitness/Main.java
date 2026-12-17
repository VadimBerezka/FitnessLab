package com.fitness;

import com.fitness.model.*;
import com.fitness.notification.*;
import com.fitness.repository.*;
import com.fitness.service.TrainingService;
import com.fitness.config.AppConfig;
import com.fitness.config.ConfigLoader;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import io.micrometer.prometheusmetrics.PrometheusConfig;
import java.time.LocalTime;

public class Main {
    public static void main(String[] args) throws Exception {
        String configPath = args.length > 0 ? args[0] : "config/" + System.getenv().getOrDefault("APP_ENV", "dev") + ".properties";
        boolean runOnce = args.length > 1 && "--once".equals(args[1]);
        AppConfig config = ConfigLoader.load(configPath);
        // 1. Create the Prometheus metrics registry.
        PrometheusMeterRegistry meterRegistry =
                new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);

        // 2. Start the HTTP server for /metrics.
        MetricsServer metricsServer = new MetricsServer(meterRegistry, config.metricsPort());

        // 3. Assemble dependencies.
        TrainingRepository repository = new InMemoryTrainingRepository();
        NotificationService notifier = new ConsoleNotificationService();
        TrainingService service = new TrainingService(repository, notifier, meterRegistry);

        // 4. Demonstrate enrollment operations.
        Trainer trainer = new Trainer("T1", "Alex", "Yoga");
        Training yoga = new Training("TR1", "Yoga", trainer, config.maxParticipants(), config.durationMinutes());
        repository.save(yoga);

        LocalTime startsAt = LocalTime.of(18, 0);
        System.out.println("Training schedule: " + startsAt + "-" + startsAt.plusMinutes(yoga.getDurationMinutes())
                + " (" + yoga.getDurationMinutes() + " minutes)");
        System.out.println("--- Enrollment demo: environment=" + config.environment()
                + ", capacity=" + config.maxParticipants() + " ---");
        Client firstClient = new Client("C1", "Client1");
        System.out.println("Attempt 1: enroll " + firstClient.getName());
        service.enrollClient("TR1", firstClient);
        System.out.println("Duplicate enrollment for Client1 (expected rejection)");
        service.enrollClient("TR1", firstClient);
        for (int i = 2; i <= config.maxParticipants(); i++) {
            Client client = new Client("C" + i, "Client" + i);
            System.out.println("Attempt " + i + ": enroll " + client.getName());
            service.enrollClient("TR1", client);
        }
        System.out.println("Attempt " + (config.maxParticipants() + 1) + ": enrollment over capacity");
        service.enrollClient("TR1", new Client("C-extra", "ExtraClient"));

        System.out.println("Application is running. Metrics: http://localhost:" + metricsServer.getPort() + "/metrics");
        System.out.println("Environment: " + config.environment() + ", max participants: " + config.maxParticipants());
        if (!runOnce) {
            System.out.println("Press Enter to exit...");
            System.in.read();
        }

        metricsServer.stop();
    }
}
