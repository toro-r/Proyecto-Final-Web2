package com.finanz.dto;

import java.util.List;

/** Métricas generales del sistema: solo conteos, nunca montos ni datos financieros privados. */
public final class AdminDtos {

    private AdminDtos() {}

    public record MonthCount(String etiqueta, long cantidad) {}

    public record MetricsResponse(long totalUsuarios, long usuariosNuevosMes, long usuariosActivosMes,
                                  long totalMovimientos, long movimientosMes, long totalMetas,
                                  long metasCompletadas, long categoriasBase, long retosActivos,
                                  List<MonthCount> movimientosPorMes) {}
}
