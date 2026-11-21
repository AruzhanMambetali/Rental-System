package kz.kyzuzatu.web;

import kz.kyzuzatu.config.AuthUser;
import kz.kyzuzatu.service.OrderService;
import kz.kyzuzatu.web.Dto.BusyDto;
import kz.kyzuzatu.web.Dto.OrderDto;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** /api/orders — заказы */
@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orders;

    public OrderController(OrderService orders) {
        this.orders = orders;
    }

    /** Занятые даты для календаря (без личных данных) — доступно всем */
    @GetMapping("/busy")
    public List<BusyDto> busy() {
        return orders.busy();
    }

    @GetMapping
    public List<OrderDto> list(@AuthenticationPrincipal AuthUser me) {
        return orders.list(me);
    }

    /** Оформить заказ. При конфликте дат — 409 и ближайшие свободные даты в поле slots */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderDto place(@AuthenticationPrincipal AuthUser me, @RequestBody Req.OrderIn in) {
        return orders.place(me, in);
    }

    @PatchMapping("/{id}/status")
    public OrderDto status(@PathVariable Long id, @RequestBody Req.Status in) {
        return orders.setStatus(id, in.status());
    }

    @PatchMapping("/{id}/paid")
    public OrderDto paid(@AuthenticationPrincipal AuthUser me, @PathVariable Long id, @RequestBody(required = false) Req.Paid in) {
        return orders.markPaid(me, id, in == null ? null : in.paid());
    }
}
