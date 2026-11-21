package kz.kyzuzatu.web;

import java.util.Map;

/** Ошибка API с HTTP-кодом. Ответ: {"error": "...", ...extra} */
public class ApiException extends RuntimeException {
    private final int status;
    private final Map<String, Object> extra;

    public ApiException(int status, String message) { this(status, message, Map.of()); }

    public ApiException(int status, String message, Map<String, Object> extra) {
        super(message);
        this.status = status;
        this.extra = extra;
    }

    public int getStatus() { return status; }
    public Map<String, Object> getExtra() { return extra; }

    public static ApiException badRequest(String m) { return new ApiException(400, m); }
    public static ApiException notFound(String m) { return new ApiException(404, m); }
}
