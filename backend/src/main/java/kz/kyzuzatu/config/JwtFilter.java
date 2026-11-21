package kz.kyzuzatu.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import kz.kyzuzatu.repo.UserRepository;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

/** Читает заголовок Authorization: Bearer <token> и «входит» пользователем на время запроса */
public class JwtFilter extends OncePerRequestFilter {
    private final JwtService jwt;
    private final UserRepository users;

    public JwtFilter(JwtService jwt, UserRepository users) {
        this.jwt = jwt;
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String header = req.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            Long id = jwt.userId(header.substring(7));
            if (id != null) {
                // роль берём из базы, а не из токена: если владелец сменил роль, она действует сразу
                users.findById(id).ifPresent(u -> {
                    var auth = new UsernamePasswordAuthenticationToken(AuthUser.of(u), null,
                            List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole().toUpperCase(Locale.ROOT))));
                    SecurityContextHolder.getContext().setAuthentication(auth);
                });
            }
        }
        chain.doFilter(req, res);
    }
}
