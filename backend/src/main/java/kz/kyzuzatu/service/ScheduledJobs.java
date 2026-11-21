package kz.kyzuzatu.service;

import kz.kyzuzatu.domain.Item;
import kz.kyzuzatu.domain.RentalOrder;
import kz.kyzuzatu.repo.ItemRepository;
import kz.kyzuzatu.repo.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

/** Фоновые задачи: автоматический возврат из чистки и напоминания о возврате */
@Component
public class ScheduledJobs {
    private static final Logger log = LoggerFactory.getLogger(ScheduledJobs.class);

    private final ItemRepository items;
    private final OrderRepository orders;
    private final NotificationService notifications;
    private final Duration cleaning;

    public ScheduledJobs(ItemRepository items, OrderRepository orders, NotificationService notifications,
                         @Value("${app.cleaning-duration:48h}") Duration cleaning) {
        this.items = items;
        this.orders = orders;
        this.notifications = notifications;
        this.cleaning = cleaning;
    }

    /** Каждую минуту: платья, которые пробыли «На чистке» дольше app.cleaning-duration, снова «В наличии» */
    @Scheduled(initialDelay = 10_000, fixedDelay = 60_000)
    @Transactional
    public void finishCleaning() {
        for (Item item : items.findByStatusAndStatusChangedAtBefore(Item.CLEANING, Instant.now().minus(cleaning))) {
            item.changeStatus(Item.AVAILABLE);
            notifications.notifyStaff("Платье «" + item.getName() + "» (арт. " + item.getArticle() + ") после чистки снова в наличии.");
            log.info("Платье {} вернулось из чистки в наличие", item.getArticle());
        }
    }

    /** Каждые 10 минут: напоминание клиенту и салону — завтра день возврата платья */
    @Scheduled(initialDelay = 15_000, fixedDelay = 600_000)
    @Transactional
    public void returnReminders() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        for (RentalOrder o : orders.findReturnsWithoutReminder(tomorrow)) {
            String dress = "«" + o.getItem().getName() + "»";
            notifications.notify(o.getUser(), "Напоминание: завтра (" + tomorrow + ") нужно вернуть платье " + dress
                    + ". Заказ №" + o.getId() + ".", "/my-orders");
            notifications.notifyStaff("Завтра возврат: платье " + dress + ", заказ №" + o.getId()
                    + ", клиент " + o.getClientName() + ", " + o.getPhone() + ".");
            o.setReminderSent(true);
        }
    }
}
