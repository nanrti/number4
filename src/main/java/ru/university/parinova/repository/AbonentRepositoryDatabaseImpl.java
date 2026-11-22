package ru.university.parinova.repository;

import ru.university.parinova.exception.DatabaseException;
import ru.university.parinova.model.Abonent;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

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
        String sql = "INSERT INTO abonent (surname, name) VALUES (?, ?)";
        try (Connection connection = dataSource.getConnection()) {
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
        try (Connection connection = dataSource.getConnection()) {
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
    public List<Abonent> findAll() {
        try (Connection connection = dataSource.getConnection()) {
            Map<Integer, List<String>> phonesByAbonent = loadAllPhones(connection);
            List<Abonent> result = new ArrayList<>();
            try (Statement statement = connection.createStatement();
                 ResultSet rs = statement.executeQuery("SELECT id, surname, name FROM abonent")) {
                while (rs.next()) {
                    int id = rs.getInt("id");
                    List<String> phones = phonesByAbonent.getOrDefault(id, new ArrayList<>());
                    result.add(buildAbonent(id, rs.getString("surname"), rs.getString("name"), phones));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось прочитать абонентов: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Abonent> findById(int id) {
        String sql = "SELECT id, surname, name FROM abonent WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                List<String> phones = loadPhones(connection, id);
                return Optional.of(buildAbonent(id, rs.getString("surname"), rs.getString("name"), phones));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось найти абонента: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean deleteById(int id) {
        String sql = "DELETE FROM abonent WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось удалить абонента: " + e.getMessage(), e);
        }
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

    private List<String> loadPhones(Connection connection, int abonentId) throws SQLException {
        String sql = "SELECT number FROM phone WHERE abonent_id = ? ORDER BY id";
        List<String> phones = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, abonentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    phones.add(rs.getString("number"));
                }
            }
        }
        return phones;
    }

    private Map<Integer, List<String>> loadAllPhones(Connection connection) throws SQLException {
        Map<Integer, List<String>> map = new HashMap<>();
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT abonent_id, number FROM phone ORDER BY id")) {
            while (rs.next()) {
                map.computeIfAbsent(rs.getInt("abonent_id"), k -> new ArrayList<>())
                        .add(rs.getString("number"));
            }
        }
        return map;
    }

    private Abonent buildAbonent(int id, String surname, String name, List<String> phones) {
        Abonent abonent = new Abonent(surname, name, phones);
        abonent.setId(id);
        return abonent;
    }
}