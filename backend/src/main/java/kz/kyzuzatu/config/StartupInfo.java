package kz.kyzuzatu.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.context.WebServerInitializedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.stereotype.Component;

/** Подсказка в консоли после запуска: какой адрес открывать и отдавать в туннель */
@Component
@ConditionalOnWebApplication
public class StartupInfo {
    private final WebConfig web;

    public StartupInfo(WebConfig web) {
        this.web = web;
    }

    @EventListener
    public void started(WebServerInitializedEvent e) {
        int port = e.getWebServer().getPort();
        System.out.println();
        System.out.println("  Kyz Uzatu API: http://localhost:" + port + "/api/health");
        System.out.println(web.hasFrontend()
                ? "  Сайт:          http://localhost:" + port + "   <- этот адрес отдавайте в туннель"
                : "  Сайт в режиме разработки: http://localhost:5173 (npm run dev)");
        System.out.println();
    }
}
