package kz.kyzuzatu.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Проверка конфликта дат. Диапазоны аренды одного платья не должны пересекаться,
 * с учётом дней на чистку до и после чужой аренды.
 */
@Component
public class DateRules {
    public record Range(LocalDate from, LocalDate to) {}

    private final int cleanDays;

    public DateRules(@Value("${app.clean-days:2}") int cleanDays) {
        this.cleanDays = cleanDays;
    }

    public static long days(LocalDate from, LocalDate to) {
        return ChronoUnit.DAYS.between(from, to) + 1;
    }

    /** true — даты [a; b] пересекаются с какой-то активной арендой (включая дни чистки) */
    public boolean conflict(List<Range> live, LocalDate a, LocalDate b) {
        for (Range o : live) {
            if (!a.isAfter(o.to().plusDays(cleanDays)) && !b.plusDays(cleanDays).isBefore(o.from())) return true;
        }
        return false;
    }

    /** Две ближайшие свободные даты той же длины — их сайт предлагает при конфликте */
    public List<List<LocalDate>> nearest(List<Range> live, LocalDate from, long n) {
        List<List<LocalDate>> r = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = -30; i < 120 && r.size() < 2; i++) {
            LocalDate a = from.plusDays(i), b = a.plusDays(n - 1);
            if (!a.isBefore(today) && !conflict(live, a, b)) {
                r.add(List.of(a, b));
                i += (int) n;
            }
        }
        return r;
    }
}
