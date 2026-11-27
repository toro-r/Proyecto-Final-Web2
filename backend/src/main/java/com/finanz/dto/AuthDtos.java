package com.finanz.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {}

    public static final String PASSWORD_REGEX = "^(?=.*[A-Za-z])(?=.*\\d).{8,}$";
    public static final String PASSWORD_MSG = "La contraseña debe tener al menos 8 caracteres, con letras y números";

    public record RegisterRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 100, message = "El nombre no puede superar 100 caracteres")
            String nombre,

            @NotBlank(message = "El correo es obligatorio")
            @Email(message = "El correo no es válido")
            @Size(max = 150)
            String email,

            @NotBlank(message = "La contraseña es obligatoria")
            @Pattern(regexp = PASSWORD_REGEX, message = PASSWORD_MSG)
            String password
    ) {}

    public record LoginRequest(
            @NotBlank(message = "El correo es obligatorio") @Email(message = "El correo no es válido") String email,
            @NotBlank(message = "La contraseña es obligatoria") String password
    ) {}

    public record AuthResponse(String token, UserDtos.UserResponse user) {}

    public record ForgotPasswordRequest(
            @NotBlank(message = "El correo es obligatorio") @Email(message = "El correo no es válido") String email
    ) {}

    public record ResetPasswordRequest(
            @NotBlank(message = "El código es obligatorio") String token,
            @NotBlank(message = "La nueva contraseña es obligatoria")
            @Pattern(regexp = PASSWORD_REGEX, message = PASSWORD_MSG)
            String nuevaPassword
    ) {}

    /** Respuesta genérica. "detalle" solo se llena en modo demo (p. ej. el código de recuperación). */
    public record MessageResponse(String mensaje, String detalle) {
        public MessageResponse(String mensaje) {
            this(mensaje, null);
        }
    }
}
