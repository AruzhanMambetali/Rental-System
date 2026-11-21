package kz.kyzuzatu.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Сервер сам отдаёт загруженные фото (/uploads) и собранный сайт (папка dist).
 * Поэтому в режиме npm start всё работает на одном порту — нужен один туннель.
 */
@Configuration
@ConditionalOnWebApplication
public class WebConfig implements WebMvcConfigurer {
    private final Path frontendDir;
    private final Path uploadsDir;

    public WebConfig(@Value("${app.frontend-dir}") String frontendDir, @Value("${app.uploads-dir}") String uploadsDir) throws IOException {
        this.frontendDir = Path.of(frontendDir).toAbsolutePath().normalize();
        this.uploadsDir = Path.of(uploadsDir).toAbsolutePath().normalize();
        Files.createDirectories(this.uploadsDir);
    }

    public boolean hasFrontend() { return Files.exists(frontendDir.resolve("index.html")); }

    private static String location(Path dir) {
        String uri = dir.toUri().toString();
        return uri.endsWith("/") ? uri : uri + "/";
    }

    /** Главная страница "/" — отдаём index.html собранного сайта */
    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/").setViewName("forward:/index.html");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(location(uploadsDir))
                .setCachePeriod(30 * 24 * 3600);

        // Сайт: файл, если он есть, иначе index.html (маршруты React: /catalog/1, /scan/KU-001 ...)
        registry.addResourceHandler("/**")
                .addResourceLocations(location(frontendDir))
                .resourceChain(false)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String path, Resource location) throws IOException {
                        Resource file = location.createRelative(path);
                        if (file.exists() && file.isReadable()) return file;
                        if (path.startsWith("api/") || path.startsWith("uploads/") || path.contains(".")) return null;
                        Resource index = location.createRelative("index.html");
                        return index.exists() ? index : null;
                    }
                });
    }
}
