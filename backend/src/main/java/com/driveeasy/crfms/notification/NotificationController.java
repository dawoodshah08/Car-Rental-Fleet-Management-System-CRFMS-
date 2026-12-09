package com.driveeasy.crfms.notification;

import com.driveeasy.crfms.security.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public Map<String, Object> getMyNotifications(@AuthenticationPrincipal UserPrincipal principal) {
        List<Notification> list = notificationService.getUserNotifications(principal.getId());
        long unread = notificationService.getUnreadCount(principal.getId());
        return Map.of("unreadCount", unread, "notifications", list);
    }

    @PatchMapping("/{id}/read")
    public void markRead(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
        notificationService.markAsRead(id, principal.getId());
    }

    @PatchMapping("/read-all")
    public void markAllRead(@AuthenticationPrincipal UserPrincipal principal) {
        notificationService.markAllAsRead(principal.getId());
    }
}
