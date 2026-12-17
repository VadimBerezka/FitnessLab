package com.fitness;

import com.fitness.model.Client;
import com.fitness.model.Trainer;
import com.fitness.model.Training;
import com.fitness.notification.NotificationService;
import com.fitness.repository.InMemoryTrainingRepository;
import com.fitness.repository.TrainingRepository;
import com.fitness.service.TrainingService;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry; // <-- ДОБАВИЛИ ИМПОРТ
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TrainingServiceTest {

    static class NotificationSpy implements NotificationService {
        String lastMessage;
        @Override public void notify(String message) { lastMessage = message; }
    }

    private TrainingRepository repository;
    private TrainingService service;
    private Training training;
    private NotificationSpy spy;

    @BeforeEach
    void setUp() {
        repository = new InMemoryTrainingRepository();
        spy = new NotificationSpy();

        // ВОТ ЗДЕСЬ ДОБАВИЛСЯ ТРЕТИЙ ПАРАМЕТР
        service = new TrainingService(repository, spy, new SimpleMeterRegistry());

        Trainer trainer = new Trainer("T1", "Иван", "Йога");
        training = new Training("TR1", "Йога", trainer, 2);
        repository.save(training);
    }

    @Test
    void shouldEnrollClientSuccessfully() {
        boolean result = service.enrollClient("TR1", new Client("C1", "Анна"));
        assertTrue(result);
        assertEquals(1, training.getParticipants().size());
        assertTrue(spy.lastMessage.contains("enrolled successfully"));
    }

    @Test
    void shouldRejectDuplicateEnrollment() {
        Client anna = new Client("C1", "Анна");
        service.enrollClient("TR1", anna);
        boolean second = service.enrollClient("TR1", anna);

        assertFalse(second);
        assertEquals(1, training.getParticipants().size());
        assertTrue(spy.lastMessage.contains("already enrolled"));
    }

    @Test
    void shouldRejectEnrollmentWhenTrainingIsFull() {
        service.enrollClient("TR1", new Client("C1", "Анна"));
        service.enrollClient("TR1", new Client("C2", "Борис"));

        boolean third = service.enrollClient("TR1", new Client("C3", "Виктор"));

        assertFalse(third);
        assertEquals(2, training.getParticipants().size());
        assertTrue(spy.lastMessage.contains("no seats available"));
    }

    @Test
    void shouldRejectClientWhenActiveBookingLimitIsReached() {
        Training secondTraining = new Training("TR2", "Pilates",
                new Trainer("T2", "Morgan", "Pilates"), 2);
        repository.save(secondTraining);
        service = new TrainingService(repository, spy, new SimpleMeterRegistry(), 1);
        Client client = new Client("C9", "Taylor");

        assertTrue(service.enrollClient("TR1", client));
        assertFalse(service.enrollClient("TR2", client));
        assertTrue(spy.lastMessage.contains("client booking limit reached"));
    }
}
