package com.finanz.service;

import com.finanz.dto.AuthDtos.*;
import com.finanz.dto.UserDtos.UserResponse;
import com.finanz.entity.User;
import com.finanz.entity.enums.Role;
import com.finanz.exception.BusinessException;
import com.finanz.repository.UserRepository;
import com.finanz.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final boolean demoMode;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService,
                       @Value("${app.demo-mode:false}") boolean demoMode) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.demoMode = demoMode;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = normalizeEmail(req.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessException("Ya existe una cuenta con ese correo", HttpStatus.CONFLICT);
        }
        User user = new User();
        user.setNombre(req.nombre().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole(Role.USER);
        userRepository.save(user);
        return new AuthResponse(jwtService.generateToken(user), UserResponse.from(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(req.email()))
                .filter(u -> passwordEncoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("Credenciales inválidas"));
        return new AuthResponse(jwtService.generateToken(user), UserResponse.from(user));
    }

    /**
     * Genera un código de recuperación válido por 30 minutos. La respuesta es la misma exista o no el correo,
     * para no revelar qué cuentas están registradas. Sin servidor de correo, el código se registra en el log
     * y, solo en modo demo, se devuelve en la respuesta.
     */
    @Transactional
    public MessageResponse forgotPassword(ForgotPasswordRequest req) {
        String mensaje = "Si el correo está registrado, se generó un código de recuperación válido por 30 minutos.";
        var userOpt = userRepository.findByEmailIgnoreCase(normalizeEmail(req.email()));
        if (userOpt.isEmpty()) {
            return new MessageResponse(mensaje);
        }
        User user = userOpt.get();
        String code = generateCode();
        user.setResetToken(code);
        user.setResetTokenExpira(LocalDateTime.now().plusMinutes(30));
        log.info("Código de recuperación para {}: {}", user.getEmail(), code);
        return new MessageResponse(mensaje, demoMode ? code : null);
    }

    @Transactional
    public MessageResponse resetPassword(ResetPasswordRequest req) {
        User user = userRepository.findByResetToken(req.token().trim().toUpperCase(Locale.ROOT))
                .filter(u -> u.getResetTokenExpira() != null && u.getResetTokenExpira().isAfter(LocalDateTime.now()))
                .orElseThrow(() -> new BusinessException("El código no es válido o ya expiró"));
        user.setPasswordHash(passwordEncoder.encode(req.nuevaPassword()));
        user.setResetToken(null);
        user.setResetTokenExpira(null);
        return new MessageResponse("Contraseña actualizada. Ya puedes iniciar sesión.");
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String generateCode() {
        StringBuilder sb = new StringBuilder(8);
        for (int i = 0; i < 8; i++) {
            sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
        }
        return sb.toString();
    }
}
