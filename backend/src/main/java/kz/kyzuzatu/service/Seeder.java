package kz.kyzuzatu.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import kz.kyzuzatu.domain.Item;
import kz.kyzuzatu.domain.Photo;
import kz.kyzuzatu.domain.RentalOrder;
import kz.kyzuzatu.domain.User;
import kz.kyzuzatu.repo.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/** Начальные данные (каталог платьев, аккаунты, примеры заказов) — при первом запуске на пустой базе */
@Component
@Order(1)
public class Seeder implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(Seeder.class);

    private final UserRepository users;
    private final ItemRepository items;
    private final PhotoRepository photos;
    private final OrderRepository orders;
    private final PaymentRepository payments;
    private final NotificationRepository notifications;
    private final PasswordEncoder encoder;
    private final ObjectMapper mapper;
    private final String seedPassword;

    public Seeder(UserRepository users, ItemRepository items, PhotoRepository photos, OrderRepository orders,
                  PaymentRepository payments, NotificationRepository notifications, PasswordEncoder encoder, ObjectMapper mapper,
                  @Value("${app.seed-password:1234}") String seedPassword) {
        this.users = users;
        this.items = items;
        this.photos = photos;
        this.orders = orders;
        this.payments = payments;
        this.notifications = notifications;
        this.encoder = encoder;
        this.mapper = mapper;
        this.seedPassword = seedPassword;
    }

    @Override
    @Transactional
    public void run(String... args) throws IOException {
        if (users.count() == 0) seed();
    }

    /** Удалить всё и заполнить заново (команда npm run db:reset) */
    @Transactional
    public void reset() throws IOException {
        notifications.deleteAllInBatch();
        payments.deleteAllInBatch();
        orders.deleteAllInBatch();
        photos.deleteAllInBatch();
        items.deleteAllInBatch();
        users.deleteAllInBatch();
        seed();
    }

    private void seed() throws IOException {
        JsonNode root;
        try (InputStream in = new ClassPathResource("seed-data.json").getInputStream()) {
            root = mapper.readTree(in);
        }
        Map<Long, User> userById = new HashMap<>();
        for (JsonNode u : root.get("users")) {
            User user = users.save(new User(u.get("name").asText(), u.get("email").asText(),
                    encoder.encode(seedPassword), u.get("role").asText()));
            userById.put(u.get("id").asLong(), user);
        }
        Map<Long, Item> itemById = new HashMap<>();
        for (JsonNode i : root.get("items")) {
            Item item = new Item();
            item.setArticle(i.get("article").asText());
            item.setName(i.get("name").asText());
            item.setColor(i.get("color").asText());
            item.setSize(i.get("size").asText());
            item.setRent(i.get("rent").asInt());
            item.setSale(i.get("sale").asInt());
            item.setTone(i.path("tone").asText("#F1E4EE"));
            if (i.hasNonNull("desc")) item.setDescription(i.get("desc").asText());
            item.changeStatus(i.get("status").asText());
            int n = 0;
            for (JsonNode p : i.path("photos")) {
                item.getPhotos().add(new Photo(item, p.get("src").asText(), p.path("tone").asText("#F1E4EE"), n++));
            }
            itemById.put(i.get("id").asLong(), items.save(item));
        }
        for (JsonNode o : root.get("orders")) {
            RentalOrder order = new RentalOrder();
            order.setUser(userById.get(o.get("userId").asLong()));
            order.setItem(itemById.get(o.get("itemId").asLong()));
            order.setType(o.get("type").asText());
            if (o.hasNonNull("from")) order.setStartDate(LocalDate.parse(o.get("from").asText()));
            if (o.hasNonNull("to")) order.setEndDate(LocalDate.parse(o.get("to").asText()));
            order.setStatus(o.get("status").asText());
            order.setPhone(o.get("phone").asText());
            order.setClientName(order.getUser().getName());
            order.setTotal(o.get("total").asInt());
            order.setPrepay(o.get("prepay").asInt());
            order.setPaid(o.get("paid").asBoolean());
            orders.save(order);
        }
        log.info("База заполнена начальными данными: {} пользователя, {} платьев, {} заказа",
                userById.size(), itemById.size(), root.get("orders").size());
    }
}
