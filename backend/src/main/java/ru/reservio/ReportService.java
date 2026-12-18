package ru.reservio;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.stereotype.Service;

@Service
class ReportService {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private final ReportRepository repository;

    ReportService(ReportRepository repository) {
        this.repository = repository;
    }

    void write(LocalDate from, LocalDate to, OutputStream output) throws IOException {
        try (var book = new SXSSFWorkbook(100)) {
            var header = heading(book);
            var date = book.createCellStyle();
            date.setDataFormat(book.createDataFormat().getFormat("dd.mm.yyyy hh:mm"));
            String period = DATE.format(from) + " — " + DATE.format(to);
            Sheet details = sheet(book, header, "Ресурсы", period,
                new int[]{23, 14, 26, 34, 17, 13},
                "Дата и время", "№ записи", "Исполнитель", "Ресурс", "Количество", "Ед. изм.");
            Sheet summary = sheet(book, header, "Итоги", period,
                new int[]{34, 26, 18, 14}, "Ресурс", "Вид", "Всего", "Ед. изм.");

            var totals = new LinkedHashMap<ReportResource, BigDecimal>();
            repository.forPeriod(from, to, line -> {
                var resource = line.resource();
                Row row = details.createRow(details.getPhysicalNumberOfRows());
                Cell start = row.createCell(0);
                start.setCellValue(line.start());
                start.setCellStyle(date);
                row.createCell(1).setCellValue(Long.toString(line.visit()));
                row.createCell(2).setCellValue(line.master());
                row.createCell(3).setCellValue(resource.name());
                row.createCell(4).setCellValue(line.amount().doubleValue());
                row.createCell(5).setCellValue(resource.unit());
                totals.merge(resource, line.amount(), BigDecimal::add);
            });
            totals.forEach((resource, sum) -> {
                Row row = summary.createRow(summary.getPhysicalNumberOfRows());
                row.createCell(0).setCellValue(resource.name());
                row.createCell(1).setCellValue(resource.kind());
                row.createCell(2).setCellValue(sum.doubleValue());
                row.createCell(3).setCellValue(resource.unit());
            });
            for (Sheet sheet : book) {
                if (totals.isEmpty()) {
                    sheet.createRow(2).createCell(0).setCellValue("За период расход не зарегистрирован");
                } else {
                    sheet.setAutoFilter(new CellRangeAddress(1, sheet.getLastRowNum(),
                        0, sheet == details ? 5 : 3));
                }
            }
            book.write(output);
        }
    }

    private static Sheet sheet(Workbook book, CellStyle header, String name, String period,
                               int[] widths, String... columns) {
        Sheet sheet = book.createSheet(name);
        sheet.setFitToPage(true);
        sheet.getPrintSetup().setLandscape(true);
        sheet.getPrintSetup().setFitWidth((short) 1);
        sheet.getPrintSetup().setFitHeight((short) 0);
        sheet.createFreezePane(0, 2);
        Row title = sheet.createRow(0);
        title.setHeightInPoints(28);
        title.createCell(0).setCellValue("Reservio   /   " + name + "   ·   " + period);
        title.getCell(0).setCellStyle(header);
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, columns.length - 1));
        Row labels = sheet.createRow(1);
        labels.setHeightInPoints(23);
        for (int i = 0; i < columns.length; i++) {
            sheet.setColumnWidth(i, widths[i] * 256);
            Cell cell = labels.createCell(i);
            cell.setCellValue(columns[i]);
            cell.setCellStyle(header);
        }
        return sheet;
    }

    private static CellStyle heading(Workbook book) {
        Font font = book.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        CellStyle style = book.createCellStyle();
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.TEAL.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }
}
