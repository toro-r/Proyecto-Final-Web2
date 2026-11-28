# Diagrama entidad-relación – FinanZ

El diagrama se escribe en Mermaid (GitHub y VS Code con la extensión *Markdown Preview Mermaid Support* lo dibujan automáticamente). El DDL que crea la base está en [`database/schema.sql`](../database/schema.sql) (PostgreSQL lo ejecuta al crear el contenedor).

```mermaid
erDiagram
    USERS ||--o{ TRANSACTIONS : registra
    USERS ||--o{ BUDGETS : define
    USERS ||--o{ SAVING_GOALS : crea
    USERS ||--o{ CATEGORIES : "crea (personales)"
    USERS ||--o{ CHALLENGE_PARTICIPATIONS : participa
    CATEGORIES ||--o{ TRANSACTIONS : clasifica
    CATEGORIES |o--o{ BUDGETS : "limita (null = global)"
    CATEGORIES |o--o{ CHALLENGES : "aplica a"
    SAVING_GOALS ||--o{ GOAL_CONTRIBUTIONS : recibe
    CHALLENGES ||--o{ CHALLENGE_PARTICIPATIONS : tiene

    USERS {
        bigint id PK
        varchar nombre
        varchar email UK
        varchar password_hash
        varchar moneda
        varchar tema
        int umbral_alerta
        varchar role "USER | ADMIN"
        timestamp creado_en
    }
    CATEGORIES {
        bigint id PK
        varchar nombre
        varchar tipo "INGRESO | GASTO"
        boolean es_default
        varchar color
        bigint user_id FK "null si es base"
    }
    TRANSACTIONS {
        bigint id PK
        varchar tipo "INGRESO | GASTO"
        numeric monto "NUMERIC(15,2) > 0"
        date fecha
        varchar descripcion
        bigint user_id FK
        bigint category_id FK
    }
    BUDGETS {
        bigint id PK
        int periodo_mes
        int periodo_anio
        numeric limite "NUMERIC(15,2) > 0"
        bigint user_id FK
        bigint category_id FK "null = global"
    }
    SAVING_GOALS {
        bigint id PK
        varchar nombre
        numeric monto_objetivo
        date fecha_limite
        varchar estado "ACTIVA | COMPLETADA | CANCELADA"
        bigint user_id FK
    }
    GOAL_CONTRIBUTIONS {
        bigint id PK
        numeric monto
        date fecha
        varchar nota
        bigint goal_id FK
    }
    CHALLENGES {
        bigint id PK
        varchar nombre
        varchar tipo "AHORRAR_MONTO | LIMITAR_GASTO_CATEGORIA"
        numeric monto_objetivo
        int duracion_dias
        bigint category_id FK
        boolean activo
    }
    CHALLENGE_PARTICIPATIONS {
        bigint id PK
        bigint user_id FK
        bigint challenge_id FK
        date fecha_inicio
        date fecha_fin
    }
```

## Notas del modelo

| Decisión | Motivo |
|---|---|
| `NUMERIC(15,2)` en BD y `BigDecimal` en Java para todo monto | Regla de negocio: nunca punto flotante binario. |
| `categories.user_id` nulo para categorías base | Las base las gestiona el administrador y las ven todos; las personales solo su dueño. |
| `budgets.category_id` nulo = presupuesto global | RF-06 pide límites globales o por categoría en el mismo modelo. |
| El avance de una meta no se guarda | Se calcula como `suma(aportes) / monto_objetivo`, con tope visual de 100 %, para que nunca quede desactualizado. |
| Índice `(user_id, fecha)` en `transactions` | Las consultas siempre filtran por usuario y periodo (listados, estadísticas, presupuestos). |
| `challenges` y `challenge_participations` | Extensión opcional RF-10. El progreso se calcula a partir de los movimientos del periodo del reto. |
