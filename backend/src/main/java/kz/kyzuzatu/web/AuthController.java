package kz.kyzuzatu.web;

import kz.kyzuzatu.config.AuthUser;
import kz.kyzuzatu.config.JwtService;
import kz.kyzuzatu.domain.User;
import kz.kyzuzatu.repo.UserRepository;
import kz.kyzuzatu.web.Dto.AuthResponse;
import kz.kyzuzatu.web.Dto.UserDto;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;
import java.util.regex.Pattern;

/** /api/auth — регистрация, вход, текущий пользователь */
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthController(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    /** Регистрация всегда создаёт клиента — роли сотрудников назначает владелец */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public AuthResponse register(@RequestBody Req.Register in) {
        String name = Req.str(in.name(), "Имя", 80, true);
        String email = Req.str(in.email(), "Email", 120, true).toLowerCase(Locale.ROOT);
        String password = Req.str(in.password(), "Пароль", 100, true);
        if (!EMAIL.matcher(email).matches()) throw ApiException.badRequest("Некорректный email");
        if (password.length() < 4) throw ApiException.badRequest("Пароль должен быть не короче 4 символов");
        if (users.existsByEmail(email)) throw new ApiException(409, "Этот email уже зарегистрирован");
        User u = users.save(new User(name, email, encoder.encode(password), User.CLIENT));
        return new AuthResponse(jwt.create(u), UserDto.of(u));
    }

    @PostMapping("/login")
    public AuthResponse login(@RequestBody Req.Login in) {
        String email = Req.str(in.email(), "Email", 120, true).toLowerCase(Locale.ROOT);
        String password = Req.str(in.password(), "Пароль", 100, true);
        User u = users.findByEmail(email)
                .filter(x -> encoder.matches(password, x.getPasswordHash()))
                .orElseThrow(() -> new ApiException(401, "Неверный email или пароль"));
        return new AuthResponse(jwt.create(u), UserDto.of(u));
    }

    @GetMapping("/me")
    public UserDto me(@AuthenticationPrincipal AuthUser me) {
        return new UserDto(me.id(), me.name(), me.email(), me.role());
    }
}
