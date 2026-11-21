package kz.kyzuzatu.service;

import kz.kyzuzatu.web.ApiException;
import kz.kyzuzatu.web.Req;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Фото платьев. Фронтенд присылает новые фото как data URL (base64),
 * сервер сохраняет их файлами в backend/uploads, а в БД хранит путь /uploads/<файл>.
 */
@Component
public class PhotoStorage {
    public record Saved(String src, String tone) {}

    private static final Pattern DATA_URL = Pattern.compile("^data:(image/(?:jpeg|png|webp));base64,([A-Za-z0-9+/=]+)$");
    private static final Pattern EXISTING = Pattern.compile("^/(img|uploads)/[\\w.\\-]+$");
    private static final Pattern TONE = Pattern.compile("^(#[0-9a-fA-F]{3,8}|rgb\\(\\d{1,3},\\d{1,3},\\d{1,3}\\))$");
    private static final Map<String, String> EXT = Map.of("image/jpeg", "jpg", "image/png", "png", "image/webp", "webp");
    private static final int MAX_BYTES = 8 * 1024 * 1024;

    private final Path dir;

    public PhotoStorage(@Value("${app.uploads-dir}") String uploadsDir) {
        this.dir = Path.of(uploadsDir).toAbsolutePath().normalize();
    }

    public static String tone(String v, String fallback) {
        return v != null && TONE.matcher(v).matches() ? v : fallback;
    }

    public List<Saved> prepare(List<Req.PhotoIn> list) {
        List<Saved> out = new ArrayList<>();
        if (list == null) return out;
        if (list.size() > 12) throw ApiException.badRequest("Можно загрузить до 12 фото");
        for (Req.PhotoIn p : list) {
            String src = p == null || p.src() == null ? "" : p.src();
            String saved;
            if (src.startsWith("data:")) saved = save(src);
            else if (EXISTING.matcher(src).matches()) saved = src; // уже загруженное фото
            else throw ApiException.badRequest("Некорректное фото");
            out.add(new Saved(saved, tone(p.tone(), "#F1E4EE")));
        }
        return out;
    }

    private String save(String dataUrl) {
        Matcher m = DATA_URL.matcher(dataUrl);
        if (!m.matches()) throw ApiException.badRequest("Фото должно быть JPEG, PNG или WebP");
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(m.group(2));
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("Некорректное фото");
        }
        if (bytes.length > MAX_BYTES) throw new ApiException(413, "Фото слишком большое (максимум 8 МБ)");
        String name = UUID.randomUUID() + "." + EXT.get(m.group(1));
        try {
            Files.createDirectories(dir);
            Files.write(dir.resolve(name), bytes);
        } catch (IOException e) {
            throw new ApiException(500, "Не удалось сохранить фото");
        }
        return "/uploads/" + name;
    }

    /** Удалить файлы, которые больше не используются (ошибки игнорируем) */
    public void remove(Collection<String> srcs) {
        for (String s : srcs) {
            if (!s.startsWith("/uploads/")) continue;
            try {
                Files.deleteIfExists(dir.resolve(Path.of(s).getFileName().toString()));
            } catch (IOException | RuntimeException ignored) {
            }
        }
    }
}
