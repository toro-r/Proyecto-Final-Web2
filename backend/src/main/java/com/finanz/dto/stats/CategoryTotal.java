package com.finanz.dto.stats;

import java.math.BigDecimal;

/** Proyección usada por la consulta JPQL de totales por categoría. */
public record CategoryTotal(Long categoryId, String nombre, String color, BigDecimal total) {}
