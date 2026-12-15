# Base de datos de Photography Now

PostgreSQL 16, migraciones con Flyway (`src/main/resources/db/migration`).
41 tablas y 1 vista, agrupadas en 8 migraciones de esquema y 1 de datos de referencia.

## Cómo levantarla

```bash
docker compose up -d db     # PostgreSQL en localhost:5433, base photography_now
```

Usuario y contraseña de desarrollo: `photography` / `photography`.
Flyway aplicará las migraciones solo cuando exista la aplicación Spring Boot.

## Mapa de migraciones

| Migración | Contenido | Pantallas que alimenta |
|---|---|---|
| V1 identidad | usuarios, roles, login social, tokens, perfil de profesor | Acceso, Profesores |
| V2 planes | planes y suscripciones | Planes |
| V3 contenido | temas, clases, capítulos, progreso, favoritas | Clases, Reproductor |
| V4 correcciones | fotos, correcciones, marcas, sugerencias, chat | Subir foto, Corrección en directo |
| V5 retos y referencias | retos, consejos, entregas, referencias y guías | Retos, Referencias |
| V6 progreso | XP, niveles, insignias, racha | Inicio, Mi progreso |
| V7 reservas | huecos de disponibilidad y reservas | Profesores |
| V8 pagos y avisos | pagos, notificaciones, tokens push | Planes, campana |
| V9 datos de referencia | temas, niveles, planes, insignias | todas |

## Diagrama (relaciones principales)

```mermaid
erDiagram
    users ||--o{ user_roles : tiene
    users ||--o{ user_identities : "login social"
    users ||--o| staff_profiles : "si enseña o corrige"
    users ||--o{ subscriptions : contrata
    plans ||--o{ subscriptions : define

    users ||--o{ photos : sube
    photos ||--o{ corrections : "se corrige en"
    users ||--o{ corrections : "pide (student)"
    users ||--o{ corrections : "responde (corrector)"
    corrections ||--o{ correction_marks : "puntos del alumno"
    corrections ||--o{ correction_suggestions : "consejos del corrector"
    corrections ||--o| conversations : "chat de la corrección"
    conversations ||--o{ messages : contiene
    messages }o--o| lessons : "recomienda"

    topics ||--o{ lesson_topics : etiqueta
    lessons ||--o{ lesson_topics : tiene
    lessons ||--o{ lesson_chapters : "se divide en"
    users ||--o{ lesson_progress : avanza
    lessons ||--o{ lesson_progress : registra

    challenges ||--o{ challenge_tips : aconseja
    challenges ||--o{ challenge_submissions : recibe
    photos ||--o{ challenge_submissions : "foto del reto"
    challenges }o--o| lessons : "clase asociada"
    visual_references ||--o{ reference_guides : "cómo recrearla"
    visual_references ||--o{ reference_attempts : recibe

    users ||--o{ xp_events : acumula
    users ||--o{ user_badges : gana
    badges ||--o{ user_badges : otorga

    staff_profiles ||--o{ availability_slots : ofrece
    availability_slots ||--o| bookings : "se reserva en"
    users ||--o{ bookings : reserva
    bookings ||--o{ payments : "se paga con"
    subscriptions ||--o{ payments : "se paga con"
```

## Decisiones de diseño

- **UUID como clave primaria** (`gen_random_uuid()`): se pueden generar en el dominio sin pasar por la base de datos, lo que encaja con la arquitectura hexagonal. Excepción: `xp_events` usa un contador porque es un libro de movimientos interno.
- **Valores cerrados con `CHECK`, no con enums de PostgreSQL**: añadir un estado nuevo es un `ALTER` sencillo y no hay que tocar el tipo.
- **Reglas de negocio dentro de la base de datos** cuando son invariantes que nunca deben romperse, aunque falle el código:
  - una sola suscripción vigente por usuario;
  - un profesor no puede tener dos huecos que se solapen;
  - un hueco solo admite una reserva;
  - una corrección no puede ser en curso sin corrector, ni corregirse a uno mismo;
  - máximo 3 marcas por corrección;
  - un pago es de una suscripción o de una reserva, no de ambas.
- **El XP se suma, no se guarda**: `xp_events` es un libro de movimientos con `UNIQUE (usuario, origen, id de origen)`, así un mismo logro no suma dos veces. El nivel sale de la vista `user_progress`.
- **Roles en una tabla aparte** (`user_roles`): una misma persona puede ser corrector e instructor.
- **Rachas** salen de `activity_days` (un registro por día con actividad).
- **Contraseñas y tokens**: solo se guarda el hash. Los tokens de refresco y de un solo uso van como SHA-256.
- **Fotos**: la base de datos guarda la clave del archivo (`storage_key`), no el archivo. El almacén de objetos (S3 u otro) se decide aparte.
- **Presencia "En directo"** del corrector no se guarda en la base de datos: es estado efímero que vivirá en memoria o en Redis.

## Pendiente de decidir (no bloquea)

- **Precios**: `plans.monthly_price_cents` y `yearly_price_cents` están a `NULL` porque la monetización no está definida. Lo mismo `staff_profiles.session_price_cents`.
- **Prueba gratuita de Premium**: sembrada en 7 días como valor provisional.
- **Cuota gratuita**: 1 corrección al mes, tomada de la maqueta de Planes.
- **Umbrales de nivel** (0, 300, 800, 1600, 3000, 5000 XP): elegidos para que 1.280 XP sea el nivel 3 y el siguiente empiece en 1.600, como en la maqueta.
- **Anuncios** (plan gratuito): no hay tablas; dependen del proveedor que se elija.

## Relación con la arquitectura hexagonal

Este esquema es del **adaptador de persistencia**, no del dominio. Las entidades de dominio no conocerán estas tablas: los puertos de salida (`*Repository`) se definirán en el dominio y los adaptadores JPA los implementarán mapeando entre entidades de dominio y entidades JPA. Cambiar el esquema no debe obligar a tocar el dominio.
