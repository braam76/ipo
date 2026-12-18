package ru.reservio;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/reports")
class ReportController {
    private final ReportService reports;

    ReportController(ReportService reports) {
        this.reports = reports;
    }

    @GetMapping("/usage.xlsx")
    public void download(@RequestParam LocalDate from, @RequestParam LocalDate to,
                         HttpServletResponse response) throws IOException {
        if (from.isAfter(to) || from.getYear() < 1 || to.getYear() > 9999) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Проверьте границы периода");
        }
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition",
            "attachment; filename=\"reservio-" + from + "-" + to + ".xlsx\"");
        response.setHeader("Cache-Control", "no-store");
        reports.write(from, to, response.getOutputStream());
    }
}
