package ru.university.parinova.repository;

import ru.university.parinova.model.Abonent;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AbonentRepositoryInMemoryImpl implements AbonentRepository {
    private final List<Abonent> abonents = new ArrayList<>();
    private int nextId = 1;

    @Override
    public Abonent add(Abonent abonent) {
        abonent.setId(nextId++);
        abonents.add(abonent);
        return abonent;
    }

    @Override
    public void update(Abonent abonent) {
        for (int i = 0; i < abonents.size(); i++) {
            if (abonents.get(i).getId() == abonent.getId()) {
                abonents.set(i, abonent);
                return;
            }
        }
    }

    @Override
    public List<Abonent> findAll() {
        return new ArrayList<>(abonents);
    }

    @Override
    public Optional<Abonent> findById(int id) {
        for (Abonent a : abonents) {
            if (a.getId() == id) {
                return Optional.of(a);
            }
        }
        return Optional.empty();
    }

    @Override
    public boolean deleteById(int id) {
        return abonents.removeIf(a -> a.getId() == id);
    }
}