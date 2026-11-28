package com.finanz;

import java.nio.charset.StandardCharsets;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Prueba de punta a punta de la API sobre H2: autenticación, reglas de negocio y privacidad entre usuarios. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FinanzApiIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    private String register(String email) throws Exception {
        String body = """
                {"nombre":"Prueba","email":"%s","password":"Clave1234"}""".formatted(email);
        String res = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return mapper.readTree(res).get("token").asText();
    }

    private long categoryId(String token, String nombre) throws Exception {
        String res = mvc.perform(get("/api/categories").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        for (JsonNode n : mapper.readTree(res)) {
            if (n.get("nombre").asText().equals(nombre)) return n.get("id").asLong();
        }
        throw new IllegalStateException("No existe la categoría " + nombre);
    }

    @Test
    void fullFlowWithPrivacyBetweenUsers() throws Exception {
        String ana = register("ana@test.com");
        String beto = register("beto@test.com");
        long alim = categoryId(ana, "Alimentación");
        String hoy = LocalDate.now().toString();

        // Correo duplicado -> 409
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"X\",\"email\":\"ANA@test.com\",\"password\":\"Clave1234\"}"))
                .andExpect(status().isConflict());

        // Sin token -> 401
        mvc.perform(get("/api/transactions")).andExpect(status().isUnauthorized());

        // Monto negativo -> 400 con detalle del campo
        mvc.perform(post("/api/transactions").header("Authorization", "Bearer " + ana)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"GASTO\",\"monto\":-5,\"fecha\":\"" + hoy + "\",\"categoryId\":" + alim + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.monto").exists());

        // Crear gasto válido
        String created = mvc.perform(post("/api/transactions").header("Authorization", "Bearer " + ana)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"GASTO\",\"monto\":85000.50,\"fecha\":\"" + hoy + "\",\"categoryId\":" + alim
                                + ",\"descripcion\":\"Mercado\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.monto").value(85000.50))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        long txId = mapper.readTree(created).get("id").asLong();

        // Beto no puede ver ni borrar el movimiento de Ana -> 404
        mvc.perform(get("/api/transactions/" + txId).header("Authorization", "Bearer " + beto))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/transactions/" + txId).header("Authorization", "Bearer " + beto))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/transactions").header("Authorization", "Bearer " + beto))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // Presupuesto de Alimentación y alerta al superar el umbral (80% por defecto)
        int mes = LocalDate.now().getMonthValue();
        int anio = LocalDate.now().getYear();
        mvc.perform(post("/api/budgets").header("Authorization", "Bearer " + ana)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"periodoMes\":" + mes + ",\"periodoAnio\":" + anio + ",\"limite\":100000,\"categoryId\":" + alim + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.porcentaje").value(85.0))
                .andExpect(jsonPath("$.estadoAlerta").value("ADVERTENCIA"));
        mvc.perform(get("/api/alerts").header("Authorization", "Bearer " + ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // Estadísticas: balance = ingresos - gastos
        mvc.perform(get("/api/stats/summary").header("Authorization", "Bearer " + ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gastos").value(85000.50))
                .andExpect(jsonPath("$.balance").value(-85000.50));

        // Un usuario normal no accede a rutas de administrador
        mvc.perform(get("/api/admin/metrics").header("Authorization", "Bearer " + ana))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanSeeAggregatedMetrics() throws Exception {
        String res = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@finanz.local\",\"password\":\"Admin12345\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String token = mapper.readTree(res).get("token").asText();

        mvc.perform(get("/api/admin/metrics").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoriasBase").value(11));
    }

    @Test
    void wrongPasswordReturns401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@finanz.local\",\"password\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized());
    }
}
