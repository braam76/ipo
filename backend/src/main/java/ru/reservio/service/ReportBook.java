package ru.reservio.service;

import java.io.Closeable;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HexFormat;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFFont;

/** A bounded row window and a workbook-wide style palette keep exports independent of row count. */
public final class ReportBook implements Closeable {
    private static final String NAVY = "1B3448", GREEN = "166259", SLATE = "41596B", WHITE = "FFFFFF";
    private final SXSSFWorkbook workbook = new SXSSFWorkbook(100);
    private final XSSFFont normal = font(10, false, NAVY);
    private final XSSFFont bold = font(10, true, NAVY);
    private final XSSFFont light = font(10, true, WHITE);
    private final CellStyle brand = style(light, GREEN, HorizontalAlignment.LEFT);
    private final CellStyle title = style(font(16, true, WHITE), NAVY, HorizontalAlignment.LEFT);
    private final CellStyle section = style(bold, "DBEFE9", HorizontalAlignment.LEFT);
    private final CellStyle note = style(font(10, false, SLATE), "EBF1F4", HorizontalAlignment.LEFT);
    private final CellStyle approval = style(bold, WHITE, HorizontalAlignment.RIGHT);
    private final CellStyle sign = style(normal, WHITE, HorizontalAlignment.LEFT);
    private final CellStyle caption = style(font(9, false, SLATE), WHITE, HorizontalAlignment.LEFT);
    private final CellStyle heading = style(bold, "D6E3EA", HorizontalAlignment.CENTER);
    private final CellStyle over = style(font(10, true, "9C3318"), "FDECE3", HorizontalAlignment.CENTER);
    private final CellStyle[][] body = new CellStyle[2][Format.values().length];

    private enum Format {
        TEXT(null), INTEGER("0"), QUANTITY("0.######"), DATE("dd.mm.yyyy"), PERCENT("+0.00%;-0.00%;0.00%");
        final String pattern;
        Format(String pattern) { this.pattern = pattern; }
    }

    private record Rate(BigDecimal fraction) {}

    static Rate rate(BigDecimal percent) {
        return percent == null ? null : new Rate(percent.movePointLeft(2));
    }

    public ReportBook() {
        workbook.setCompressTempFiles(true);
        var formats = workbook.createDataFormat();
        for (int stripe = 0; stripe < body.length; stripe++) {
            for (var format : Format.values()) {
                var alignment = switch (format) {
                    case TEXT -> HorizontalAlignment.LEFT;
                    case DATE -> HorizontalAlignment.CENTER;
                    default -> HorizontalAlignment.RIGHT;
                };
                var style = style(normal, stripe == 0 ? WHITE : "F5F8F9", alignment);
                style.setBorderBottom(BorderStyle.THIN);
                style.setBottomBorderColor(color("D8E3E7"));
                if (format.pattern != null) {
                    style.setDataFormat(formats.getFormat(format.pattern));
                    style.setWrapText(false);
                    style.setShrinkToFit(true);
                }
                body[stripe][format.ordinal()] = style;
            }
        }
    }

    Form form(String name, boolean landscape, int... widths) {
        return new Form(workbook.createSheet(name), landscape, widths);
    }

    public void write(OutputStream output) throws IOException {
        workbook.write(output);
    }

    @Override
    public void close() throws IOException {
        workbook.close();
    }

    private static XSSFColor color(String rgb) {
        return new XSSFColor(HexFormat.of().parseHex(rgb), null);
    }

    private XSSFFont font(int size, boolean bold, String rgb) {
        var font = (XSSFFont) workbook.createFont();
        font.setFontName("Calibri");
        font.setFontHeightInPoints((short) size);
        font.setBold(bold);
        font.setColor(color(rgb));
        return font;
    }

    private XSSFCellStyle style(XSSFFont font, String background, HorizontalAlignment align) {
        var style = (XSSFCellStyle) workbook.createCellStyle();
        style.setFont(font);
        style.setFillForegroundColor(color(background));
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setAlignment(align);
        if (align != HorizontalAlignment.CENTER) style.setIndention((short) 1);
        style.setWrapText(true);
        return style;
    }

    final class Form {
        private final Sheet sheet;
        private final int[] widths;
        private final int width;
        private final int last;
        private int next;
        private int count;

        private Form(Sheet sheet, boolean landscape, int[] widths) {
            this.sheet = sheet;
            this.widths = widths;
            width = Arrays.stream(widths).sum();
            last = widths.length - 1;
            for (int i = 0; i <= last; i++) sheet.setColumnWidth(i, widths[i] * 256);
            sheet.setDisplayGridlines(false);
            sheet.setHorizontallyCenter(true);
            sheet.setFitToPage(true);
            sheet.setMargin(PageMargin.LEFT, 0.35);
            sheet.setMargin(PageMargin.RIGHT, 0.35);
            sheet.setMargin(PageMargin.TOP, 0.5);
            sheet.setMargin(PageMargin.BOTTOM, 0.6);
            var print = sheet.getPrintSetup();
            print.setPaperSize(PrintSetup.A4_PAPERSIZE);
            print.setLandscape(landscape);
            print.setFitWidth((short) 1);
            print.setFitHeight((short) 0);
            sheet.getFooter().setLeft("Reservio   /   " + sheet.getSheetName());
            sheet.getFooter().setRight("Страница &P из &N");
        }

        void heading(String label, String name) {
            band("RESERVIO     /     " + label, brand, 23);
            band(name, title, 36);
        }

        void section(String text) { band(text, section, 24); }
        void note(String text) { band(text, note, 21); }
        void approval(String text) { band(text, approval, 24); }

        void signature(String role, String signer) {
            band(role + "        ____________________        /   " + signer + "   /", sign, 36);
            band("                                      (подпись)                                    (расшифровка подписи)", caption, 18);
        }

        void dated(String label, LocalDate date) {
            Row row = sheet.createRow(next++);
            row.setHeightInPoints(24);
            merge(row, last - 1, label, section);
            put(row.createCell(last), date);
        }

        void columns(String... labels) {
            int header = next;
            Row row = sheet.createRow(next++);
            row.setHeightInPoints(40);
            for (int i = 0; i <= last; i++) {
                var cell = row.createCell(i);
                cell.setCellValue(labels[i]);
                cell.setCellStyle(heading);
            }
            sheet.createFreezePane(0, next);
            sheet.setRepeatingRows(new CellRangeAddress(header, header, -1, -1));
        }

        void row(Object... values) {
            Row row = sheet.createRow(next++);
            int lines = 1;
            for (int i = 0; i <= last; i++) {
                Object value = values[i];
                put(row.createCell(i), value);
                if (value instanceof String text) lines = Math.max(lines, lines(text, widths[i]));
            }
            row.setHeightInPoints(Math.min(409, 10 + 15 * lines));
            count++;
        }

        int size() { return count; }

        void finish(String empty) {
            if (count == 0) note(empty);
            else sheet.setAutoFilter(new CellRangeAddress(next - count - 1, next - 1, 0, last));
        }

        private void put(Cell cell, Object value) {
            Format format = Format.TEXT;
            if (value instanceof Rate rate) {
                cell.setCellValue(rate.fraction().doubleValue());
                format = Format.PERCENT;
            } else if (value instanceof Number number) {
                cell.setCellValue(number.doubleValue());
                format = number instanceof BigDecimal d && d.stripTrailingZeros().scale() > 0
                    ? Format.QUANTITY : Format.INTEGER;
            } else if (value instanceof LocalDate date) {
                if (date.getYear() < 1900) {
                    // Excel's serial calendar cannot represent dates before its epoch.
                    cell.setCellValue(date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")));
                } else {
                    cell.setCellValue(date);
                    format = Format.DATE;
                }
            } else if (value instanceof String text) {
                cell.setCellValue(text);
            }
            cell.setCellStyle("Превышение".equals(value) ? over : body[count % 2][format.ordinal()]);
        }

        private void band(String text, CellStyle style, int height) {
            Row row = sheet.createRow(next++);
            row.setHeightInPoints(Math.min(409, height + 15 * (lines(text, width) - 1)));
            merge(row, last, text, style);
        }

        private void merge(Row row, int end, String text, CellStyle style) {
            Cell cell = row.createCell(0);
            cell.setCellValue(text);
            cell.setCellStyle(style);
            sheet.addMergedRegion(new CellRangeAddress(row.getRowNum(), row.getRowNum(), 0, end));
        }

        private static int lines(String text, int width) {
            int capacity = Math.max(1, (width - 3) * 4 / 5);
            int lines = 1, run = 0;
            for (int i = 0; i < text.length(); i++) {
                if (text.charAt(i) == '\n') {
                    lines++;
                    run = 0;
                } else if (++run > capacity) {
                    lines++;
                    run = 1;
                }
            }
            return lines;
        }
    }
}
