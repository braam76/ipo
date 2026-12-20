package ru.reservio.dto;

import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;

public record ResourceInput(
    @NotBlank(message = "Введите название ресурса") @Size(max = 70, message = "Название длиннее 70 символов")
    @Schema(example = "Гель") String name,
    @NotNull(message = "Выберите вид ресурса")
    @Pattern(regexp = "Материал|Рабочее время|Оборудование", message = "Выберите вид ресурса")
    @Schema(example = "Материал") String kind,
    @NotBlank(message = "Введите единицу измерения") @Size(max = 8, message = "Единица длиннее 8 символов")
    @Schema(example = "мл") String unit,
    boolean archived
) {}
