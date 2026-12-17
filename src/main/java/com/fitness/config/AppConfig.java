package com.fitness.config;

public record AppConfig(String environment, int maxParticipants, int durationMinutes, int metricsPort) { }
