package kz.kyzuzatu.domain;

import jakarta.persistence.*;
import java.time.Instant;

/** Платёж по заказу (сейчас — полученная предоплата). Кто и когда отметил оплату. */
@Entity
@Table(name = "payments")
public class Payment {
    public static final String PREPAY = "prepay";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private RentalOrder order;

    @Column(nullable = false)
    private int amount;

    @Column(nullable = false, length = 20)
    private String kind = PREPAY;

    /** id сотрудника, который отметил оплату */
    private Long recordedBy;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public Payment() {}

    public Payment(RentalOrder order, int amount, String kind, Long recordedBy) {
        this.order = order; this.amount = amount; this.kind = kind; this.recordedBy = recordedBy;
    }

    public Long getId() { return id; }
    public RentalOrder getOrder() { return order; }
    public int getAmount() { return amount; }
    public String getKind() { return kind; }
    public Long getRecordedBy() { return recordedBy; }
    public Instant getCreatedAt() { return createdAt; }
}
