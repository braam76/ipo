package ru.reservio.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public record VisitInput(
    @NotBlank(message = "Укажите название визита") @Size(max = 150, message = "Название визита — до 150 символов") String name,
    @NotNull(message = "Укажите дату визита") @PastOrPresent(message = "Дата визита не может быть в будущем") LocalDate date,
    @Positive(message = "Неверный код шаблона") Long templateId,
    @NotNull(message = "Передайте комментарий или пустую строку") @Size(max = 500, message = "Комментарий — до 500 символов") String comment,
    @PositiveOrZero(message = "Неверная версия визита") Integer version,
    @NotNull(message = "Укажите список ресурсов") List<@NotNull(message = "Пустая строка расхода") @Valid UsageInput> rows,
    @NotNull(message = "Укажите, был ли расход") Boolean noUsage,
    @PositiveOrZero(message = "Неверная версия шаблона") Integer templateVersion) {}
