-- =====================================================================
-- FinanZ - Esquema relacional (PostgreSQL 16)
-- ---------------------------------------------------------------------
-- Este script CREA la base: docker-compose lo monta en
-- /docker-entrypoint-initdb.d y PostgreSQL lo ejecuta la primera vez que
-- arranca con el volumen vacío. Hibernate no crea tablas: solo valida que
-- las entidades coincidan con este esquema (ddl-auto=validate).
-- Define claves primarias, foráneas, restricciones CHECK e índices.
-- El dinero se guarda como NUMERIC(15,2).
--
-- Si cambias este archivo, recrea la base: docker compose down -v
-- =====================================================================

CREATE TABLE users (
    id                  BIGSERIAL PRIMARY KEY,
    nombre              VARCHAR(100)  NOT NULL,
    email               VARCHAR(150)  NOT NULL UNIQUE,
    password_hash       VARCHAR(255)  NOT NULL,
    moneda              VARCHAR(3)    NOT NULL DEFAULT 'COP',
    tema                VARCHAR(10)   NOT NULL DEFAULT 'claro',
    umbral_alerta       INTEGER       NOT NULL DEFAULT 80 CHECK (umbral_alerta BETWEEN 10 AND 100),
    role                VARCHAR(10)   NOT NULL DEFAULT 'USER' CHECK (role IN ('USER', 'ADMIN')),
    reset_token         VARCHAR(100),
    reset_token_expira  TIMESTAMP,
    creado_en           TIMESTAMP     NOT NULL DEFAULT NOW()
);

-- Categorías base (es_default = true, sin dueño) y personales (user_id = dueño)
CREATE TABLE categories (
    id          BIGSERIAL PRIMARY KEY,
    nombre      VARCHAR(60)  NOT NULL,
    tipo        VARCHAR(10)  NOT NULL CHECK (tipo IN ('INGRESO', 'GASTO')),
    es_default  BOOLEAN      NOT NULL DEFAULT FALSE,
    color       VARCHAR(7),
    user_id     BIGINT REFERENCES users (id) ON DELETE CASCADE,
    CHECK ((es_default AND user_id IS NULL) OR (NOT es_default AND user_id IS NOT NULL))
);
CREATE INDEX idx_categories_user ON categories (user_id);

CREATE TABLE transactions (
    id           BIGSERIAL PRIMARY KEY,
    tipo         VARCHAR(10)    NOT NULL CHECK (tipo IN ('INGRESO', 'GASTO')),
    monto        NUMERIC(15, 2) NOT NULL CHECK (monto > 0),
    fecha        DATE           NOT NULL,
    descripcion  VARCHAR(255),
    user_id      BIGINT         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    category_id  BIGINT         NOT NULL REFERENCES categories (id)
);
CREATE INDEX idx_tx_user_fecha ON transactions (user_id, fecha);
CREATE INDEX idx_tx_category ON transactions (category_id);

-- category_id NULL = presupuesto global del mes
CREATE TABLE budgets (
    id            BIGSERIAL PRIMARY KEY,
    periodo_mes   INTEGER        NOT NULL CHECK (periodo_mes BETWEEN 1 AND 12),
    periodo_anio  INTEGER        NOT NULL,
    limite        NUMERIC(15, 2) NOT NULL CHECK (limite > 0),
    user_id       BIGINT         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    category_id   BIGINT REFERENCES categories (id)
);
CREATE INDEX idx_budget_user_periodo ON budgets (user_id, periodo_anio, periodo_mes);
-- Un presupuesto por usuario, periodo y categoría (y uno global por periodo)
CREATE UNIQUE INDEX uk_budget_categoria ON budgets (user_id, periodo_anio, periodo_mes, category_id) WHERE category_id IS NOT NULL;
CREATE UNIQUE INDEX uk_budget_global ON budgets (user_id, periodo_anio, periodo_mes) WHERE category_id IS NULL;

CREATE TABLE saving_goals (
    id              BIGSERIAL PRIMARY KEY,
    nombre          VARCHAR(100)   NOT NULL,
    monto_objetivo  NUMERIC(15, 2) NOT NULL CHECK (monto_objetivo > 0),
    fecha_limite    DATE           NOT NULL,
    estado          VARCHAR(12)    NOT NULL DEFAULT 'ACTIVA' CHECK (estado IN ('ACTIVA', 'COMPLETADA', 'CANCELADA')),
    user_id         BIGINT         NOT NULL REFERENCES users (id) ON DELETE CASCADE
);
CREATE INDEX idx_goals_user ON saving_goals (user_id);

CREATE TABLE goal_contributions (
    id       BIGSERIAL PRIMARY KEY,
    monto    NUMERIC(15, 2) NOT NULL CHECK (monto > 0),
    fecha    DATE           NOT NULL,
    nota     VARCHAR(255),
    goal_id  BIGINT         NOT NULL REFERENCES saving_goals (id) ON DELETE CASCADE
);
CREATE INDEX idx_contrib_goal ON goal_contributions (goal_id);

-- RF-10 (opcional): retos de ahorro
CREATE TABLE challenges (
    id              BIGSERIAL PRIMARY KEY,
    nombre          VARCHAR(100)   NOT NULL,
    descripcion     VARCHAR(255),
    tipo            VARCHAR(30)    NOT NULL CHECK (tipo IN ('AHORRAR_MONTO', 'LIMITAR_GASTO_CATEGORIA')),
    monto_objetivo  NUMERIC(15, 2) NOT NULL CHECK (monto_objetivo > 0),
    duracion_dias   INTEGER        NOT NULL CHECK (duracion_dias BETWEEN 1 AND 365),
    category_id     BIGINT REFERENCES categories (id),
    activo          BOOLEAN        NOT NULL DEFAULT TRUE
);

CREATE TABLE challenge_participations (
    id            BIGSERIAL PRIMARY KEY,
    user_id       BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    challenge_id  BIGINT NOT NULL REFERENCES challenges (id),
    fecha_inicio  DATE   NOT NULL,
    fecha_fin     DATE   NOT NULL,
    CONSTRAINT uk_participation UNIQUE (user_id, challenge_id, fecha_inicio),
    CHECK (fecha_fin >= fecha_inicio)
);
