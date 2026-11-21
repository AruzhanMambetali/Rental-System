package kz.kyzuzatu.config;

import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.env.Environment;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * До запуска Spring проверяет PostgreSQL: если базы kyz_uzatu ещё нет — создаёт её.
 * Так не нужно вручную выполнять CREATE DATABASE.
 */
public class DatabaseCreator implements ApplicationListener<ApplicationEnvironmentPreparedEvent> {

    @Override
    public void onApplicationEvent(ApplicationEnvironmentPreparedEvent event) {
        Environment env = event.getEnvironment();
        String url = env.getProperty("spring.datasource.url", "");
        if (!url.startsWith("jdbc:postgresql://")) return;
        String user = env.getProperty("spring.datasource.username", "");
        String pass = env.getProperty("spring.datasource.password", "");

        int q = url.indexOf('?');
        String base = q < 0 ? url : url.substring(0, q);
        String params = q < 0 ? "" : url.substring(q);
        int slash = base.lastIndexOf('/');
        String db = base.substring(slash + 1);
        if (!db.matches("[A-Za-z0-9_]+")) return;

        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            return;
        }
        try (Connection c = DriverManager.getConnection(url, user, pass)) {
            return; // база есть
        } catch (SQLException e) {
            if (!"3D000".equals(e.getSQLState())) { // 3D000 = база не существует
                System.err.println();
                System.err.println("  Не удалось подключиться к PostgreSQL: " + e.getMessage());
                System.err.println("  Проверьте, что PostgreSQL установлен и запущен, а пароль пользователя postgres");
                System.err.println("  совпадает с spring.datasource.password в backend/src/main/resources/application.properties");
                System.err.println("  (или задайте переменную окружения DB_PASSWORD).");
                System.err.println();
                return;
            }
        }
        try (Connection c = DriverManager.getConnection(base.substring(0, slash + 1) + "postgres" + params, user, pass);
             Statement st = c.createStatement()) {
            st.executeUpdate("CREATE DATABASE \"" + db + "\"");
            System.out.println("  Создана база данных PostgreSQL: " + db);
        } catch (SQLException e) {
            System.err.println("  Не удалось создать базу " + db + ": " + e.getMessage());
        }
    }
}
