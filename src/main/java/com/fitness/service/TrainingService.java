package com.fitness.service;

import com.fitness.model.Client;
import com.fitness.model.Training;
import com.fitness.notification.NotificationService;
import com.fitness.repository.TrainingRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.HashMap;
import java.util.Map;

public class TrainingService {
    private final TrainingRepository repository;
    private final NotificationService notificationService;
    private final int maxActiveBookingsPerClient;
    private final Map<String, Integer> activeBookingsByClient = new HashMap<>();

    // Метрики
    private final Counter operationsTotal;
    private final Counter successTotal;
    private final Counter errorsTotal;
    private final Counter noSeatsTotal;

    public TrainingService(TrainingRepository repository,
                           NotificationService notificationService,
                           MeterRegistry meterRegistry) { // <-- новая зависимость
        this(repository, notificationService, meterRegistry, Integer.MAX_VALUE);
    }

    public TrainingService(TrainingRepository repository,
                           NotificationService notificationService,
                           MeterRegistry meterRegistry,
                           int maxActiveBookingsPerClient) {
        this.repository = repository;
        this.notificationService = notificationService;
        if (maxActiveBookingsPerClient <= 0) throw new IllegalArgumentException("maxActiveBookingsPerClient must be greater than zero");
        this.maxActiveBookingsPerClient = maxActiveBookingsPerClient;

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

        if (training.hasParticipant(client)) {
            errorsTotal.increment();
            notificationService.notify("Client " + client.getName() + " is already enrolled.");
            return false;
        }

        int activeBookings = activeBookingsByClient.getOrDefault(client.getId(), 0);
        if (activeBookings >= maxActiveBookingsPerClient) {
            errorsTotal.increment();
            notificationService.notify("Enrollment rejected: client booking limit reached (limit "
                    + maxActiveBookingsPerClient + ").");
            return false;
        }

        boolean added = training.addParticipant(client);
        if (added) {
            repository.save(training);
            activeBookingsByClient.put(client.getId(), activeBookings + 1);
            successTotal.increment();   // успех
            notificationService.notify("Client " + client.getName() + " enrolled successfully.");
        } else {
            errorsTotal.increment();    // ошибка: уже записан
            notificationService.notify("Client " + client.getName() + " is already enrolled.");
        }
        return added;
    }
}
