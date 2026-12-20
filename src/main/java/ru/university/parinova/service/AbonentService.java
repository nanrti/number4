package ru.university.parinova.service;

import org.springframework.stereotype.Service;
import ru.university.parinova.exception.AbonentNotFoundException;
import ru.university.parinova.model.Abonent;
import ru.university.parinova.repository.AbonentRepository;

import java.util.List;

@Service
public class AbonentService {
    private final AbonentRepository repository;

    public AbonentService(AbonentRepository repository) {
        this.repository = repository;
    }

    public Abonent addAbonent(String surname, String name, List<String> phones) {
        Abonent abonent = new Abonent(surname, name, phones);
        return repository.add(abonent);
    }

    public void deleteAbonent(int id) {
        if (!repository.deleteById(id)) {
            throw new AbonentNotFoundException(id);
        }
    }

    public void editAbonent(int id, String surname, String name, List<String> phones) {
        Abonent abonent = getById(id);
        if (surname != null) abonent.setSurname(surname);
        if (name != null) abonent.setName(name);
        if (phones != null) abonent.setPhones(phones);
        repository.update(abonent);
    }

    public Abonent getById(int id) {
        return repository.findById(id)
                .orElseThrow(() -> new AbonentNotFoundException(id));
    }

    public List<Abonent> getAllSorted() {
        return repository.findAll();
    }

    public List<Abonent> findBySurname(String surname) {
        return repository.findBySurname(surname.trim());
    }

    public List<Abonent> findByPhone(String phone) {
        return repository.findByPhone(phone.trim());
    }
}