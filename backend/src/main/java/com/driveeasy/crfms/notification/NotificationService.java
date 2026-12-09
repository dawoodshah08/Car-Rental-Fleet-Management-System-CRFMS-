package com.driveeasy.crfms.notification;

import com.driveeasy.crfms.user.User;
import com.driveeasy.crfms.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

/**
 * Single-responsibility service for in-app notifications and simulated SMS/Email logs.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository notificationRepository, UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void sendAlert(User user, String title, String message) {
        if (user == null) return;
        notificationRepository.save(new Notification(user, title, message, NotificationChannel.IN_APP));
        notificationRepository.save(new Notification(user, title, "[EMAIL -> " + user.getEmail() + "] " + message, NotificationChannel.EMAIL_LOG));
        notificationRepository.save(new Notification(user, title, "[SMS -> " + user.getPhone() + "] " + message, NotificationChannel.SMS_LOG));
        log.info("Alert dispatched to {} ({}): {} - {}", user.getEmail(), user.getPhone(), title, message);
    }

    @Transactional
    public void sendAlertByUserId(Long userId, String title, String message) {
        userRepository.findById(userId).ifPresent(u -> sendAlert(u, title, message));
    }

    public List<Notification> getUserNotifications(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadStatusFalse(userId);
    }

    @Transactional
    public void markAsRead(Long notificationId, Long userId) {
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new NoSuchElementException("Notification not found"));
        if (!n.getUser().getId().equals(userId)) {
            throw new IllegalStateException("Cannot mark another user's notification");
        }
        n.setReadStatus(true);
        notificationRepository.save(n);
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        List<Notification> list = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        list.forEach(n -> n.setReadStatus(true));
        notificationRepository.saveAll(list);
    }
}
