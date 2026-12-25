package ru.reservio.dto;

import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public record ReportPeriod(LocalDate from, LocalDate to) {
    public ReportPeriod {
        if (from.isAfter(to) || from.getYear() < 1 || to.getYear() > 9999) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Проверьте границы периода");
        }
    }
}
