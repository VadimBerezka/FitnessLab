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

        System.out.println("--- Успешная запись 1 ---");
        service.enrollClient("TR1", new Client("C1", "Анна"));
        LocalTime startsAt = LocalTime.of(18, 0);
        System.out.println("Тренировка: " + startsAt + "–" + startsAt.plusMinutes(yoga.getDurationMinutes())
                + " (" + yoga.getDurationMinutes() + " мин.)");

        System.out.println("--- Успешная запись 2 ---");
        service.enrollClient("TR1", new Client("C2", "Борис"));

        System.out.println("--- Отказ: мест нет (индивидуальная метрика) ---");
        service.enrollClient("TR1", new Client("C3", "Виктор"));

        System.out.println("--- Отказ: уже записан ---");
        service.enrollClient("TR1", new Client("C1", "Анна"));

        System.out.println("Приложение работает. Метрики: http://localhost:" + metricsServer.getPort() + "/metrics");
        System.out.println("Окружение: " + config.environment() + ", максимум участников: " + config.maxParticipants());
        System.out.println("Нажми Enter для выхода...");
        System.in.read();

        metricsServer.stop();
    }
}
