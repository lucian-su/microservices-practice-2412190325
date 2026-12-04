package com.zjgsu.scy.notification.controller;

import com.zjgsu.scy.notification.model.Notification;
import com.zjgsu.scy.notification.service.NotificationService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService notifications;

    public NotificationController(NotificationService notifications) {
        this.notifications = notifications;
    }

    @GetMapping("/member/{memberId}")
    public List<Notification> findByMember(@PathVariable Long memberId) {
        return notifications.findByMemberId(memberId);
    }
}
