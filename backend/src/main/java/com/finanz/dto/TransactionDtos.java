package com.finanz.dto;

import com.finanz.entity.Transaction;
import com.finanz.entity.enums.TransactionType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class TransactionDtos {

    private TransactionDtos() {}

    public record TransactionRequest(
            @NotNull(message = "El tipo es obligatorio (INGRESO o GASTO)")
            TransactionType tipo,

            @NotNull(message = "El monto es obligatorio")
            @DecimalMin(value = "0.01", message = "El monto debe ser mayor que cero")
            @Digits(integer = 13, fraction = 2, message = "El monto admite máximo 13 enteros y 2 decimales")
            BigDecimal monto,

            @NotNull(message = "La fecha es obligatoria")
            @PastOrPresent(message = "La fecha no puede ser futura")
            LocalDate fecha,

            @NotNull(message = "La categoría es obligatoria")
            Long categoryId,

            @Size(max = 255, message = "La descripción no puede superar 255 caracteres")
            String descripcion
    ) {}

    public record TransactionResponse(Long id, TransactionType tipo, BigDecimal monto, LocalDate fecha,
                                      String descripcion, Long categoryId, String categoryNombre,
                                      String categoryColor) {
        public static TransactionResponse from(Transaction t) {
            return new TransactionResponse(t.getId(), t.getTipo(), t.getMonto(), t.getFecha(), t.getDescripcion(),
                    t.getCategory().getId(), t.getCategory().getNombre(), t.getCategory().getColor());
        }
    }
}
