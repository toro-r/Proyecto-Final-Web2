package com.finanz.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public final class BudgetDtos {

    private BudgetDtos() {}

    public enum AlertLevel { OK, ADVERTENCIA, EXCEDIDO }

    public record BudgetRequest(
            @NotNull(message = "El mes es obligatorio")
            @Min(value = 1, message = "El mes debe estar entre 1 y 12")
            @Max(value = 12, message = "El mes debe estar entre 1 y 12")
            Integer periodoMes,

            @NotNull(message = "El año es obligatorio")
            @Min(value = 2000, message = "Año no válido")
            @Max(value = 2100, message = "Año no válido")
            Integer periodoAnio,

            @NotNull(message = "El límite es obligatorio")
            @DecimalMin(value = "0.01", message = "El límite debe ser mayor que cero")
            @Digits(integer = 13, fraction = 2, message = "El límite admite máximo 13 enteros y 2 decimales")
            BigDecimal limite,

            /** Null = presupuesto global del mes. */
            Long categoryId
    ) {}

    public record BudgetResponse(Long id, Integer periodoMes, Integer periodoAnio, BigDecimal limite,
                                 Long categoryId, String categoryNombre, String categoryColor, boolean global,
                                 BigDecimal gastado, BigDecimal disponible, BigDecimal porcentaje,
                                 AlertLevel estadoAlerta) {}
}
