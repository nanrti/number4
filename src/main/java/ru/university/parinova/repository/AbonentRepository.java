package ru.university.parinova.repository;

import ru.university.parinova.model.Abonent;

import java.util.List;
import java.util.Optional;

public interface AbonentRepository {

    Abonent add(Abonent abonent);

    void update(Abonent abonent);

    List<Abonent> findAll();

    Optional<Abonent> findById(int id);

    boolean deleteById(int id);

    List<Abonent> findBySurname(String surname);

    List<Abonent> findByPhone(String phone);
}