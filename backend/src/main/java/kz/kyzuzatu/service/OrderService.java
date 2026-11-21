package kz.kyzuzatu.service;

import kz.kyzuzatu.config.AuthUser;
import kz.kyzuzatu.domain.Item;
import kz.kyzuzatu.domain.Payment;
import kz.kyzuzatu.domain.RentalOrder;
import kz.kyzuzatu.domain.User;
import kz.kyzuzatu.repo.ItemRepository;
import kz.kyzuzatu.repo.OrderRepository;
import kz.kyzuzatu.repo.PaymentRepository;
import kz.kyzuzatu.repo.UserRepository;
import kz.kyzuzatu.web.ApiException;
import kz.kyzuzatu.web.Dto.BusyDto;
import kz.kyzuzatu.web.Dto.OrderDto;
import kz.kyzuzatu.web.Req;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

/** Заказы: аренда и покупка. Здесь главная бизнес-логика — проверка конфликта дат. */
@Service
public class OrderService {
    private final OrderRepository orders;
    private final ItemRepository items;
    private final UserRepository users;
    private final PaymentRepository payments;
    private final NotificationService notifications;
    private final DateRules dates;
    private final double prepayShare;

    public OrderService(OrderRepository orders, ItemRepository items, UserRepository users, PaymentRepository payments,
                        NotificationService notifications, DateRules dates, @Value("${app.prepay:0.3}") double prepayShare) {
        this.orders = orders;
        this.items = items;
        this.users = users;
        this.payments = payments;
        this.notifications = notifications;
        this.dates = dates;
        this.prepayShare = prepayShare;
    }

    /** Занятые даты всех платьев — для календаря на сайте */
    @Transactional(readOnly = true)
    public List<BusyDto> busy() {
        return orders.findActiveRentals().stream().map(BusyDto::of).toList();
    }

    /** Клиент видит свои заказы, сотрудники — все */
    @Transactional(readOnly = true)
    public List<OrderDto> list(AuthUser me) {
        List<RentalOrder> list = me.isStaff() ? orders.findAllByOrderByIdAsc() : orders.findByUser_IdOrderByIdAsc(me.id());
        return list.stream().map(OrderDto::of).toList();
    }

    /**
     * Оформить заказ. Строка платья блокируется (SELECT ... FOR UPDATE), поэтому два одновременных
     * заказа на одно платье проверяются по очереди — двойная бронь невозможна.
     */
    @Transactional
    public OrderDto place(AuthUser me, Req.OrderIn in) {
        if (in.itemId() == null) throw ApiException.badRequest("Не выбрано платье");
        String type = in.type();
        if (!RentalOrder.RENT.equals(type) && !RentalOrder.SALE.equals(type)) throw ApiException.badRequest("Тип заказа: rent или sale");
        String phone = Req.str(in.phone(), "Телефон", 30, true);
        String note = Req.str(in.note(), "Комментарий", 1000, false);
        String name = Req.str(in.name(), "ФИО", 120, false);

        LocalDate from = null, to = null;
        if (RentalOrder.RENT.equals(type)) {
            from = date(in.from());
            to = date(in.to());
            if (from == null || to == null || to.isBefore(from)) throw ApiException.badRequest("Выберите корректные даты аренды");
            if (from.isBefore(LocalDate.now())) throw ApiException.badRequest("Дата выдачи не может быть в прошлом");
            if (DateRules.days(from, to) > 60) throw ApiException.badRequest("Аренда не дольше 60 дней");
        }

        Item item = items.lockById(in.itemId()).orElseThrow(() -> ApiException.notFound("Платье не найдено"));
        if (Item.SOLD.equals(item.getStatus())) throw ApiException.badRequest("Это платье уже продано");

        if (from != null) {
            List<DateRules.Range> live = orders.findActiveRentalsOfItem(item.getId()).stream()
                    .map(o -> new DateRules.Range(o.getStartDate(), o.getEndDate())).toList();
            if (dates.conflict(live, from, to)) {
                throw new ApiException(409, "Эти даты заняты", Map.of("slots", dates.nearest(live, from, DateRules.days(from, to))));
            }
        }

        User user = users.findById(me.id()).orElseThrow(() -> new ApiException(401, "Нужно войти в аккаунт"));
        // Сумму считает сервер, а не браузер
        int total = from != null ? (int) (DateRules.days(from, to) * item.getRent()) : item.getSale();

        RentalOrder o = new RentalOrder();
        o.setUser(user);
        o.setItem(item);
        o.setType(type);
        o.setStartDate(from);
        o.setEndDate(to);
        o.setPhone(phone);
        o.setNote(note.isEmpty() ? null : note);
        o.setClientName(name.isEmpty() ? user.getName() : name);
        o.setTotal(total);
        o.setPrepay((int) Math.round(total * prepayShare));
        o = orders.save(o);

        if (Item.AVAILABLE.equals(item.getStatus())) item.changeStatus(Item.BOOKED);

        notifications.notify(user, "Заявка №" + o.getId() + " на платье «" + item.getName() + "» принята" + period(o)
                + ". Менеджер свяжется с вами насчёт предоплаты.", "/my-orders");
        notifications.notifyStaff("Новый заказ №" + o.getId() + ": «" + item.getName() + "», "
                + (o.isRent() ? "аренда" + period(o) : "покупка") + ". Клиент: " + o.getClientName() + ", " + phone);
        return OrderDto.of(o);
    }

    /** Подтвердить / отменить */
    @Transactional
    public OrderDto setStatus(Long id, String status) {
        if (status == null || !RentalOrder.STATUSES.contains(status)) throw ApiException.badRequest("Неизвестный статус заказа");
        RentalOrder o = find(id);
        if (status.equals(o.getStatus())) return OrderDto.of(o);
        o.setStatus(status);
        Item item = o.getItem();
        if (RentalOrder.CONFIRMED.equals(status)) {
            if (!o.isRent()) item.changeStatus(Item.SOLD);
            notifications.notify(o.getUser(), "Заказ №" + o.getId() + " подтверждён: «" + item.getName() + "»" + period(o) + ".", "/my-orders");
        }
        if (RentalOrder.CANCELLED.equals(status)) {
            // если других активных заказов на платье нет — оно снова в наличии
            if (Item.BOOKED.equals(item.getStatus()) && orders.countOtherActive(item.getId(), o.getId()) == 0) {
                item.changeStatus(Item.AVAILABLE);
            }
            notifications.notify(o.getUser(), "Заказ №" + o.getId() + " на платье «" + item.getName() + "» отменён.", "/my-orders");
        }
        return OrderDto.of(o);
    }

    /** Отметить предоплату: заказ помечается оплаченным, в таблицу payments пишется платёж */
    @Transactional
    public OrderDto markPaid(AuthUser me, Long id, Boolean paid) {
        RentalOrder o = find(id);
        boolean value = paid == null || paid;
        if (value && !o.isPaid()) {
            payments.save(new Payment(o, o.getPrepay(), Payment.PREPAY, me.id()));
            notifications.notify(o.getUser(), "Предоплата по заказу №" + o.getId() + " получена. Спасибо!", "/my-orders");
        }
        o.setPaid(value);
        return OrderDto.of(o);
    }

    private RentalOrder find(Long id) {
        return orders.findById(id).orElseThrow(() -> ApiException.notFound("Заказ не найден"));
    }

    static String period(RentalOrder o) {
        return o.isRent() ? " на даты " + o.getStartDate() + " — " + o.getEndDate() : "";
    }

    private static LocalDate date(String s) {
        if (s == null) return null;
        try {
            return LocalDate.parse(s);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
