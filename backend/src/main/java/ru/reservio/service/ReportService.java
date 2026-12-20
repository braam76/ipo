package ru.reservio.service;

import ru.reservio.dto.ReportDeviation;
import ru.reservio.dto.ReportPeriod;
import ru.reservio.repository.ReportRepository;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReportService {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private final ReportRepository repository;
    private final CurrentAccount account;

    ReportService(ReportRepository repository, CurrentAccount account) {
        this.repository = repository;
        this.account = account;
    }

    public List<ReportDeviation> preview(ReportPeriod period) {
        return repository.preview(account.enterpriseId(), period);
    }

    public void resources(ReportBook book) {
        var form = book.form("Перечень ресурсов", false, 12, 38, 23, 12, 17);
        heading(form, "01     /     ПРОСТОЙ ОТЧЁТ", "Перечень ресурсов");
        form.dated("Справочник на дату   ·   Включены все позиции", LocalDate.now());
        form.columns("Код", "Наименование", "Вид ресурса", "Ед. изм.", "Состояние");
        repository.resources(account.enterpriseId(), r -> form.row(r.id(), r.name(), r.kind(), r.unit(),
            r.archived() ? "В архиве" : "Активен"));
        form.finish("В справочнике нет ресурсов");
    }

    public void materials(ReportBook book, ReportPeriod period) {
        var form = book.form("Акт расхода", false, 8, 39, 12, 17, 21);
        heading(form, "02     /     СЛОЖНЫЙ ОТЧЁТ", "Акт расхода материалов");
        form.note(periodText(period));
        form.approval("УТВЕРЖДАЮ");
        form.approval("Руководитель  ____________________    /    ___________________________    /");
        form.approval("«____» ________________ 20____ г.");
        form.note("Основание: журнал учёта расхода ресурсов за указанный период.");
        form.columns("№", "Наименование материала", "Ед. изм.", "Визитов\nс расходом", "Фактический\nрасход");
        repository.materials(account.enterpriseId(), period,
            m -> form.row(form.size() + 1, m.name(), m.unit(), m.visits(), m.quantity()));
        form.finish("За период расход материалов не зарегистрирован");
        form.section("Всего наименований материалов: " + form.size());
        form.note("Учтены материалы с положительным расходом, в том числе без нормы. Время работы и использования оборудования не включено.");
        form.signature("Составил", account.fullName());
        form.signature("Проверил", "_____________________________");
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public void deviations(ReportBook book, ReportPeriod period) {
        var form = book.form("Отклонения", true, 30, 11, 17, 18, 18, 17, 17, 18, 19);
        heading(form, "03     /     СЛОЖНЫЙ ОТЧЁТ", "Сводная ведомость отклонений расхода ресурсов");
        form.note(periodText(period) + "   ·   Сравнение по каждому ресурсу отдельно");
        form.columns("Ресурс", "Ед. изм.", "Норма", "Факт при наличии нормы", "Отклонение",
            "Отклонение,\n%", "Факт\nбез нормы", "Весь\nрасход", "Оценка");
        repository.deviations(account.enterpriseId(), period,
            d -> form.row(d.name(), d.unit(), d.norm(), d.actual(), d.delta(),
            ReportBook.rate(d.percent()), d.withoutNorm(), d.total(), assessment(d)));
        form.finish("За период нет записей о расходе ресурсов");
        form.section("Как читать ведомость");
        form.note("Отклонение = факт по строкам с нормой − сумма сохранённых норм. Процент рассчитывается от суммы норм, а не как среднее процентов отдельных визитов.");
        form.note("Весь расход = факт при наличии нормы + факт без нормы. Пустая норма не равна нулю. Подробности и причины превышений — на листе «Визиты».");

        var details = book.form("Визиты", true, 11, 15, 26, 26, 11, 16, 16, 16, 16, 38);
        heading(details, "03     /     ОСНОВАНИЯ", "Расход по визитам");
        details.note(periodText(period));
        details.columns("Визит", "Дата", "Название визита", "Ресурс", "Ед. изм.", "Норма", "Факт",
            "Отклонение", "Отклонение,\n%", "Причина перерасхода / комментарий к визиту");
        repository.details(account.enterpriseId(), period, line -> {
            var delta = ReportDeviation.delta(line.norm(), line.actual());
            details.row(line.visit(), line.date(), line.title(), line.name(), line.unit(), line.norm(),
                line.actual(), delta, ReportBook.rate(ReportDeviation.percent(line.norm(), delta)), line.comment());
        });
        details.finish("За период нет записей о расходе ресурсов");
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public void card(ReportBook book, long id) {
        long company = account.enterpriseId();
        var visit = repository.visit(company, id);
        var form = book.form("Карточка визита", false, 31, 11, 16, 16, 17, 17);
        heading(form, "ПЕЧАТНАЯ ФОРМА     /     ЖУРНАЛ", "Карточка учёта расхода ресурсов");
        form.dated("Визит № " + id + " от", visit.date());
        form.note("Название визита: " + visit.name());
        form.note("Шаблон: " + (visit.template() == null ? "без шаблона" : visit.template()));
        form.columns("Ресурс", "Ед. изм.", "Норма", "Факт", "Отклонение", "Отклонение,\n%");
        repository.card(company, id, line -> {
            var delta = ReportDeviation.delta(line.norm(), line.actual());
            form.row(line.name(), line.unit(), line.norm(), line.actual(), delta,
                ReportBook.rate(ReportDeviation.percent(line.norm(), delta)));
        });
        form.finish("Визит без расхода ресурсов");
        form.section("Причина перерасхода / комментарий к визиту");
        form.note(visit.comment().isBlank() ? "—" : visit.comment());
        form.signature("Ответственное лицо", account.fullName());
    }

    private void heading(ReportBook.Form form, String label, String title) {
        var enterprise = account.enterprise();
        form.heading(label, title);
        form.section(enterprise.getName());
        form.note("Адрес: " + enterprise.getAddress());
        form.note("Составил: " + account.fullName());
    }

    private static String periodText(ReportPeriod period) {
        return "Период: с " + DATE.format(period.from()) + " по " + DATE.format(period.to()) + " включительно";
    }

    private static String assessment(ReportDeviation d) {
        if (d.delta() == null) return "Без нормы";
        return switch (d.delta().signum()) {
            case 1 -> "Превышение";
            case -1 -> "Ниже нормы";
            default -> "В норме";
        };
    }
}
