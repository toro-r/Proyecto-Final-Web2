package com.finanz.dto;

import com.finanz.entity.Challenge;
import com.finanz.entity.enums.ChallengeType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class ChallengeDtos {

    private ChallengeDtos() {}

    public enum ChallengeState { EN_CURSO, CUMPLIDO, FALLIDO }

    public record ChallengeRequest(
            @NotBlank(message = "El nombre es obligatorio") @Size(max = 100) String nombre,
            @Size(max = 255) String descripcion,
            @NotNull(message = "El tipo es obligatorio") ChallengeType tipo,
            @NotNull(message = "El monto objetivo es obligatorio")
            @DecimalMin(value = "0.01", message = "El monto objetivo debe ser mayor que cero")
            BigDecimal montoObjetivo,
            @NotNull(message = "La duración es obligatoria")
            @Min(value = 1, message = "La duración mínima es 1 día")
            @Max(value = 365, message = "La duración máxima es 365 días")
            Integer duracionDias,
            Long categoryId
    ) {}

    public record ChallengeResponse(Long id, String nombre, String descripcion, ChallengeType tipo,
                                    BigDecimal montoObjetivo, Integer duracionDias, Long categoryId,
                                    String categoryNombre, boolean participando) {
        public static ChallengeResponse from(Challenge c, boolean participando) {
            return new ChallengeResponse(c.getId(), c.getNombre(), c.getDescripcion(), c.getTipo(),
                    c.getMontoObjetivo(), c.getDuracionDias(),
                    c.getCategory() != null ? c.getCategory().getId() : null,
                    c.getCategory() != null ? c.getCategory().getNombre() : null, participando);
        }
    }

    public record ParticipationResponse(Long id, ChallengeResponse reto, LocalDate fechaInicio, LocalDate fechaFin,
                                        BigDecimal valorActual, BigDecimal objetivo, BigDecimal porcentaje,
                                        ChallengeState estado, String mensaje) {}
}
