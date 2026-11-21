package kz.kyzuzatu.web;

import kz.kyzuzatu.config.AuthUser;
import kz.kyzuzatu.repo.PaymentRepository;
import kz.kyzuzatu.repo.UserRepository;
import kz.kyzuzatu.service.NotificationService;
import kz.kyzuzatu.web.Dto.NotificationDto;
import kz.kyzuzatu.web.Dto.PaymentDto;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Уведомления, платежи и проверка работоспособности */
@RestController
@RequestMapping("/api")
public class MiscController {
    private final NotificationService notifications;
    private final PaymentRepository payments;
    private final UserRepository users;

    public MiscController(NotificationService notifications, PaymentRepository payments, UserRepository users) {
        this.notifications = notifications;
        this.payments = payments;
        this.users = users;
    }

    /** Сервер и база отвечают */
    @GetMapping("/health")
    public Map<String, Object> health() {
        users.count();
        return Map.of("ok", true);
    }

    /** Мои уведомления (последние 30) */
    @GetMapping("/notifications")
    public List<NotificationDto> notifications(@AuthenticationPrincipal AuthUser me) {
        return notifications.list(me.id());
    }

    /** Отметить все мои уведомления прочитанными */
    @PostMapping("/notifications/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void read(@AuthenticationPrincipal AuthUser me) {
        notifications.markAllRead(me.id());
    }

    /** Все платежи (сотрудники) */
    @GetMapping("/payments")
    @Transactional(readOnly = true)
    public List<PaymentDto> payments() {
        return payments.findAll(Sort.by("id")).stream().map(PaymentDto::of).toList();
    }
}
