package ru.reservio.service;

import ru.reservio.dto.UsageInput;
import ru.reservio.entity.Resource;
import java.math.BigDecimal;
import java.util.*;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Service
class UsageService {
    private final ResourceService resources;

    static void checkVersion(Integer supplied, int current) {
        if (supplied == null) {
            throw new ResponseStatusException(BAD_REQUEST, "Не указана версия записи");
        }
        if (supplied != current) {
            throw new ResponseStatusException(CONFLICT, "Запись уже изменена. Обновите данные и повторите ввод");
        }
    }

    record Amount(Resource resource, BigDecimal quantity) {}

    Map<Long, Amount> amounts(List<UsageInput> rows, Set<Long> previous, Set<Long> normed) {
        var amounts = new HashMap<Long, BigDecimal>();
        for (var row : rows) {
            var amount = new BigDecimal(row.amount());
            if (amount.signum() == 0 && !normed.contains(row.id())) {
                throw new ResponseStatusException(BAD_REQUEST, "Ноль допустим только для расхода по норме");
            }
            if (amounts.put(row.id(), amount) != null) {
                throw new ResponseStatusException(BAD_REQUEST, "Ресурс повторяется");
            }
        }
        var available = resources.requireAvailable(amounts.keySet(), previous);
        if (!amounts.keySet().containsAll(normed)) {
            throw new ResponseStatusException(BAD_REQUEST, "Сохраните все позиции шаблона. Для неиспользованных укажите ноль");
        }
        var result = new LinkedHashMap<Long, Amount>();
        for (Resource resource : available) {
            long id = resource.getId();
            result.put(id, new Amount(resource, amounts.get(id)));
        }
        return result;
    }
}
