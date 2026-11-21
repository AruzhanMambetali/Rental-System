package kz.kyzuzatu.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Заказ: аренда (с датами) или покупка. */
@Entity
@Table(name = "orders")
public class RentalOrder {
    public static final String RENT = "rent", SALE = "sale";
    public static final String PENDING = "pending", CONFIRMED = "confirmed", CANCELLED = "cancelled";
    public static final List<String> STATUSES = List.of(PENDING, CONFIRMED, CANCELLED);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @Column(name = "order_type", nullable = false, length = 10)
    private String type;

    /** Даты выдачи и возврата — только для аренды */
    private LocalDate startDate;
    private LocalDate endDate;

    @Column(nullable = false, length = 20)
    private String status = PENDING;

    @Column(nullable = false, length = 30)
    private String phone;

    @Column(name = "client_name", length = 120)
    private String clientName;

    @Column(length = 1000)
    private String note;

    @Column(nullable = false)
    private int total;

    @Column(nullable = false)
    private int prepay;

    @Column(nullable = false)
    private boolean paid;

    /** Напоминание о возврате уже отправлено */
    @Column(nullable = false)
    private boolean reminderSent;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public RentalOrder() {}

    public boolean isRent() { return RENT.equals(type); }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public Item getItem() { return item; }
    public void setItem(Item item) { this.item = item; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getClientName() { return clientName; }
    public void setClientName(String clientName) { this.clientName = clientName; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public int getTotal() { return total; }
    public void setTotal(int total) { this.total = total; }
    public int getPrepay() { return prepay; }
    public void setPrepay(int prepay) { this.prepay = prepay; }
    public boolean isPaid() { return paid; }
    public void setPaid(boolean paid) { this.paid = paid; }
    public boolean isReminderSent() { return reminderSent; }
    public void setReminderSent(boolean reminderSent) { this.reminderSent = reminderSent; }
    public Instant getCreatedAt() { return createdAt; }
}
