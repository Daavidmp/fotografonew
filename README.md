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

### Contenido de demostración

Con el backend en marcha, `node scripts/seed-demo.mjs` crea y publica 6 clases, 6 retos, 7 referencias y el reto
del día, con imágenes y vídeos de libre uso (CC0 o dominio público; créditos en `scripts/seed-demo-CREDITOS.md`).
Es idempotente y entra con el administrador de desarrollo, así que solo sirve en local.

Después, `node scripts/seed-mock.mjs` rellena la app con actividad inventada: 9 alumnas, 3 correctores y 3 profesores,
correcciones en todos sus estados, chats, reservas, XP, rachas, insignias y notificaciones, con las fechas repartidas
en las últimas cuatro semanas, y con foto de perfil (caras CC0 servidas desde `frontend/public/demo/avatars`).
Se ejecuta una sola vez. Cuentas (contraseña `Demo123!` salvo la primera):

| Rol | Correo |
| --- | --- |
| Alumna de ejemplo (Premium, con de todo) | `prueba@photographynow.local` / `Prueba123!` |
| Alumna | `lucia.ferrer@demo.photographynow.local` (y 7 más en `@demo.photographynow.local`) |
| Corrector | `elena.prieto@`, `javier.molina@`, `nuria.sanz@demo.photographynow.local` |
| Profesor | `andres.vidal@`, `marta.solis@`, `raul.herrera@demo.photographynow.local` |
| Administrador | `admin@photographynow.local` / `Admin123!` |

### Cómo se conectan

- En desarrollo el navegador habla solo con Vite (`:5173`), que reenvía `/api` y `/ws` al backend (`:8080`). Mismo
  origen, así que no hay CORS que configurar. En producción, un proxy inverso (nginx) debe hacer lo mismo.
- **Sesión**: el backend firma un JWT de acceso (30 min) y entrega un token de refresco de un solo uso (30 días). El
  frontend guarda el de acceso en memoria y el de refresco en `localStorage`; renueva solo cuando recibe un 401.
- **Chat en tiempo real**: WebSocket en `/ws/chat`. Un navegador no puede enviar la cabecera `Authorization` al abrir un
  WebSocket, así que ofrece `["bearer", <token>]` como subprotocolo; el servidor acepta solo `bearer` y no devuelve el
  token. Si el socket se cierra (por ejemplo al caducar el token), el frontend renueva la sesión y reconecta.

## Publicar fuera de este PC (web en Netlify + backend aparte)

La web es estática y va en **Netlify**. El backend es un servidor Java siempre encendido con PostgreSQL y WebSocket,
cosas que Netlify no ejecuta: va en un alojamiento de contenedores (Render, Railway, Fly o un VPS) con su imagen
`backend/Dockerfile`.

**Backend en Render**: `render.yaml` (raíz) es un *Blueprint* que crea el servicio Docker y su PostgreSQL 16 y
rellena solo la base de datos y `JWT_SECRET`. En Render: *New > Blueprint*, elegir el repositorio y, cuando la pida,
escribir `ALLOWED_ORIGINS`. Las fotos se guardan en la propia base de datos (`STORAGE_TYPE=database`), así que no hace
falta ningún almacén aparte. En el plan gratuito el servicio se duerme tras 15 min sin uso y la base de datos (1 GB,
fotos incluidas) caduca a los 30 días.

Variables que usa el backend (en Render, las del Blueprint):

| Variable | Qué es |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | `prod` (sin él arranca el perfil `local`, con claves públicas) |
| `DB_URL` o `DB_HOST` + `DB_PORT` + `DB_NAME`; `DB_USER`, `DB_PASSWORD` | PostgreSQL 16 |
| `JWT_SECRET` | 32 bytes aleatorios en Base64 (`openssl rand -base64 32`); también firma los enlaces a las fotos |
| `STORAGE_TYPE` | `s3` (por defecto, SeaweedFS en local o cualquier S3) o `database` (fotos en PostgreSQL) |
| `S3_ENDPOINT`, `S3_REGION`, `S3_BUCKET`, `S3_ACCESS_KEY`, `S3_SECRET_KEY` | solo con `STORAGE_TYPE=s3`; el bucket tiene que existir |
| `PUBLIC_URL` | dirección pública del backend para los enlaces a fotos con `database`; en Render no hace falta (`RENDER_EXTERNAL_URL`) |
| `ALLOWED_ORIGINS` | dirección de la web, p. ej. `https://photography-now.netlify.app` (varias, separadas por comas; admite `*`) |
| `PORT` | la pone el alojamiento; por defecto 8080 |

La salud se consulta en `/actuator/health`.

**Web en Netlify**: conectar el repositorio; `netlify.toml` ya dice cómo compilar (carpeta `frontend`, Node 24,
pnpm). En *Site configuration > Environment variables* añadir `VITE_API_URL` con la dirección del backend
(p. ej. `https://photography-now-api.onrender.com`) y volver a desplegar: se lee al compilar.

**App de escritorio y móvil**: la web es una PWA. Desde Chrome o Edge (Windows, Mac, Android) sale el botón de
instalar en la barra de direcciones y en *Perfil > Ajustes*; en iPhone/iPad, Safari > Compartir > «Añadir a pantalla de
inicio». Se abre a pantalla completa con su icono y se actualiza sola en cada visita tras un despliegue. La API y el
chat nunca se guardan en caché.

## Pruebas

```bash
cd backend  && mvn verify        # unitarias + integración con Testcontainers (necesita Docker)
cd frontend && pnpm gates        # lint, formato, tipos, tests, arquitectura, código muerto, build
```

## Pendiente de integrar con un proveedor externo

Sin credenciales no se puede hacer: pasarela de pago real (las reservas quedan pendientes de pago hasta entonces),
notificaciones push reales (APNs/FCM) y alojamiento del vídeo de las clases.

Más detalle: `backend/README.md`, `backend/docs/architecture.md` y `frontend/CLAUDE.md`.
