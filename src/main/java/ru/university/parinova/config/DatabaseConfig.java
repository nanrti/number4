package ru.university.parinova.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.sqlite.Function;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

@Configuration
public class DatabaseConfig {

    @Bean
    public DataSource dataSource(@Value("${app.db.url}") String url) {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);   // нужно для ON DELETE CASCADE
        RuSqliteDataSource dataSource = new RuSqliteDataSource(config);
        dataSource.setUrl(url);
        return dataSource;
    }

    static class RuSqliteDataSource extends SQLiteDataSource {
        RuSqliteDataSource(SQLiteConfig config) {
            super(config);
        }

        @Override
        public Connection getConnection() throws SQLException {
            Connection connection = super.getConnection();
            Function.create(connection, "ru_lower", new Function() {
                @Override
                protected void xFunc() throws SQLException {
                    result(value_text(0).toLowerCase());
                }
            });
            return connection;
        }
    }
}