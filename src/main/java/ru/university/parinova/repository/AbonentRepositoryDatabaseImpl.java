package ru.university.parinova.repository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import org.sqlite.Function;
import ru.university.parinova.exception.DatabaseException;
import ru.university.parinova.model.Abonent;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class AbonentRepositoryDatabaseImpl implements AbonentRepository {
    private final String url;

    public AbonentRepositoryDatabaseImpl(@Value("${app.db.url}") String url) {
        this.url = url;
        createTablesIfNotExist();
    }

    private Connection openConnection() throws SQLException {
        Connection connection = DriverManager.getConnection(url);
        try {
            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
            }
            Function.create(connection, "ru_lower", new Function() {
                @Override
                protected void xFunc() throws SQLException {
                    result(value_text(0).toLowerCase());
                }
            });
            return connection;
        } catch (SQLException e) {
            connection.close();
            throw e;
        }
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
        try (Connection connection = openConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(abonentTable);
            statement.execute(phoneTable);
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось создать таблицы: " + e.getMessage(), e);
        }
    }

    @Override
    public Abonent add(Abonent abonent) {
        String sql = "INSERT INTO abonent (surname, name) VALUES (?, ?)";
        try (Connection connection = openConnection()) {
            try {
                connection.setAutoCommit(false);
                try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, abonent.getSurname());
                    ps.setString(2, abonent.getName());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            abonent.setId(keys.getInt(1));
                        }
                    }
                }
                insertPhones(connection, abonent.getId(), abonent.getPhones());
                connection.commit();
                return abonent;
            } catch (SQLException e) {
                rollbackQuietly(connection);
                throw e;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось добавить абонента: " + e.getMessage(), e);
        }
    }

    @Override
    public void update(Abonent abonent) {
        String sql = "UPDATE abonent SET surname = ?, name = ? WHERE id = ?";
        try (Connection connection = openConnection()) {
            try {
                connection.setAutoCommit(false);
                try (PreparedStatement ps = connection.prepareStatement(sql)) {
                    ps.setString(1, abonent.getSurname());
                    ps.setString(2, abonent.getName());
                    ps.setInt(3, abonent.getId());
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = connection.prepareStatement("DELETE FROM phone WHERE abonent_id = ?")) {
                    ps.setInt(1, abonent.getId());
                    ps.executeUpdate();
                }
                insertPhones(connection, abonent.getId(), abonent.getPhones());
                connection.commit();
            } catch (SQLException e) {
                rollbackQuietly(connection);
                throw e;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось обновить абонента: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean deleteById(int id) {
        String sql = "DELETE FROM abonent WHERE id = ?";
        try (Connection connection = openConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось удалить абонента: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Abonent> findAll() {
        return select("", null);
    }

    @Override
    public Optional<Abonent> findById(int id) {
        return select("WHERE a.id = ? ", id).stream().findFirst();
    }

    @Override
    public List<Abonent> findBySurname(String surname) {
        return select("WHERE instr(ru_lower(a.surname), ru_lower(?)) > 0 ", surname);
    }

    @Override
    public List<Abonent> findByPhone(String phone) {
        return select("WHERE EXISTS (SELECT 1 FROM phone f "
                + "WHERE f.abonent_id = a.id AND instr(f.number, ?) > 0) ", phone);
    }

    private List<Abonent> select(String where, Object param) {
        String sql = "SELECT a.id, a.surname, a.name, p.number "
                + "FROM abonent a JOIN phone p ON p.abonent_id = a.id "
                + where
                + "ORDER BY ru_lower(a.surname), ru_lower(a.name), "
                + "(SELECT MIN(number) FROM phone WHERE abonent_id = a.id), a.id, p.id";
        try (Connection connection = openConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            if (param != null) {
                ps.setObject(1, param);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return readAbonents(rs);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось прочитать абонентов: " + e.getMessage(), e);
        }
    }

    private List<Abonent> readAbonents(ResultSet rs) throws SQLException {
        Map<Integer, Abonent> abonents = new LinkedHashMap<>();
        while (rs.next()) {
            int id = rs.getInt("id");
            String number = rs.getString("number");
            Abonent abonent = abonents.get(id);
            if (abonent == null) {
                abonent = new Abonent(rs.getString("surname"), rs.getString("name"), List.of(number));
                abonent.setId(id);
                abonents.put(id, abonent);
            } else {
                List<String> phones = abonent.getPhones();
                phones.add(number);
                abonent.setPhones(phones);
            }
        }
        return new ArrayList<>(abonents.values());
    }

    private void insertPhones(Connection connection, int abonentId, List<String> phones) throws SQLException {
        String sql = "INSERT INTO phone (number, abonent_id) VALUES (?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            for (String phone : phones) {
                ps.setString(1, phone);
                ps.setInt(2, abonentId);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private void rollbackQuietly(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException ignored) {
        }
    }
}