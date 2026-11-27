package com.finanz.controller;

import com.finanz.dto.AuthDtos.MessageResponse;
import com.finanz.dto.UserDtos.*;
import com.finanz.security.SecurityUtils;
import com.finanz.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users/me")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public UserResponse me() {
        return userService.me(SecurityUtils.currentUserId());
    }

    @PutMapping
    public UserResponse update(@Valid @RequestBody UpdateProfileRequest req) {
        return userService.updateProfile(SecurityUtils.currentUserId(), req);
    }

    @PutMapping("/password")
    public MessageResponse changePassword(@Valid @RequestBody ChangePasswordRequest req) {
        userService.changePassword(SecurityUtils.currentUserId(), req);
        return new MessageResponse("Contraseña actualizada");
    }
}
