# Plan y evidencia de pruebas funcionales – FinanZ

**Entorno:** `docker compose up --build` · Frontend http://localhost:5173 · API http://localhost:8080/api
**Usuarios de prueba (ficticios):** `demo@finanz.local` / `Demo12345` · `admin@finanz.local` / `Admin12345`

Para cada caso, toma una captura del resultado y guárdala en `docs/evidencias/` con el ID del caso (por ejemplo `CP-03.png`). Luego marca el resultado en la tabla.

## Pruebas automatizadas

| Tipo | Cómo ejecutar | Qué cubre |
|---|---|---|
| Unitarias de servicios | `cd backend && mvn test` | Reglas de montos, tipos, presupuestos, alertas y metas |
| Integración de la API (H2) | `cd backend && mvn test` | Flujo completo, privacidad entre usuarios y permisos |
| Colección Postman | Postman → Import → `postman/FinanZ.postman_collection.json` → **Run collection** | 55 peticiones con verificaciones de código de estado y reglas |

> Evidencia sugerida: captura del resumen de `mvn test` (Tests run / Failures: 0) y del resumen del Collection Runner de Postman.

## Casos de prueba manuales (interfaz)

| ID | RF | Caso | Pasos | Resultado esperado | Resultado |
|---|---|---|---|---|---|
| CP-01 | RF-01 | Registro válido | Crear cuenta → nombre, correo nuevo, contraseña `Clave1234` | Entra al dashboard con saludo | ☐ |
| CP-02 | RF-01 | Correo duplicado | Registrarse con `demo@finanz.local` | Mensaje "Ya existe una cuenta con ese correo" | ☐ |
| CP-03 | RF-01 | Contraseña débil | Registrarse con contraseña `123` | Error bajo el campo contraseña | ☐ |
| CP-04 | RF-01 | Login y logout | Iniciar sesión con el usuario demo y pulsar **Salir** | Entra al dashboard; al salir vuelve al login y las rutas privadas redirigen a login | ☐ |
| CP-05 | RF-01 | Recuperar contraseña | **Recuperar contraseña** → correo demo → nueva contraseña | Mensaje de éxito; se puede ingresar con la nueva contraseña | ☐ |
| CP-06 | RF-02 | Preferencias | Perfil → moneda USD, tema oscuro, umbral 60 % | Cambia el formato de montos y el tema al instante | ☐ |
| CP-07 | RF-03 | Registrar gasto | Movimientos → Registrar → Gasto, Alimentación, 35000, hoy | Aparece en "Últimos movimientos" | ☐ |
| CP-08 | RF-03 | Validaciones | Intentar guardar con monto 0, sin categoría o con fecha futura | Mensajes claros por campo; no se guarda | ☐ |
| CP-09 | RF-03 | Decimales exactos | Registrar monto `0.10` y luego `0.20`; ver total | Suma exacta $0,30 (sin errores de redondeo) | ☐ |
| CP-10 | RF-04 | Filtrar | Movimientos → filtrar por tipo, categoría, fechas y texto | La tabla y los totales se actualizan | ☐ |
| CP-11 | RF-04 | Editar y eliminar | Editar un movimiento y luego eliminarlo (confirmar) | Cambios reflejados; desaparece de la lista | ☐ |
| CP-12 | RF-05 | Categoría personal | Categorías → Nueva → "Mascotas" (Gasto) | Disponible al registrar un gasto | ☐ |
| CP-13 | RF-05 | Categoría en uso | Eliminar una categoría personal con movimientos | Mensaje de que está en uso; no se elimina | ☐ |
| CP-14 | RF-06 | Presupuesto por categoría | Presupuestos → Nuevo → Alimentación, $400.000 | Barra con % consumido del mes | ☐ |
| CP-15 | RF-06 | Presupuesto global | Nuevo presupuesto con "Todos los gastos" | Fila "Gasto total del mes" | ☐ |
| CP-16 | RF-06 | Duplicado | Crear otro presupuesto de Alimentación en el mismo mes | Mensaje "Ya existe un presupuesto…" | ☐ |
| CP-17 | RF-07 | Crear meta y aportar | Metas → Nueva → $500.000; aporte $250.000 | Avance 50 % | ☐ |
| CP-18 | RF-07 | Aporte mayor a la meta | En una meta de $500.000 con $250.000 aportados, aportar $400.000; luego un aporte único mayor que toda la meta | Mensaje "El aporte supera el valor de la meta. Puedes aportar máximo $ 250.000" bajo el campo; no se guarda y se puede escribir otro valor | ☐ |
| CP-18b | RF-07 | Completar la meta | Aportar exactamente lo que falta ($250.000) | Avance 100 %, estado Completada; ya no permite más aportes | ☐ |
| CP-18c | RF-07 | Bajar el objetivo | Editar la meta y poner un objetivo menor que lo aportado | Mensaje bajo "Monto objetivo"; no se guarda | ☐ |
| CP-19 | RF-08 | Estadísticas | Estadísticas → Este mes / Este año / Personalizado | Ingresos, gastos, ahorro neto, barras por categoría y barras de presupuesto, ingresos y gastos por cada mes del periodo elegido | ☐ |
| CP-20 | RF-09 | Alerta por umbral | Con umbral 80 %, registrar gastos hasta superar 80 % de un presupuesto | Aviso amarillo en Dashboard y Presupuestos; rojo al superar 100 % | ☐ |
| CP-21 | RF-10 | Retos | Retos → Unirme → registrar gastos de la categoría del reto | Progreso y estado del reto se actualizan | ☐ |
| CP-22 | Privacidad | Datos aislados | Crear un segundo usuario y revisar sus movimientos | No ve datos del usuario demo | ☐ |
| CP-23 | Admin | Panel admin | Ingresar como admin | Ve solo métricas agregadas, categorías base y retos; no ve movimientos ni montos | ☐ |
| CP-24 | Admin | Categoría base | Admin crea la categoría "Regalos" | Aparece para todos los usuarios | ☐ |
| CP-25 | No funcional | Responsive | Abrir en móvil o con DevTools (375 px) | Menú colapsable, tablas como tarjetas, formularios usables | ☐ |
