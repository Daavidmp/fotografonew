# Photography Now

Aplicación para aprender fotografía: correcciones de tus fotos por correctores reales, clases grabadas, retos,
referencias para recrear, chat en directo, reservas con profesores, progreso (XP, nivel, racha) y planes.

```
backend/    Spring Boot 4 · Java 21 · arquitectura hexagonal · PostgreSQL · almacenamiento S3
frontend/   Vue 3 · Pinia · TypeScript · Vite · Tailwind (misma arquitectura que "vision")
```

## Arrancar todo en local

Requisitos: Docker, JDK 21+, Maven, Node 24 y pnpm 11 (`corepack enable`).

```bash
# 1. Base de datos y almacenamiento S3 de desarrollo (PostgreSQL en 5433, SeaweedFS en 8333)
cd backend && docker compose up -d

# 2. Backend en http://localhost:8080 (perfil local: claves públicas de desarrollo, nunca para producción)
mvn spring-boot:run

# 3. Frontend en http://localhost:5173
cd ../frontend && pnpm install && pnpm dev
```

Abre <http://localhost:5173>. Hay un administrador de desarrollo (solo en el perfil `local`, nunca en producción):
`admin@photographynow.local` / `Admin123!`.

### Cómo se conectan

- En desarrollo el navegador habla solo con Vite (`:5173`), que reenvía `/api` y `/ws` al backend (`:8080`). Mismo
  origen, así que no hay CORS que configurar. En producción, un proxy inverso (nginx) debe hacer lo mismo.
- **Sesión**: el backend firma un JWT de acceso (30 min) y entrega un token de refresco de un solo uso (30 días). El
  frontend guarda el de acceso en memoria y el de refresco en `localStorage`; renueva solo cuando recibe un 401.
- **Chat en tiempo real**: WebSocket en `/ws/chat`. Un navegador no puede enviar la cabecera `Authorization` al abrir un
  WebSocket, así que ofrece `["bearer", <token>]` como subprotocolo; el servidor acepta solo `bearer` y no devuelve el
  token. Si el socket se cierra (por ejemplo al caducar el token), el frontend renueva la sesión y reconecta.

## Pruebas

```bash
cd backend  && mvn verify        # unitarias + integración con Testcontainers (necesita Docker)
cd frontend && pnpm gates        # lint, formato, tipos, tests, arquitectura, código muerto, build
```

## Pendiente de integrar con un proveedor externo

Sin credenciales no se puede hacer: pasarela de pago real (las reservas quedan pendientes de pago hasta entonces),
notificaciones push reales (APNs/FCM) y alojamiento del vídeo de las clases.

Más detalle: `backend/README.md`, `backend/docs/architecture.md` y `frontend/CLAUDE.md`.
