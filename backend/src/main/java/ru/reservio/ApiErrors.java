package ru.reservio;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
class ApiErrors {
    @ExceptionHandler(ResponseStatusException.class)
    ProblemDetail rejected(ResponseStatusException ex) {
        return ex.getBody();
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail invalid(MethodArgumentNotValidException ex) {
        var field = ex.getBindingResult().getFieldErrors().getFirst().getField();
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
            field.endsWith("amount") ? "Количество должно быть положительным: до 12 цифр и 6 знаков после запятой"
                                     : "Проверьте поле: " + field);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail conflict() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
            "Название занято или ресурс связан с историей расхода");
    }
}
