package ru.reservio;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;
import org.hibernate.annotations.Formula;

@Entity
class Resource {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public String name;
    public String kind;
    public String unit;
    public boolean archived;

    @Formula("exists (select 1 from usage_line l where l.resource_id = id)")
    public boolean used;
}

record ResourceInput(
    @NotBlank @Size(max = 70) @Schema(example = "Гель") String name,
    @NotNull @Pattern(regexp = "Материал|Рабочее время|Оборудование")
    @Schema(example = "Материал") String kind,
    @NotBlank @Size(max = 8) @Schema(example = "мл") String unit,
    boolean archived
) {}
