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
        // 1. Создаём реестр метрик Prometheus
        PrometheusMeterRegistry meterRegistry =
                new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);

        // 2. Запускаем HTTP-сервер для /metrics
        MetricsServer metricsServer = new MetricsServer(meterRegistry, config.metricsPort());

        // 3. Собираем зависимости
        TrainingRepository repository = new InMemoryTrainingRepository();
        NotificationService notifier = new ConsoleNotificationService();
        TrainingService service = new TrainingService(repository, notifier, meterRegistry);

        // 4. Демонстрация операций
        Trainer trainer = new Trainer("T1", "Иван", "Йога");
        Training yoga = new Training("TR1", "Йога", trainer, config.maxParticipants(), config.durationMinutes());
        repository.save(yoga);

        LocalTime startsAt = LocalTime.of(18, 0);
        System.out.println("Тренировка: " + startsAt + "–" + startsAt.plusMinutes(yoga.getDurationMinutes())
                + " (" + yoga.getDurationMinutes() + " мин.)");
        System.out.println("--- Демонстрация записи: окружение=" + config.environment()
                + ", лимит=" + config.maxParticipants() + " ---");
        Client firstClient = new Client("C1", "Клиент1");
        System.out.println("Попытка 1: запись клиента " + firstClient.getName());
        service.enrollClient("TR1", firstClient);
        System.out.println("Повторная запись первого клиента (ожидается отказ)");
        service.enrollClient("TR1", firstClient);
        for (int i = 2; i <= config.maxParticipants(); i++) {
            Client client = new Client("C" + i, "Клиент" + i);
            System.out.println("Попытка " + i + ": запись клиента " + client.getName());
            service.enrollClient("TR1", client);
        }
        System.out.println("Попытка " + (config.maxParticipants() + 1) + ": запись сверх лимита");
        service.enrollClient("TR1", new Client("C-extra", "Сверхлимитный клиент"));

        System.out.println("Приложение работает. Метрики: http://localhost:" + metricsServer.getPort() + "/metrics");
        System.out.println("Окружение: " + config.environment() + ", максимум участников: " + config.maxParticipants());
        if (!runOnce) {
            System.out.println("Нажми Enter для выхода...");
            System.in.read();
        }

        metricsServer.stop();
    }
}
