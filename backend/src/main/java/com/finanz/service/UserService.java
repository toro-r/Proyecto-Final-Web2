package com.finanz.service;

import com.finanz.dto.UserDtos.*;
import com.finanz.entity.User;
import com.finanz.exception.BusinessException;
import com.finanz.exception.ResourceNotFoundException;
import com.finanz.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public User getEntity(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
    }

    @Transactional(readOnly = true)
    public UserResponse me(Long userId) {
        return UserResponse.from(getEntity(userId));
    }

    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest req) {
        User user = getEntity(userId);
        user.setNombre(req.nombre().trim());
        user.setMoneda(req.moneda());
        user.setTema(req.tema());
        user.setUmbralAlerta(req.umbralAlerta());
        return UserResponse.from(user);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req) {
        User user = getEntity(userId);
        if (!passwordEncoder.matches(req.actual(), user.getPasswordHash())) {
            throw new BusinessException("La contraseña actual no es correcta");
        }
        user.setPasswordHash(passwordEncoder.encode(req.nueva()));
    }
}
