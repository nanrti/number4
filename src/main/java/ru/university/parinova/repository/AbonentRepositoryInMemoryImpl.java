package ru.university.parinova.repository;

import ru.university.parinova.model.Abonent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class AbonentRepositoryInMemoryImpl implements AbonentRepository {
    private final List<Abonent> abonents = new ArrayList<>();
    private int nextId = 1;

    private static final Comparator<Abonent> COMPARATOR = (a, b) -> {
        int result = a.getSurname().compareToIgnoreCase(b.getSurname());
        if (result != 0) return result;

        result = a.getName().compareToIgnoreCase(b.getName());
        if (result != 0) return result;

        List<String> p1 = new ArrayList<>(a.getPhones());
        List<String> p2 = new ArrayList<>(b.getPhones());
        p1.sort(String::compareTo);
        p2.sort(String::compareTo);

        int size = Math.min(p1.size(), p2.size());
        for (int i = 0; i < size; i++) {
            result = p1.get(i).compareTo(p2.get(i));
            if (result != 0) return result;
        }
        return Integer.compare(p1.size(), p2.size());
    };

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
        List<Abonent> result = new ArrayList<>(abonents);
        result.sort(COMPARATOR);
        return result;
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

    @Override
    public List<Abonent> findBySurname(String surname) {
        String query = surname.toLowerCase();
        return findAll().stream()
                .filter(a -> a.getSurname().toLowerCase().contains(query))
                .toList();
    }

    @Override
    public List<Abonent> findByPhone(String phone) {
        return findAll().stream()
                .filter(a -> a.getPhones().stream().anyMatch(p -> p.contains(phone)))
                .toList();
    }
}