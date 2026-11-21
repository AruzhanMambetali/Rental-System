package kz.kyzuzatu.domain;

import jakarta.persistence.*;

/** Фото платья. Первое (sortOrder = 0) — главное. */
@Entity
@Table(name = "photos")
public class Photo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @Column(nullable = false, length = 300)
    private String src;

    @Column(nullable = false, length = 40)
    private String tone;

    @Column(nullable = false)
    private int sortOrder;

    public Photo() {}

    public Photo(Item item, String src, String tone, int sortOrder) {
        this.item = item; this.src = src; this.tone = tone; this.sortOrder = sortOrder;
    }

    public Long getId() { return id; }
    public Item getItem() { return item; }
    public String getSrc() { return src; }
    public String getTone() { return tone; }
    public int getSortOrder() { return sortOrder; }
}
