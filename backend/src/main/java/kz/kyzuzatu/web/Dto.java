package kz.kyzuzatu.web;

import kz.kyzuzatu.domain.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Форматы JSON, которые API отдаёт фронтенду (такие же, как ждёт src/store.jsx) */
public final class Dto {
    private Dto() {}

    public record UserDto(Long id, String name, String email, String role) {
        public static UserDto of(User u) { return new UserDto(u.getId(), u.getName(), u.getEmail(), u.getRole()); }
    }

    public record AuthResponse(String token, UserDto user) {}

    public record PhotoDto(String src, String tone) {}

    public record ItemDto(Long id, String article, String name, String color, String size, int rent, int sale,
                          String status, String tone, String desc, List<PhotoDto> photos) {
        public static ItemDto of(Item i) {
            return new ItemDto(i.getId(), i.getArticle(), i.getName(), i.getColor(), i.getSize(), i.getRent(), i.getSale(),
                    i.getStatus(), i.getTone(), i.getDescription(),
                    i.getPhotos().stream().map(p -> new PhotoDto(p.getSrc(), p.getTone())).toList());
        }
    }

    public record OrderDto(Long id, Long userId, Long itemId, String type, LocalDate from, LocalDate to, String status,
                           String phone, String name, String note, int total, int prepay, boolean paid, Instant createdAt) {
        public static OrderDto of(RentalOrder o) {
            return new OrderDto(o.getId(), o.getUser().getId(), o.getItem().getId(), o.getType(), o.getStartDate(), o.getEndDate(),
                    o.getStatus(), o.getPhone(), o.getClientName(), o.getNote(), o.getTotal(), o.getPrepay(), o.isPaid(), o.getCreatedAt());
        }
    }

    /** Занятые даты без личных данных */
    public record BusyDto(Long itemId, LocalDate from, LocalDate to) {
        public static BusyDto of(RentalOrder o) { return new BusyDto(o.getItem().getId(), o.getStartDate(), o.getEndDate()); }
    }

    public record PaymentDto(Long id, Long orderId, int amount, String kind, Long recordedBy, Instant createdAt) {
        public static PaymentDto of(Payment p) {
            return new PaymentDto(p.getId(), p.getOrder().getId(), p.getAmount(), p.getKind(), p.getRecordedBy(), p.getCreatedAt());
        }
    }

    public record NotificationDto(Long id, String text, String link, boolean read, Instant createdAt) {
        public static NotificationDto of(Notification n) {
            return new NotificationDto(n.getId(), n.getMessage(), n.getLink(), n.isRead(), n.getCreatedAt());
        }
    }
}
