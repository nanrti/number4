package ru.university.parinova.Controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import ru.university.parinova.exception.AbonentNotFoundException;
import ru.university.parinova.exception.BusinessException;
import ru.university.parinova.exception.DatabaseException;
import ru.university.parinova.model.Abonent;
import ru.university.parinova.service.AbonentService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/abonents")
public class AbonentRestController {
    private final AbonentService service;

    public AbonentRestController(AbonentService service) {
        this.service = service;
    }

    public record AbonentRequest(String surname, String name, List<String> phones) {}

    public record ErrorDto(String error) {}
    @GetMapping
    public List<Abonent> getAll(@RequestParam(name = "surname", required = false) String surname,
                                @RequestParam(name = "phone", required = false) String phone) {
        if (surname != null && !surname.isBlank()) {
            return service.findBySurname(surname);
        }
        if (phone != null && !phone.isBlank()) {
            return service.findByPhone(phone);
        }
        return service.getAllSorted();
    }

    @GetMapping("/{id}")
    public Abonent getOne(@PathVariable("id") int id) {
        return service.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Abonent create(@RequestBody AbonentRequest request) {
        return service.addAbonent(request.surname(), request.name(), request.phones());
    }

    @PutMapping("/{id}")
    public Abonent update(@PathVariable("id") int id, @RequestBody AbonentRequest request) {
        service.editAbonent(id, request.surname(), request.name(), request.phones());
        return service.getById(id);
    }

    @DeleteMapping("/{id}")
    public Map<String, String> delete(@PathVariable("id") int id) {
        service.deleteAbonent(id);
        return Map.of("message", "Абонент удалён");
    }

    @ExceptionHandler(AbonentNotFoundException.class)
    public ResponseEntity<ErrorDto> notFound(AbonentNotFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorDto(e.getMessage()));
    }
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorDto> badRequest(BusinessException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorDto(e.getMessage()));
    }
    @ExceptionHandler(DatabaseException.class)
    public ResponseEntity<ErrorDto> database(DatabaseException e) {
        e.printStackTrace();
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorDto("Ошибка при работе с базой данных"));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ErrorDto> invalidRequest(Exception e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorDto("Некорректный запрос"));
    }
}