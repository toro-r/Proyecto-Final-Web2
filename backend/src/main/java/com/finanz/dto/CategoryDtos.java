package com.finanz.dto;

import com.finanz.entity.Category;
import com.finanz.entity.enums.TransactionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class CategoryDtos {

    private CategoryDtos() {}

    public record CategoryRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 60, message = "El nombre no puede superar 60 caracteres")
            String nombre,

            @NotNull(message = "El tipo es obligatorio (INGRESO o GASTO)")
            TransactionType tipo,

            @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "El color debe tener formato #RRGGBB")
            String color
    ) {}

    public record CategoryResponse(Long id, String nombre, TransactionType tipo, boolean esDefault, String color) {
        public static CategoryResponse from(Category c) {
            return new CategoryResponse(c.getId(), c.getNombre(), c.getTipo(), c.isEsDefault(), c.getColor());
        }
    }
}
