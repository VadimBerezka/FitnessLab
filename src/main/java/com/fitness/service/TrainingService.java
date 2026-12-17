package com.fitness.service;

import com.fitness.model.Client;
import com.fitness.model.Training;
import com.fitness.notification.NotificationService;
import com.fitness.repository.TrainingRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

public class TrainingService {
    private final TrainingRepository repository;
    private final NotificationService notificationService;

    // Метрики
    private final Counter operationsTotal;
    private final Counter successTotal;
    private final Counter errorsTotal;
    private final Counter noSeatsTotal;

    public TrainingService(TrainingRepository repository,
                           NotificationService notificationService,
                           MeterRegistry meterRegistry) { // <-- новая зависимость
        this.repository = repository;
        this.notificationService = notificationService;

        // Регистрируем счётчики
        this.operationsTotal = Counter.builder("fitness.enroll.operations")
                .description("Total enrollment attempts")
                .register(meterRegistry);

        this.successTotal = Counter.builder("fitness.enroll.success")
                .description("Successful enrollments")
                .register(meterRegistry);

        this.errorsTotal = Counter.builder("fitness.enroll.errors")
                .description("Failed enrollments")
                .register(meterRegistry);

        this.noSeatsTotal = Counter.builder("fitness.enroll.no_seats")
                .description("Rejected because no seats available")
                .register(meterRegistry);
    }

    public boolean enrollClient(String trainingId, Client client) {
        operationsTotal.increment(); // каждая попытка — операция

        Training training = repository.findById(trainingId)
                .orElseThrow(() -> {
                    errorsTotal.increment(); // ошибка: тренировка не найдена
                    return new IllegalArgumentException("Training not found: " + trainingId);
                });

        if (training.isFull()) {
            errorsTotal.increment();    // ошибка
            noSeatsTotal.increment();   // индивидуальная метрика: нет мест
            notificationService.notify("Enrollment rejected: no seats available (capacity " + training.getMaxParticipants() + ").");
            return false;
        }

        boolean added = training.addParticipant(client);
        if (added) {
            repository.save(training);
            successTotal.increment();   // успех
            notificationService.notify("Client " + client.getName() + " enrolled successfully.");
        } else {
            errorsTotal.increment();    // ошибка: уже записан
            notificationService.notify("Client " + client.getName() + " is already enrolled.");
        }
        return added;
    }
}
