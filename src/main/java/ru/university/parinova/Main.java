package ru.university.parinova;

import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;
import ru.university.parinova.Controller.Consol;
import ru.university.parinova.repository.AbonentRepository;
import ru.university.parinova.repository.AbonentRepositoryDatabaseImpl;
import ru.university.parinova.service.AbonentService;

import javax.sql.DataSource;

public class Main {
    public static void main(String[] args) {
        DataSource dataSource = createDataSource();
        AbonentRepository repository = new AbonentRepositoryDatabaseImpl(dataSource);
        AbonentService service = new AbonentService(repository);
        Consol consol = new Consol(service);
        consol.start();
    }

    public static DataSource createDataSource() {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        SQLiteDataSource dataSource = new SQLiteDataSource(config);
        dataSource.setUrl("jdbc:sqlite:phonebook.db");
        return dataSource;
    }
}