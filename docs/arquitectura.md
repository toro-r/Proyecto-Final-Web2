# Documento de arquitectura – FinanZ

## 1. Visión general

FinanZ es una aplicación full stack de tres capas que se ejecuta con Docker Compose:

```mermaid
flowchart LR
    U[Navegador] -->|HTTP :5173| F[frontend<br/>nginx + React SPA]
    F -->|/api/* proxy| B[backend<br/>Spring Boot :8080]
    B -->|JDBC| D[(db<br/>PostgreSQL :5432)]
```

| Componente | Tecnología | Responsabilidad | Puerto |
|---|---|---|---|
| frontend | React 18 + Vite, React Router, Axios, Recharts; servido por nginx | Interfaz SPA y consumo de la API REST | 5173 → 80 |
| backend | Java 21, Spring Boot 3.3 (Web, Data JPA, Validation, Security), JWT | Reglas de negocio y API REST | 8080 |
| db | PostgreSQL 16 | Almacenamiento relacional | 5432 |

**Base de datos:** el esquema lo crea `database/schema.sql`, que docker-compose monta en `/docker-entrypoint-initdb.d` del contenedor de PostgreSQL; se ejecuta la primera vez que arranca con el volumen vacío. Así las restricciones (`CHECK (monto > 0)`, tipos válidos, presupuesto único por periodo y categoría, claves foráneas) viven en la base y no solo en el código. Hibernate usa `ddl-auto=validate`: no crea ni altera tablas, solo verifica al arrancar que las entidades coincidan con el esquema. Los datos de demostración los inserta `DataSeeder` al iniciar el backend.

nginx sirve los archivos estáticos de React y reenvía `/api/*` al contenedor `backend`. Así el navegador habla con un único origen y no hay problemas de CORS en Docker. En desarrollo (`npm run dev`) el frontend llama directamente a `http://localhost:8080` y el backend permite ese origen por CORS.

## 2. Backend: capas

```
com.finanz
├── controller   → Endpoints REST. Validan la entrada (@Valid) y delegan. No tienen lógica de negocio.
├── service      → Reglas de negocio, cálculos con BigDecimal, control de propiedad de los datos.
├── repository   → Spring Data JPA (consultas derivadas, JPQL y Specifications para filtros).
├── entity       → Entidades JPA (User, Category, Transaction, Budget, SavingGoal, GoalContribution, Challenge…).
├── dto          → Records de entrada/salida. Las entidades nunca se exponen directamente.
├── security     → Generación/validación de JWT y filtro de autenticación.
├── exception    → Excepciones de negocio y manejador global (formato de error único).
├── config       → Seguridad, CORS, reloj inyectable y carga de datos iniciales.
└── util         → MoneyUtils (porcentajes y redondeo HALF_UP a 2 decimales).
```

### Flujo de una petición

1. `JwtAuthFilter` lee `Authorization: Bearer <token>`, valida la firma y la expiración y coloca un `UserPrincipal(id, email, rol)` en el contexto de seguridad.
2. El controlador valida el DTO con Bean Validation. Si falla, `GlobalExceptionHandler` responde **400** con el detalle por campo.
3. El servicio obtiene el `userId` del token, **nunca del cuerpo de la petición**, y busca los recursos con `findByIdAndUserId`. Si el recurso no es del usuario, responde **404** (no revela que existe).
4. La respuesta se arma como DTO dentro de la transacción (`open-in-view` está desactivado).

### Formato de error

```json
{
  "timestamp": "2026-11-27T10:15:30",
  "status": 400,
  "error": "Bad Request",
  "mensaje": "Hay datos inválidos en la solicitud",
  "path": "/api/transactions",
  "campos": { "monto": "El monto debe ser mayor que cero" }
}
```

| Código | Cuándo |
|---|---|
| 400 | Validación o regla de negocio (p. ej. categoría de ingreso en un gasto). |
| 401 | Sin token, token inválido/expirado o credenciales incorrectas. |
| 403 | Usuario sin el rol requerido (rutas `/api/admin/**`). |
| 404 | Recurso inexistente o de otro usuario. |
| 409 | Conflictos: correo duplicado, presupuesto repetido, categoría en uso. |

## 3. Reglas de negocio y dónde se aplican

| Regla | Implementación |
|---|---|
| Montos > 0 y decimales exactos | `@DecimalMin("0.01")` + `@Digits(13,2)` en DTOs; verificación en servicios; `BigDecimal` + `NUMERIC(15,2)`; Jackson serializa los decimales sin notación científica. |
| Movimiento pertenece a un usuario y una categoría | Columnas `user_id` y `category_id` NOT NULL; la categoría debe ser base o propia (`CategoryService.getUsable`). |
| Tipo solo INGRESO o GASTO | Enum `TransactionType`; además el tipo de la categoría debe coincidir con el del movimiento. |
| Balance = ingresos − gastos | `StatsService` con sumas en BD (`sumByType`). |
| Gasto de categoría vs. presupuesto del mismo periodo | `BudgetService.toResponse`: suma de gastos del mes/año del presupuesto (o de todos los gastos si es global). |
| Avance de meta = aportes / objetivo, tope 100 % | `GoalService.toResponse` con `MoneyUtils.cappedPercentage`; la meta pasa a COMPLETADA automáticamente. |
| La suma de aportes nunca supera el monto de la meta | `GoalService.addContribution` rechaza el aporte si es mayor que lo que falta (error 400 en el campo `monto`, con el máximo permitido); bloquea la fila de la meta (`SELECT … FOR UPDATE`) para que dos aportes simultáneos no la superen. `GoalService.update` no deja bajar el objetivo por debajo de lo aportado. |
| Cada usuario solo accede a lo suyo | Consultas `...AndUserId` en todos los repositorios; `userId` tomado del JWT. |
| Alertas con umbral configurable (RF-09) | `users.umbral_alerta` (10–100 %, editable en Perfil); niveles OK / ADVERTENCIA / EXCEDIDO. |
| Admin sin acceso a datos privados | `/api/admin/**` solo expone conteos agregados, categorías base y retos. |

## 4. Seguridad

- Contraseñas con **BCrypt**; política mínima de 8 caracteres con letras y números.
- **JWT HS256** sin estado (vigencia configurable, 4 h por defecto). Cerrar sesión = el cliente descarta el token.
- Recuperación de contraseña con código de un solo uso que vence a los 30 minutos. Como no hay servidor de correo, el código se registra en el log del backend y, en modo demo (`APP_DEMO_MODE=true`), también se devuelve en la respuesta.
- Credenciales y URLs por **variables de entorno** (`.env`, con plantilla en `.env.example`).

## 5. Frontend

```
src
├── api/          → Cliente Axios (token, manejo de 401) y servicios por recurso
├── context/      → AuthContext (sesión, rol, tema) y ToastContext (mensajes)
├── components/   → Layout, ProtectedRoute, ProgressBar, StatCard, Modal, Field, MonthPicker…
├── pages/        → Login, Registro, Recuperar, Dashboard (M2), Movimientos, Registro de movimiento (M3),
│                   Presupuestos y Metas (M4), Estadísticas (M5), Categorías, Retos, Perfil, Panel admin
└── utils/        → Formato de moneda, fechas y periodos
```

- Rutas protegidas por sesión y rol (`USER` ve sus finanzas; `ADMIN` ve el panel de administración).
- Validación en el cliente para dar mensajes inmediatos y, además, se muestran los errores por campo que devuelve la API.
- Diseño responsive: la navegación se colapsa en menú y las tablas se convierten en tarjetas en pantallas pequeñas.
- Preferencias de visualización: tema claro/oscuro y moneda (COP, USD, EUR, MXN) desde el perfil.
- Los montos se envían como texto numérico para que el backend los reciba como `BigDecimal` sin pasar por `double`.

## 6. Pruebas

- **Unitarias de servicios** (JUnit 5 + Mockito): `TransactionServiceTest`, `BudgetServiceTest`, `GoalServiceTest`, `MoneyUtilsTest`.
- **Integración de la API** (`FinanzApiIntegrationTest`, MockMvc + H2): registro, login, validaciones, privacidad entre usuarios, alertas, estadísticas y permisos de administrador.
- **Colección Postman** en `postman/` con scripts que guardan el token y verifican códigos de estado.
