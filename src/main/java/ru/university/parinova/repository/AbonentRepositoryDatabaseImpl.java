package ru.university.parinova.repository;

import ru.university.parinova.exception.DatabaseException;
import ru.university.parinova.model.Abonent;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

public class AbonentRepositoryDatabaseImpl implements AbonentRepository {
    private final DataSource dataSource;

    public AbonentRepositoryDatabaseImpl(DataSource dataSource) {
        this.dataSource = dataSource;
        createTablesIfNotExist();
    }

    private void createTablesIfNotExist() {
        String abonentTable = "CREATE TABLE IF NOT EXISTS abonent ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "surname TEXT NOT NULL, "
                + "name TEXT NOT NULL)";
        String phoneTable = "CREATE TABLE IF NOT EXISTS phone ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "number TEXT NOT NULL, "
                + "abonent_id INTEGER NOT NULL, "
                + "FOREIGN KEY (abonent_id) REFERENCES abonent(id) ON DELETE CASCADE)";
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(abonentTable);
            statement.execute(phoneTable);
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось создать таблицы: " + e.getMessage(), e);
        }
    }

    @Override
    public Abonent add(Abonent abonent) {
        throw new UnsupportedOperationException("пока не реализовано");
    }

    @Override
    public List<Abonent> findAll() {
        throw new UnsupportedOperationException("пока не реализовано");
    }

    @Override
    public Optional<Abonent> findById(int id) {
        throw new UnsupportedOperationException("пока не реализовано");
    }

    @Override
    public boolean deleteById(int id) {
        throw new UnsupportedOperationException("пока не реализовано");
    }
}