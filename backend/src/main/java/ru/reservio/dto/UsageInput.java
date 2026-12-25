package ru.reservio.dto;

import jakarta.validation.constraints.*;

public record UsageInput(
    @NotNull(message = "Выберите ресурс") @Positive(message = "Неверный код ресурса") Long id,
    @NotNull(message = "Укажите количество")
    @Pattern(regexp = "[0-9]{1,12}([.][0-9]{1,6})?", message = "Количество: до 12 цифр и 6 знаков после запятой")
    String amount) {}
