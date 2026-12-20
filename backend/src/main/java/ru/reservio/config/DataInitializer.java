package ru.reservio.config;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.reservio.entity.*;

/** Контрольный пример курсовой. Все организации, пароли и нормы учебные. */
@Component
class DataInitializer implements ApplicationRunner {
    private final EntityManager em;
    private final PasswordEncoder passwords;

    DataInitializer(EntityManager em, PasswordEncoder passwords) {
        this.em = em;
        this.passwords = passwords;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        // Нельзя восстанавливать удалённые пользователем визиты и ресурсы при перезапуске.
        if (!em.createQuery("select e.id from Enterprise e", Long.class).setMaxResults(1).getResultList().isEmpty()) {
            return;
        }
        barberShop();
        clinic();
    }

    private void barberShop() {
        var shop = new Enterprise("Барбершоп «Контур»", "Донецк, ул. Садовая, 12");
        em.persist(shop);
        em.persist(new Account(shop, "barber", passwords.encode("Barber-2026!"), "Илья Серов"));

        var shampoo = resource(shop, "Шампунь", "Материал", "мл");
        var paste = resource(shop, "Паста для укладки", "Материал", "г");
        var oil = resource(shop, "Масло для бороды", "Материал", "мл");
        var trimmer = resource(shop, "Триммер", "Оборудование", "мин");
        var time = resource(shop, "Время мастера", "Рабочее время", "мин");
        var towel = resource(shop, "Одноразовое полотенце", "Материал", "шт.");

        var cut = template(shop, "Стрижка", amount(shampoo, "15"), amount(time, "40"));
        var styling = template(shop, "Укладка", amount(paste, "3"), amount(time, "20"));
        var beard = template(shop, "Оформление бороды", amount(oil, "2"), amount(trimmer, "15"));
        var wash = template(shop, "Мытьё головы", amount(shampoo, "10"), amount(towel, "1"));
        template(shop, "Стрижка машинкой", amount(trimmer, "20"), amount(time, "25"));

        visit(shop, 16, "Стрижка", cut, "Потребовалось повторное мытьё головы.",
            amount(shampoo, "20"), amount(time, "35"));
        visit(shop, 16, "Укладка", styling, "", amount(paste, "2.5"), amount(time, "20"));
        visit(shop, 17, "Оформление бороды", beard, "На выравнивание контура ушло ещё 3 мин.",
            amount(oil, "0"), amount(trimmer, "18"));
        visit(shop, 18, "Мытьё головы", wash, "", amount(shampoo, "8"), amount(towel, "1"));
        visit(shop, 18, "Дополнительное мытьё", null, "", amount(shampoo, "4"));
        visit(shop, 18, "Уход после бритья", null, "", amount(oil, "1.5"));
    }

    private void clinic() {
        var clinic = new Enterprise("Клиника «Линия здоровья»", "Донецк, пр. Мира, 24");
        em.persist(clinic);
        em.persist(new Account(clinic, "clinic", passwords.encode("Clinic-2026!"), "Анна Орлова"));

        var gloves = resource(clinic, "Перчатки", "Материал", "пары");
        var antiseptic = resource(clinic, "Антисептик", "Материал", "мл");
        var wipes = resource(clinic, "Салфетки", "Материал", "шт.");
        var machine = resource(clinic, "Аппарат УЗИ", "Оборудование", "мин");
        var time = resource(clinic, "Время врача", "Рабочее время", "мин");
        var towel = resource(clinic, "Одноразовое полотенце", "Материал", "шт.");

        var first = template(clinic, "Первичный приём", amount(gloves, "1"), amount(time, "30"));
        var followUp = template(clinic, "Повторная консультация", amount(time, "15"));
        var scan = template(clinic, "УЗИ", amount(machine, "20"), amount(towel, "1"));
        var dressing = template(clinic, "Перевязка", amount(gloves, "1"), amount(wipes, "3"));
        var exam = template(clinic, "Профосмотр", amount(antiseptic, "4"), amount(time, "25"));

        visit(clinic, 16, "Первичный приём", first, "", amount(gloves, "1"), amount(time, "30"));
        visit(clinic, 16, "Консультация", followUp, "Дополнительно обсудили результаты обследования.",
            amount(time, "20"));
        visit(clinic, 17, "Ультразвуковое исследование", scan, "", amount(machine, "18"), amount(towel, "1"));
        visit(clinic, 17, "Перевязка", dressing, "Использовали две дополнительные салфетки.",
            amount(gloves, "1"), amount(wipes, "5"));
        visit(clinic, 18, "Профосмотр", exam, "", amount(antiseptic, "3.5"), amount(time, "20"));
        visit(clinic, 18, "Осмотр без шаблона", null, "", amount(gloves, "1"));
    }

    private Resource resource(Enterprise enterprise, String name, String kind, String unit) {
        var resource = new Resource(enterprise);
        resource.update(name, kind, unit, false);
        em.persist(resource);
        return resource;
    }

    private record Amount(Resource resource, BigDecimal quantity) {}

    private static Amount amount(Resource resource, String quantity) {
        return new Amount(resource, new BigDecimal(quantity));
    }

    private Template template(Enterprise enterprise, String name, Amount... norms) {
        var template = new Template(enterprise);
        template.update(name, false);
        for (var item : norms) {
            template.getNorms().add(new ResourceNorm(template, item.resource(), item.quantity()));
        }
        em.persist(template);
        return template;
    }

    private void visit(Enterprise enterprise, int day, String name, Template template, String comment, Amount... actuals) {
        var visit = new Visit(enterprise, template);
        visit.update(name, LocalDate.of(2026, 12, day), comment);
        for (var item : actuals) {
            var norm = template == null ? null : template.getNorms().stream()
                .filter(row -> row.getResourceId() == item.resource().getId())
                .findFirst().orElseThrow().getQuantity();
            visit.getUsages().add(new ResourceUsage(visit, item.resource(), norm, item.quantity()));
        }
        em.persist(visit);
    }
}
