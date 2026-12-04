package com.zjgsu.scy.registration.messaging;

public record RegistrationCreated(
        String eventId,
        Long registrationId,
        Long memberId,
        Long activityId,
        String occurredAt) {
}
