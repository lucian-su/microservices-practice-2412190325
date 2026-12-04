package com.zjgsu.scy.notification.service;

import com.zjgsu.scy.notification.model.Notification;
import com.zjgsu.scy.notification.repository.NotificationRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {
    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public boolean store(String eventId, Long registrationId, Long memberId,
                         Long activityId, String message, String occurredAt) {
        if (repository.existsById(eventId)) {
            return false;
        }
        repository.saveAndFlush(new Notification(eventId, registrationId, memberId,
                activityId, message, occurredAt));
        return true;
    }

    @Transactional(readOnly = true)
    public List<Notification> findByMemberId(Long memberId) {
        return repository.findByMemberIdOrderByOccurredAtDesc(memberId);
    }
}
