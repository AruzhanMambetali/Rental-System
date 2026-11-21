package kz.kyzuzatu.service;

import kz.kyzuzatu.domain.User;
import kz.kyzuzatu.repo.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Команды без запуска сайта:
 *   user <email> <пароль> [client|manager|owner] [имя]  — создать пользователя или сменить пароль / роль
 *   reset                                                — вернуть базу к начальным данным
 */
@Component
@Order(2)
public class Cli implements CommandLineRunner {
    public static final List<String> COMMANDS = List.of("user", "reset");
    private static final List<String> ROLES = List.of(User.CLIENT, User.MANAGER, User.OWNER);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final Seeder seeder;

    public Cli(UserRepository users, PasswordEncoder encoder, Seeder seeder) {
        this.users = users;
        this.encoder = encoder;
        this.seeder = seeder;
    }

    @Override
    public void run(String... args) throws Exception {
        if (args.length == 0 || !COMMANDS.contains(args[0])) return;
        if (args[0].equals("reset")) {
            seeder.reset();
            System.out.println("\n  База возвращена к начальным данным.\n");
            return;
        }
        if (args.length < 3) {
            fail("Использование: npm run user -- <email> <пароль> [client|manager|owner] [имя]");
        }
        String email = args[1].trim().toLowerCase(Locale.ROOT);
        String password = args[2];
        String role = args.length > 3 ? args[3] : null;
        String name = args.length > 4 ? String.join(" ", Arrays.copyOfRange(args, 4, args.length)).trim() : "";
        if (password.length() < 6) fail("Пароль должен быть не короче 6 символов");
        if (role != null && !ROLES.contains(role)) fail("Роль: client, manager или owner");

        User u = users.findByEmail(email).orElse(null);
        boolean created = u == null;
        if (created) u = new User(name.isEmpty() ? email.split("@")[0] : name, email, null, role == null ? User.CLIENT : role);
        u.setPasswordHash(encoder.encode(password));
        if (role != null) u.setRole(role);
        if (!name.isEmpty()) u.setName(name);
        users.save(u);
        System.out.println("\n  " + (created ? "Создан" : "Обновлён") + ": " + u.getName() + " <" + u.getEmail() + ">, роль: " + u.getRole() + "\n");
    }

    private static void fail(String message) {
        System.err.println("\n  " + message + "\n");
        System.exit(1);
    }
}
