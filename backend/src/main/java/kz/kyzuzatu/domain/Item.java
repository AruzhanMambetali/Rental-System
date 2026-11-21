package kz.kyzuzatu.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Платье (вещь) в каталоге. */
@Entity
@Table(name = "items")
public class Item {
    /** Жизненный цикл: в наличии → забронировано → в аренде / продано → на чистке → в наличии */
    public static final String AVAILABLE = "available", BOOKED = "booked", RENTED = "rented", SOLD = "sold", CLEANING = "cleaning";
    public static final List<String> STATUSES = List.of(AVAILABLE, BOOKED, RENTED, SOLD, CLEANING);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String article;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false, length = 40)
    private String color;

    @Column(name = "dress_size", nullable = false, length = 10)
    private String size;

    /** Цена аренды за день, ₸ */
    @Column(nullable = false)
    private int rent;

    /** Цена продажи, ₸ */
    @Column(nullable = false)
    private int sale;

    @Column(nullable = false, length = 20)
    private String status = AVAILABLE;

    /** Когда статус менялся последний раз — по нему платье само возвращается из чистки */
    @Column(nullable = false)
    private Instant statusChangedAt = Instant.now();

    @Column(nullable = false, length = 40)
    private String tone = "#F1E4EE";

    @Column(length = 2000)
    private String description;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "item", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC")
    private List<Photo> photos = new ArrayList<>();

    public Item() {}

    /** Сменить статус и запомнить время смены */
    public void changeStatus(String newStatus) {
        if (!newStatus.equals(status)) {
            status = newStatus;
            statusChangedAt = Instant.now();
        }
    }

    public Long getId() { return id; }
    public String getArticle() { return article; }
    public void setArticle(String article) { this.article = article; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public String getSize() { return size; }
    public void setSize(String size) { this.size = size; }
    public int getRent() { return rent; }
    public void setRent(int rent) { this.rent = rent; }
    public int getSale() { return sale; }
    public void setSale(int sale) { this.sale = sale; }
    public String getStatus() { return status; }
    public Instant getStatusChangedAt() { return statusChangedAt; }
    public void setStatusChangedAt(Instant statusChangedAt) { this.statusChangedAt = statusChangedAt; }
    public String getTone() { return tone; }
    public void setTone(String tone) { this.tone = tone; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Instant getCreatedAt() { return createdAt; }
    public List<Photo> getPhotos() { return photos; }
}
