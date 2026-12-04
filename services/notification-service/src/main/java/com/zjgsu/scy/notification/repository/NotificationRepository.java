package com.zjgsu.scy.notification.repository;

import com.zjgsu.scy.notification.model.Notification;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, String> {
    List<Notification> findByMemberIdOrderByOccurredAtDesc(Long memberId);
}
