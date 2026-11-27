package com.finanz.dto;

import com.finanz.entity.User;
import jakarta.validation.constraints.*;

public final class UserDtos {

    private UserDtos() {}

    public record UserResponse(Long id, String nombre, String email, String moneda, String tema,
                               Integer umbralAlerta, String role) {
        public static UserResponse from(User u) {
            return new UserResponse(u.getId(), u.getNombre(), u.getEmail(), u.getMoneda(), u.getTema(),
                    u.getUmbralAlerta(), u.getRole().name());
        }
    }

    public record UpdateProfileRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 100, message = "El nombre no puede superar 100 caracteres")
            String nombre,

            @NotBlank(message = "La moneda es obligatoria")
            @Pattern(regexp = "COP|USD|EUR|MXN", message = "Moneda no soportada (COP, USD, EUR o MXN)")
            String moneda,

            @NotBlank(message = "El tema es obligatorio")
            @Pattern(regexp = "claro|oscuro", message = "El tema debe ser 'claro' u 'oscuro'")
            String tema,

            @NotNull(message = "El umbral de alerta es obligatorio")
            @Min(value = 10, message = "El umbral mínimo es 10%")
            @Max(value = 100, message = "El umbral máximo es 100%")
            Integer umbralAlerta
    ) {}

    public record ChangePasswordRequest(
            @NotBlank(message = "La contraseña actual es obligatoria") String actual,
            @NotBlank(message = "La nueva contraseña es obligatoria")
            @Pattern(regexp = AuthDtos.PASSWORD_REGEX, message = AuthDtos.PASSWORD_MSG)
            String nueva
    ) {}
}
