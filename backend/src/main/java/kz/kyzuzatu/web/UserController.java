package kz.kyzuzatu.web;

import kz.kyzuzatu.config.AuthUser;
import kz.kyzuzatu.domain.User;
import kz.kyzuzatu.repo.UserRepository;
import kz.kyzuzatu.web.Dto.UserDto;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** /api/users — список пользователей (сотрудники) и назначение ролей (владелец) */
@RestController
@RequestMapping("/api/users")
public class UserController {
    private static final List<String> ROLES = List.of(User.CLIENT, User.MANAGER, User.OWNER);
    private final UserRepository users;

    public UserController(UserRepository users) {
        this.users = users;
    }

    @GetMapping
    public List<UserDto> all() {
        return users.findAllByOrderByIdAsc().stream().map(UserDto::of).toList();
    }

    @PatchMapping("/{id}/role")
    @Transactional
    public UserDto role(@AuthenticationPrincipal AuthUser me, @PathVariable Long id, @RequestBody Req.Role in) {
        if (in.role() == null || !ROLES.contains(in.role())) throw ApiException.badRequest("Неизвестная роль");
        if (id.equals(me.id())) throw ApiException.badRequest("Нельзя менять роль самому себе");
        User u = users.findById(id).orElseThrow(() -> ApiException.notFound("Пользователь не найден"));
        u.setRole(in.role());
        return UserDto.of(u);
    }
}
