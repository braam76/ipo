package ru.reservio;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

record UsageInput(
    @NotNull(message = "Выберите ресурс") @Positive(message = "Неверный код ресурса") Long id,
    @NotNull(message = "Укажите количество")
    @Pattern(regexp = "[0-9]{1,12}([.][0-9]{1,6})?", message = "Количество: до 12 цифр и 6 знаков после запятой")
    String amount) {}

@Service
class UsageService {
    private final ResourceService resources;

    UsageService(ResourceService resources) {
        this.resources = resources;
    }

    static void checkVersion(Integer supplied, int current) {
        if (supplied == null) {
            throw new ResponseStatusException(BAD_REQUEST, "Не указана версия записи");
        }
        if (supplied != current) {
            throw new ResponseStatusException(CONFLICT, "Запись уже изменена. Обновите данные и повторите ввод");
        }
    }

    Map<Long, BigDecimal> amounts(List<UsageInput> rows, Set<Long> previous, Set<Long> normed) {
        var amounts = new LinkedHashMap<Long, BigDecimal>();
        for (var row : rows) {
            var amount = new BigDecimal(row.amount());
            if (amount.signum() == 0 && !normed.contains(row.id())) {
                throw new ResponseStatusException(BAD_REQUEST, "Ноль допустим только для расхода по норме");
            }
            if (amounts.put(row.id(), amount) != null) {
                throw new ResponseStatusException(BAD_REQUEST, "Ресурс повторяется");
            }
        }
        resources.requireAvailable(amounts.keySet(), previous);
        if (!amounts.keySet().containsAll(normed)) {
            throw new ResponseStatusException(BAD_REQUEST, "Сохраните все позиции шаблона. Для неиспользованных укажите ноль");
        }
        return amounts;
    }
}
