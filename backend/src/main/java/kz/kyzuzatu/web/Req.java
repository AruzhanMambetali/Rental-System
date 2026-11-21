package kz.kyzuzatu.web;

import java.util.List;

/** Тела запросов и проверка полей */
public final class Req {
    private Req() {}

    public record Register(String name, String email, String password) {}
    public record Login(String email, String password) {}
    public record PhotoIn(String src, String tone) {}
    public record ItemIn(String name, String size, String color, Integer rent, Integer sale, String desc,
                         String tone, String status, List<PhotoIn> photos) {}
    public record OrderIn(Long itemId, String type, String from, String to, String name, String phone, String note) {}
    public record Status(String status) {}
    public record Paid(Boolean paid) {}
    public record Role(String role) {}

    /** Строковое поле: обрезает пробелы, проверяет обязательность и длину */
    public static String str(String v, String field, int max, boolean required) {
        String s = v == null ? "" : v.trim();
        if (required && s.isEmpty()) throw ApiException.badRequest("Поле «" + field + "» обязательно");
        if (s.length() > max) throw ApiException.badRequest("Поле «" + field + "» слишком длинное");
        return s;
    }

    public static int posInt(Integer v, String field) {
        if (v == null || v <= 0) throw ApiException.badRequest("Поле «" + field + "» должно быть положительным числом");
        return v;
    }
}
