package ru.reservio.controller;

import ru.reservio.dto.ReportPeriod;
import ru.reservio.dto.ReportDeviation;
import ru.reservio.service.ReportBook;
import ru.reservio.service.ReportService;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@RestController
@RequestMapping("/api")
class ReportController {
    private final ReportService reports;

    @GetMapping("/reports/resources.xlsx")
    public void resources(HttpServletResponse response) throws IOException {
        download(response, "resources", reports::resources);
    }

    @GetMapping("/reports/materials.xlsx")
    public void materials(@RequestParam LocalDate from, @RequestParam LocalDate to,
                          HttpServletResponse response) throws IOException {
        var period = new ReportPeriod(from, to);
        download(response, "materials-" + from + "-" + to, book -> reports.materials(book, period));
    }

    @GetMapping("/reports/deviations.xlsx")
    public void deviations(@RequestParam LocalDate from, @RequestParam LocalDate to,
                           HttpServletResponse response) throws IOException {
        var period = new ReportPeriod(from, to);
        download(response, "deviations-" + from + "-" + to, book -> reports.deviations(book, period));
    }

    @GetMapping("/reports/deviations")
    public List<ReportDeviation> preview(@RequestParam LocalDate from, @RequestParam LocalDate to) {
        return reports.preview(new ReportPeriod(from, to));
    }

    @GetMapping("/visits/{id}/card.xlsx")
    public void card(@PathVariable long id, HttpServletResponse response) throws IOException {
        download(response, "visit-" + id, book -> reports.card(book, id));
    }

    private static void download(HttpServletResponse response, String name,
                                 Consumer<ReportBook> populate) throws IOException {
        try (var book = new ReportBook()) {
            populate.accept(book);
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename=\"reservio-" + name + ".xlsx\"");
            response.setHeader("Cache-Control", "no-store");
            book.write(response.getOutputStream());
        }
    }
}
