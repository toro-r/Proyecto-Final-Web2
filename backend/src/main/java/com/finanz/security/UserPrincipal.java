package com.finanz.security;

/** Identidad del usuario autenticado, extraída del JWT. */
public record UserPrincipal(Long id, String email, String role) {}
