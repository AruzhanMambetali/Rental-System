package kz.kyzuzatu.service;

import kz.kyzuzatu.domain.Notification;
import kz.kyzuzatu.domain.User;
import kz.kyzuzatu.repo.NotificationRepository;
import kz.kyzuzatu.repo.UserRepository;
import kz.kyzuzatu.web.Dto.NotificationDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Уведомления внутри системы (колокольчик на сайте) */
@Service
public class NotificationService {
    private final NotificationRepository notifications;
    private final UserRepository users;

    public NotificationService(NotificationRepository notifications, UserRepository users) {
        this.notifications = notifications;
        this.users = users;
    }

    public void notify(User user, String text, String link) {
        notifications.save(new Notification(user, text, link));
    }

    /** Всем менеджерам и владельцу */
    public void notifyStaff(String text) {
        for (User u : users.findByRoleIn(List.of(User.MANAGER, User.OWNER))) {
            notifications.save(new Notification(u, text, null));
        }
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> list(Long userId) {
        return notifications.findTop30ByUser_IdOrderByIdDesc(userId).stream().map(NotificationDto::of).toList();
    }

    @Transactional
    public void markAllRead(Long userId) {
        notifications.markAllRead(userId);
    }
}
