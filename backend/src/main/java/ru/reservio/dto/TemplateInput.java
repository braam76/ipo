package ru.reservio.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public record TemplateInput(
    @NotBlank(message = "Укажите название шаблона") @Size(max = 100, message = "Название шаблона — до 100 символов") String name,
    @NotNull(message = "Укажите статус шаблона") Boolean archived,
    @PositiveOrZero(message = "Неверная версия шаблона") Integer version,
    @NotEmpty(message = "Добавьте хотя бы одну норму") List<@NotNull(message = "Пустая строка нормы") @Valid UsageInput> rows) {}
