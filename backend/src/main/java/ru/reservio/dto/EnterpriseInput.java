package ru.reservio.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EnterpriseInput(
    @NotBlank(message = "Укажите название предприятия") @Size(max = 120, message = "Название длиннее 120 символов") String name,
    @NotBlank(message = "Укажите адрес предприятия") @Size(max = 200, message = "Адрес длиннее 200 символов") String address
) {}
