package kz.kyzuzatu.config;

import kz.kyzuzatu.domain.User;

/** Текущий пользователь запроса (кладётся в SecurityContext из JWT) */
public record AuthUser(Long id, String name, String email, String role) {
    public static AuthUser of(User u) { return new AuthUser(u.getId(), u.getName(), u.getEmail(), u.getRole()); }

    public boolean isStaff() { return User.MANAGER.equals(role) || User.OWNER.equals(role); }
}
