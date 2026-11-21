package kz.kyzuzatu;

import kz.kyzuzatu.config.DatabaseCreator;
import kz.kyzuzatu.service.Cli;
import org.springframework.boot.Banner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.Map;

/**
 * Kyz Uzatu — система аренды и продажи платьев.
 * Запуск сайта: без аргументов. Команды: user ..., reset (см. service/Cli.java).
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@EnableScheduling
public class KyzUzatuApplication {

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(KyzUzatuApplication.class);
        app.addListeners(new DatabaseCreator());
        boolean cli = args.length > 0 && Cli.COMMANDS.contains(args[0]);
        if (cli) {
            app.setWebApplicationType(WebApplicationType.NONE);
            app.setBannerMode(Banner.Mode.OFF);
            app.setDefaultProperties(Map.of("logging.level.root", "WARN"));
        }
        ConfigurableApplicationContext ctx = app.run(args);
        if (cli) System.exit(SpringApplication.exit(ctx));
    }
}
