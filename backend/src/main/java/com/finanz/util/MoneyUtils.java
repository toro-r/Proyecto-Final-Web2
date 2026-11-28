package com.finanz.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

/** Utilidades para cálculos monetarios con BigDecimal (nunca double/float). */
public final class MoneyUtils {

    public static final BigDecimal HUNDRED = new BigDecimal("100");

    private MoneyUtils() {}

    public static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    /** Formato para mensajes al usuario: 250000.5 -> "250.000,5" (separadores de Colombia, máx. 2 decimales). */
    public static String format(BigDecimal value) {
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.of("es", "CO"));
        nf.setMinimumFractionDigits(0);
        nf.setMaximumFractionDigits(2);
        return nf.format(nz(value));
    }

    /** Normaliza a 2 decimales. */
    public static BigDecimal scale(BigDecimal value) {
        return nz(value).setScale(2, RoundingMode.HALF_UP);
    }

    /** (parte / total) * 100 con 2 decimales. Devuelve 0 si el total es 0. */
    public static BigDecimal percentage(BigDecimal part, BigDecimal total) {
        if (total == null || total.signum() == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return nz(part).multiply(HUNDRED).divide(total, 2, RoundingMode.HALF_UP);
    }

    /** Porcentaje limitado a 100% (regla: el avance mostrado de una meta no supera 100%). */
    public static BigDecimal cappedPercentage(BigDecimal part, BigDecimal total) {
        BigDecimal p = percentage(part, total);
        return p.compareTo(HUNDRED) > 0 ? HUNDRED.setScale(2, RoundingMode.HALF_UP) : p;
    }
}
