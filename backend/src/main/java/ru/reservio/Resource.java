package ru.reservio;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;
import org.hibernate.annotations.Formula;

@Entity
class Resource {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @Column(updatable = false, nullable = false)
    long enterpriseId;
    public String name;
    public String kind;
    public String unit;
    public boolean archived;

    @Formula("""
        exists (select 1 from resource_usage u where u.resource_id = id)
        or exists (select 1 from resource_norm n where n.resource_id = id)
        """)
    public boolean used;
}

record ResourceInput(
    @NotBlank(message = "Введите название ресурса") @Size(max = 70, message = "Название длиннее 70 символов")
    @Schema(example = "Гель") String name,
    @NotNull(message = "Выберите вид ресурса")
    @Pattern(regexp = "Материал|Рабочее время|Оборудование", message = "Выберите вид ресурса")
    @Schema(example = "Материал") String kind,
    @NotBlank(message = "Введите единицу измерения") @Size(max = 8, message = "Единица длиннее 8 символов")
    @Schema(example = "мл") String unit,
    boolean archived
) {}
