# FinanZ 💸

Aplicación web de finanzas personales para estudiantes y jóvenes: registro de ingresos y gastos, categorías, presupuestos con alertas, metas de ahorro, estadísticas y retos de ahorro.

**Proyecto final · Desarrollo Web 2 – Universidad de Caldas**

| Capa | Tecnología |
|---|---|
| Frontend | React 18 + Vite, React Router, Axios, Recharts (servido con nginx) |
| Backend | Java 21, Spring Boot 3.3 (Web, Data JPA, Validation, Security), JWT |
| Base de datos | PostgreSQL 16 |
| Contenedores | Dockerfile por servicio + Docker Compose |

## Requisitos

- [Docker Desktop](https://www.docker.com/products/docker-desktop/) (incluye Docker Compose v2).
- Puertos libres: **5173** (frontend), **8080** (backend) y **5432** (PostgreSQL). Si tienes PostgreSQL instalado localmente, cambia `DB_PORT` en `.env`.

Para desarrollo sin Docker: JDK 21, Maven 3.9+, Node.js 20+ y PostgreSQL.

## Inicio rápido (Docker)

```bash
# 1. (Opcional) crear el archivo de variables; sin él se usan los valores por defecto
cp .env.example .env          # En Windows PowerShell: Copy-Item .env.example .env

# 2. Levantar todo desde la raíz del repositorio
docker compose up --build
```

La primera vez tarda unos minutos mientras descarga las imágenes y las dependencias de Maven y npm.

| Servicio | URL |
|---|---|
| Aplicación | http://localhost:5173 |
| API REST | http://localhost:8080/api |
| Health check | http://localhost:8080/api/health |

Para detener: `Ctrl + C` y `docker compose down`. Para borrar también los datos: `docker compose down -v`.

## Credenciales de demostración (ficticias)

| Rol | Correo | Contraseña | Qué ve |
|---|---|---|---|
| Usuario | `demo@finanz.local` | `Demo12345` | Tres meses de movimientos, presupuestos (algunos con alerta) y dos metas |
| Administrador | `admin@finanz.local` | `Admin12345` | Métricas generales, categorías base y retos |

Se crean automáticamente al primer arranque (`SEED_DEMO_DATA=true`). También puedes registrar una cuenta nueva desde la pantalla de inicio de sesión.

### Cuentas registradas a mano

Estas cuentas se crearon desde la pantalla **Registrarse** y **solo existen en la base de datos del equipo donde se registraron**: no las crea el proyecto al arrancar y se borran con `docker compose down -v`.

| Rol | Nombre | Correo | Contraseña |
|---|---|---|---|
| Usuario | Juan José | `toro27x@gmail.com` | `Toro.12345` |

## Variables de entorno

Definidas en `.env` (plantilla: `.env.example`). Ninguna contraseña real va en el repositorio.

| Variable | Descripción | Valor por defecto |
|---|---|---|
| `POSTGRES_DB` / `POSTGRES_USER` / `POSTGRES_PASSWORD` | Base de datos y credenciales de PostgreSQL | `finanz` / `finanz` / `finanz_dev` |
| `JWT_SECRET` | Clave para firmar los tokens (mínimo 32 caracteres) | valor de desarrollo |
| `JWT_EXPIRATION_MINUTES` | Vigencia del token | `240` |
| `CORS_ALLOWED_ORIGINS` | Orígenes permitidos (separados por coma) | `http://localhost:5173` |
| `APP_DEMO_MODE` | Si es `true`, la recuperación de contraseña devuelve el código en pantalla (no hay servidor de correo) | `true` |
| `SEED_DEMO_DATA` | Crea el usuario demo con datos de ejemplo | `true` |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | Administrador inicial | ver tabla anterior |
| `DEMO_EMAIL` / `DEMO_PASSWORD` | Usuario demo | ver tabla anterior |
| `FRONTEND_PORT` / `BACKEND_PORT` / `DB_PORT` | Puertos publicados | `5173` / `8080` / `5432` |

## Desarrollo local (sin Docker)

```bash
# Base de datos: solo el contenedor de PostgreSQL
docker compose up -d db

# Backend (http://localhost:8080)
cd backend
mvn spring-boot:run

# Frontend (http://localhost:5173), en otra terminal
cd frontend
cp .env.example .env          # VITE_API_URL=http://localhost:8080
npm install
npm run dev
```

## Pruebas

```bash
cd backend
mvn test
```

- **Unitarias de servicios:** `TransactionServiceTest`, `BudgetServiceTest`, `GoalServiceTest`, `MoneyUtilsTest`.
- **Integración de la API** (`FinanzApiIntegrationTest`, H2 en memoria): registro, login, validaciones, privacidad entre usuarios, alertas, estadísticas y permisos.
- **Postman:** importa `postman/FinanZ.postman_collection.json` y ejecútala con el *Collection Runner* (55 peticiones con verificaciones). Requiere el proyecto corriendo.
- **Pruebas funcionales:** casos y formato de evidencia en [`docs/pruebas-funcionales.md`](docs/pruebas-funcionales.md).

## Funcionalidades

| ID | Requerimiento | Dónde |
|---|---|---|
| RF-01 | Registro, inicio y cierre de sesión, recuperación de contraseña | `/login`, `/registro`, `/recuperar` |
| RF-02 | Perfil, moneda, tema claro/oscuro y umbral de alertas | `/perfil` |
| RF-03 | Registrar ingresos y gastos | `/movimientos/nuevo` |
| RF-04 | Consultar, filtrar, editar y eliminar movimientos | `/movimientos` |
| RF-05 | Categorías base (admin) y personales (usuario) | `/categorias`, `/admin` |
| RF-06 | Presupuestos mensuales globales o por categoría | `/presupuestos` |
| RF-07 | Metas de ahorro con aportes | `/metas` |
| RF-08 | Estadísticas por periodo y categoría; presupuesto, ingresos y gastos por mes del periodo | `/estadisticas` |
| RF-09 | Alertas al alcanzar el umbral configurable del presupuesto | Dashboard y `/presupuestos` |
| RF-10 | Retos de ahorro (opcional) | `/retos` |

## API REST (resumen)

Todas las rutas, salvo `/api/auth/**` y `/api/health`, requieren `Authorization: Bearer <token>`.

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/auth/register` · `/login` · `/logout` | Cuenta y sesión |
| POST | `/api/auth/forgot-password` · `/reset-password` | Recuperación de contraseña |
| GET/PUT | `/api/users/me` · PUT `/api/users/me/password` | Perfil y contraseña |
| GET/POST/PUT/DELETE | `/api/categories` | Categorías (base + personales) |
| GET/POST/PUT/DELETE | `/api/transactions` (filtros: `desde`, `hasta`, `tipo`, `categoryId`, `q`) | Movimientos |
| GET/POST/PUT/DELETE | `/api/budgets?mes=&anio=` | Presupuestos con consumo |
| GET | `/api/alerts?mes=&anio=` | Alertas de presupuesto |
| GET/POST/PUT/DELETE | `/api/goals` · `/api/goals/{id}/contributions` | Metas y aportes |
| GET | `/api/stats/summary?desde=&hasta=` · `/api/dashboard` | Estadísticas |
| GET/POST/DELETE | `/api/challenges` · `/mine` · `/{id}/join` · `/participations/{id}` | Retos |
| GET/POST/PUT/DELETE | `/api/admin/metrics` · `/categories` · `/challenges` | Solo administrador |

## Estructura del repositorio

```
.
├── backend/              Spring Boot (controller, service, repository, entity, dto, security…)
│   └── Dockerfile
├── frontend/             React + Vite (pages, components, api, context)
│   ├── Dockerfile
│   └── nginx.conf
├── database/schema.sql   Esquema de la base (tablas, FK, CHECK, índices); PostgreSQL lo ejecuta al crear el contenedor
├── docs/                 Arquitectura, diagrama ER y pruebas funcionales
├── postman/              Colección de pruebas de la API
├── docker-compose.yml
└── .env.example
```

Más detalle en [`docs/arquitectura.md`](docs/arquitectura.md) y [`docs/diagrama-er.md`](docs/diagrama-er.md).

## Solución de problemas

- **"port is already allocated":** otro programa usa el puerto. Cambia `FRONTEND_PORT`, `BACKEND_PORT` o `DB_PORT` en `.env`.
- **El backend se reinicia al arrancar:** espera a que PostgreSQL esté listo (el compose ya espera su *healthcheck*). Revisa `docker compose logs backend`.
- **Cambiaste credenciales de la BD y no conecta:** el volumen conserva la configuración anterior. Ejecuta `docker compose down -v` y vuelve a levantar.
- **Cambiaste `database/schema.sql` o una entidad y el backend no arranca (`Schema-validation`):** el esquema solo se crea con el volumen vacío y Hibernate valida que coincida con las entidades. Ajusta ambos para que coincidan y ejecuta `docker compose down -v` para recrear la base (los datos de demostración se vuelven a crear solos).
