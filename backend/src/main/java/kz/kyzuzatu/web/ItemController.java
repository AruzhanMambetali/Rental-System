package kz.kyzuzatu.web;

import kz.kyzuzatu.service.ItemService;
import kz.kyzuzatu.web.Dto.ItemDto;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** /api/items — каталог платьев. Чтение — всем, изменение — менеджеру и владельцу (см. SecurityConfig) */
@RestController
@RequestMapping("/api/items")
public class ItemController {
    private final ItemService items;

    public ItemController(ItemService items) {
        this.items = items;
    }

    @GetMapping
    public List<ItemDto> all() {
        return items.all();
    }

    @GetMapping("/{id}")
    public ItemDto one(@PathVariable Long id) {
        return items.one(id);
    }

    /** Платье по коду с QR-бирки: /api/items/code/KU-001 */
    @GetMapping("/code/{code}")
    public ItemDto byCode(@PathVariable String code) {
        return items.byCode(code);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ItemDto create(@RequestBody Req.ItemIn in) {
        return items.create(in);
    }

    @PatchMapping("/{id}")
    public ItemDto update(@PathVariable Long id, @RequestBody Req.ItemIn in) {
        return items.update(id, in);
    }

    @PatchMapping("/{id}/status")
    public ItemDto status(@PathVariable Long id, @RequestBody Req.Status in) {
        return items.setStatus(id, in.status());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        items.delete(id);
    }
}
