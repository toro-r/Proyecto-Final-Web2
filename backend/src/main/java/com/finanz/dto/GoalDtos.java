package com.finanz.dto;

import com.finanz.entity.GoalContribution;
import com.finanz.entity.enums.GoalStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class GoalDtos {

    private GoalDtos() {}

    public record GoalRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 100, message = "El nombre no puede superar 100 caracteres")
            String nombre,

            @NotNull(message = "El monto objetivo es obligatorio")
            @DecimalMin(value = "0.01", message = "El monto objetivo debe ser mayor que cero")
            @Digits(integer = 13, fraction = 2, message = "El monto admite máximo 13 enteros y 2 decimales")
            BigDecimal montoObjetivo,

            @NotNull(message = "La fecha límite es obligatoria")
            LocalDate fechaLimite,

            /** Opcional al editar: permite cancelar o reactivar una meta. */
            GoalStatus estado
    ) {}

    public record GoalResponse(Long id, String nombre, BigDecimal montoObjetivo, LocalDate fechaLimite,
                               GoalStatus estado, BigDecimal acumulado, BigDecimal faltante,
                               BigDecimal avance, long diasRestantes) {}

    public record ContributionRequest(
            @NotNull(message = "El monto es obligatorio")
            @DecimalMin(value = "0.01", message = "El monto debe ser mayor que cero")
            @Digits(integer = 13, fraction = 2, message = "El monto admite máximo 13 enteros y 2 decimales")
            BigDecimal monto,

            @NotNull(message = "La fecha es obligatoria")
            @PastOrPresent(message = "La fecha no puede ser futura")
            LocalDate fecha,

            @Size(max = 255, message = "La nota no puede superar 255 caracteres")
            String nota
    ) {}

    public record ContributionResponse(Long id, BigDecimal monto, LocalDate fecha, String nota) {
        public static ContributionResponse from(GoalContribution c) {
            return new ContributionResponse(c.getId(), c.getMonto(), c.getFecha(), c.getNota());
        }
    }
}
