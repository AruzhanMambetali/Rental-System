package kz.kyzuzatu.service;

import kz.kyzuzatu.domain.Item;
import kz.kyzuzatu.domain.Photo;
import kz.kyzuzatu.repo.ItemRepository;
import kz.kyzuzatu.repo.OrderRepository;
import kz.kyzuzatu.repo.PaymentRepository;
import kz.kyzuzatu.web.ApiException;
import kz.kyzuzatu.web.Dto.ItemDto;
import kz.kyzuzatu.web.Req;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Каталог платьев: добавление, изменение, статусы, удаление */
@Service
public class ItemService {
    private final ItemRepository items;
    private final OrderRepository orders;
    private final PaymentRepository payments;
    private final PhotoStorage photos;

    public ItemService(ItemRepository items, OrderRepository orders, PaymentRepository payments, PhotoStorage photos) {
        this.items = items;
        this.orders = orders;
        this.payments = payments;
        this.photos = photos;
    }

    @Transactional(readOnly = true)
    public List<ItemDto> all() {
        return items.findAllByOrderByIdAsc().stream().map(ItemDto::of).toList();
    }

    @Transactional(readOnly = true)
    public ItemDto one(Long id) {
        return ItemDto.of(find(id));
    }

    /** Платье по коду с QR-бирки: KU-001 */
    @Transactional(readOnly = true)
    public ItemDto byCode(String code) {
        String article = code.toUpperCase(Locale.ROOT).replaceFirst("^KU-", "");
        return ItemDto.of(items.findByArticle(article).orElseThrow(() -> ApiException.notFound("Платье не найдено")));
    }

    @Transactional
    public ItemDto create(Req.ItemIn in) {
        Item item = new Item();
        apply(item, in, false);
        // следующий артикул: 001, 002, ...
        int next = items.findAllArticles().stream().mapToInt(ItemService::number).max().orElse(0) + 1;
        item.setArticle(String.format("%03d", next));
        List<PhotoStorage.Saved> saved = photos.prepare(in.photos());
        if (in.tone() == null && !saved.isEmpty()) item.setTone(saved.get(0).tone());
        setPhotos(item, saved);
        return ItemDto.of(items.save(item));
    }

    /** Изменить платье. Если прислан photos — список фото заменяется целиком */
    @Transactional
    public ItemDto update(Long id, Req.ItemIn in) {
        Item item = find(id);
        apply(item, in, true);
        if (in.photos() != null) {
            Set<String> old = new HashSet<>();
            item.getPhotos().forEach(p -> old.add(p.getSrc()));
            List<PhotoStorage.Saved> saved = photos.prepare(in.photos());
            if (in.tone() == null && !saved.isEmpty()) item.setTone(saved.get(0).tone());
            setPhotos(item, saved);
            saved.forEach(s -> old.remove(s.src()));
            photos.remove(old);
        }
        return ItemDto.of(item);
    }

    @Transactional
    public ItemDto setStatus(Long id, String status) {
        if (status == null || !Item.STATUSES.contains(status)) throw ApiException.badRequest("Неизвестный статус");
        Item item = find(id);
        item.changeStatus(status);
        return ItemDto.of(item);
    }

    /** Удалить платье вместе с фото, заказами и платежами по ним */
    @Transactional
    public void delete(Long id) {
        Item item = find(id);
        List<String> srcs = item.getPhotos().stream().map(Photo::getSrc).toList();
        payments.deleteByItemId(id);
        orders.deleteByItemId(id);
        items.delete(item);
        photos.remove(srcs);
    }

    private Item find(Long id) {
        return items.findById(id).orElseThrow(() -> ApiException.notFound("Платье не найдено"));
    }

    /** Перенести поля из запроса. partial=true — для изменения: отсутствующие поля не трогаем */
    private void apply(Item item, Req.ItemIn in, boolean partial) {
        if (!partial || in.name() != null) item.setName(Req.str(in.name(), "Название", 80, true));
        if (!partial || in.size() != null) item.setSize(Req.str(in.size(), "Размер", 10, true));
        if (!partial || in.color() != null) {
            String c = Req.str(in.color(), "Цвет", 40, false);
            item.setColor(c.isEmpty() ? "—" : c);
        }
        if (!partial || in.rent() != null) item.setRent(Req.posInt(in.rent(), "Аренда"));
        if (!partial || in.sale() != null) item.setSale(Req.posInt(in.sale(), "Цена продажи"));
        if (in.desc() != null) {
            String d = Req.str(in.desc(), "Описание", 2000, false);
            item.setDescription(d.isEmpty() ? null : d);
        }
        if (in.tone() != null) item.setTone(PhotoStorage.tone(in.tone(), item.getTone()));
        if (in.status() != null) {
            if (!Item.STATUSES.contains(in.status())) throw ApiException.badRequest("Неизвестный статус");
            item.changeStatus(in.status());
        }
    }

    private static void setPhotos(Item item, List<PhotoStorage.Saved> saved) {
        item.getPhotos().clear();
        for (int i = 0; i < saved.size(); i++) {
            item.getPhotos().add(new Photo(item, saved.get(i).src(), saved.get(i).tone(), i));
        }
    }

    private static int number(String article) {
        try {
            return Integer.parseInt(article.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
