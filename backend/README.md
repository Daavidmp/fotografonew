# Photography Now · Backend

API de la aplicación Photography Now: correcciones de fotos en directo, clases grabadas, retos y reservas con profesores.

Spring Boot 4.2 · Java 21 · PostgreSQL 16 · Flyway · arquitectura hexagonal.

## Arrancar en local

```bash
docker compose up -d db s3   # PostgreSQL en localhost:5433 y almacén de fotos S3 en localhost:8333
mvn spring-boot:run          # API en http://localhost:8080 (Flyway crea el esquema; el bucket se crea solo en perfil local)
```

La primera vez, Docker descarga la imagen del almacén (SeaweedFS, ~1,1 GB).

**Usuario administrador de desarrollo** (se crea solo al arrancar en perfil `local`):

| Correo | Contraseña | Roles |
|---|---|---|
| `admin@photographynow.local` | `Admin123!` | `ADMIN`, `STUDENT` |

Esta clave es pública (está en el repositorio), por eso el usuario solo existe en el perfil `local`: en `prod` no se crea. Si algún día hay un entorno compartido o de pruebas accesible desde fuera, no uses el perfil `local` en él.

Comprobación rápida: `http://localhost:8080/actuator/health`

## API de identidad

| Método y ruta | Acceso | Qué hace |
|---|---|---|
| `POST /api/auth/register` | público | crea una cuenta de alumno. Devuelve `201` con el usuario |
| `POST /api/auth/login` | público | devuelve `accessToken`, `refreshToken` y sus caducidades |
| `POST /api/auth/refresh` | público (lleva su token) | cambia un `refreshToken` por una sesión nueva |
| `POST /api/auth/logout` | público (lleva su token) | cierra la sesión de ese dispositivo (`204`) |
| `GET /api/me` | con token | perfil de quien hace la petición |
| `GET /actuator/health` | público | estado de la aplicación |

## API de fotos

| Método y ruta | Qué hace |
|---|---|
| `POST /api/photos` | sube una foto (`multipart/form-data`, campo `file`). Devuelve `201` con sus datos |
| `GET /api/photos/{id}` | datos de la foto y un `url` temporal (10 min) para descargarla |
| `DELETE /api/photos/{id}` | borra la foto y su archivo (`204`) |

- Solo **JPEG y PNG**, hasta **25 MB** y 100 megapíxeles. El tipo se averigua por el contenido, no por el nombre ni por lo que declare el cliente. Las fotos HEIC del iPhone hay que convertirlas a JPEG en la app antes de subirlas.
- Cada persona solo ve y borra **sus** fotos. Pedir la de otra devuelve `404`, igual que una que no existe.
- El bucket es **privado**: el archivo solo se descarga con el enlace temporal firmado. Pasados los 10 minutos hay que volver a pedir `GET /api/photos/{id}`.
- Errores: `415` no es una imagen válida, `413` supera 25 MB, `404` foto no encontrada.

```bash
curl -X POST localhost:8080/api/photos -H "Authorization: Bearer $TOKEN" -F "file=@foto.jpg"
```

## API de correcciones

Una alumna pide que le corrijan una foto; un corrector la coge de la cola y la completa con sugerencias. Al coger una corrección se abre un chat entre las dos personas (ver más abajo).

| Método y ruta | Quién | Qué hace |
|---|---|---|
| `POST /api/corrections` | cualquiera | pide una corrección. `201` |
| `GET /api/corrections/mine?page=&size=` | cualquiera | mis peticiones, de la más reciente a la más antigua |
| `GET /api/corrections/queue?page=&size=` | corrector, admin | peticiones sin coger, de la más antigua a la más reciente |
| `GET /api/corrections/{id}` | alumna autora, corrector, admin | detalle con enlace temporal a la foto |
| `POST /api/corrections/{id}/accept` | corrector, admin | la coge. `200` |
| `POST /api/corrections/{id}/complete` | el corrector que la lleva | entrega sugerencias y, si quiere, un recorte. `200` |
| `POST /api/corrections/{id}/cancel` | alumna autora | la retira mientras nadie la haya cogido. `204` |

Cuerpo de `POST /api/corrections`:

```json
{
  "photoId": "…",
  "topics": ["FRAMING", "LIGHT"],
  "marks": [{"x": 62.5, "y": 40}, {"x": 20, "y": 70}],
  "note": "Quiero que el cielo destaque más"
}
```

- `topics` (opcional): `FRAMING, LIGHT, FOCUS, COLOR, RETOUCH, EXPOSURE, ISO, APERTURE, SHUTTER, COMPOSITION, POSTPRODUCTION`. Vacío = "no lo sé".
- `marks` (opcional): hasta **3** puntos; `x` e `y` son porcentajes (0 a 100) del ancho y alto de la foto.
- `note` (opcional): hasta 500 caracteres.

Cuerpo de `POST /api/corrections/{id}/complete`:

```json
{
  "suggestions": [
    {"title": "Mueve el encuadre a la derecha", "detail": "Así el pico queda en un tercio", "x": 38, "y": 46.5},
    {"title": "Baja un punto la exposición"}
  ],
  "crop": {"x": 44, "y": 12, "width": 50, "height": 64}
}
```

- `suggestions`: de **1 a 10**, numeradas por su orden (el "1", "2", "3" que ve la alumna). `title` es obligatorio (hasta 160 caracteres); `detail` es opcional (hasta 1000); `x` e `y` señalan un punto de la foto y van **juntas o ninguna**.
- `crop` (opcional): rectángulo en porcentajes con origen arriba a la izquierda; tiene que caber dentro de la foto.
- Solo la completa el corrector que la lleva, y **solo una vez**: entregarla otra vez da `409` y se conserva la primera entrega. Si se envía varias veces a la vez (doble toque, reintento de red), queda guardada una sola.
- Una corrección completa ya no se puede cancelar. Al pedirla (`GET /api/corrections/{id}`), la alumna recibe `suggestions`, `crop` y `completedAt`.

Estados: `REQUESTED` → `IN_PROGRESS` → `COMPLETED`; la alumna puede pasar a `CANCELLED` solo desde `REQUESTED`.

Errores: `400` datos no válidos, `403` no eres corrector, es tu propia foto o la lleva otra persona, `404` no existe o no puedes verla, `409` otro corrector se adelantó o ya no está disponible, `422` la foto no existe, está borrada o no es tuya.

- Si dos correctores cogen la misma a la vez, **solo uno gana** (`200`) y el otro recibe `409`. Lo mismo si la alumna cancela justo cuando la cogen.
- Ver una petición ajena da `404`, no `403`. Un corrector puede ver las que están sin coger; una vez cogida, solo el corrector asignado.
- Los roles `CORRECTOR` y `ADMIN` viajan en el token. Para tener un corrector de pruebas hay que concederle el rol (caso de uso `GrantRole`); el administrador de desarrollo ya puede corregir.

**Sesiones.** El `accessToken` (JWT, 30 minutos) se envía en `Authorization: Bearer <accessToken>`.
Cuando caduca, el cliente llama a `/api/auth/refresh` con el `refreshToken` (30 días) y recibe **dos tokens nuevos**:
el de refresco es de un solo uso y hay que guardar el nuevo, sustituyendo al anterior (rotación).
Si un token ya usado vuelve a presentarse se asume que fue robado y se cierran todas las sesiones de esa persona.
El cliente móvil debe guardarlo en el llavero seguro del dispositivo (Keychain / Keystore), no en almacenamiento normal.

Los errores salen en formato ProblemDetail (RFC 9457): `400` datos no válidos, `401` credenciales, token o sesión incorrectos, `409` correo ya registrado.

```bash
curl -X POST localhost:8080/api/auth/register -H 'Content-Type: application/json' \
  -d '{"email":"ana@mail.com","password":"clave-segura-1","displayName":"Ana"}'
curl -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"ana@mail.com","password":"clave-segura-1"}'
```

## API de chat

Hay dos tipos de conversación (`kind`): `CORRECTION`, que se abre sola cuando un corrector coge una corrección, y `DIRECT`, que se puede abrir **en cualquier momento**, sin ninguna corrección de por medio.

| Método y ruta | Qué hace |
|---|---|
| `GET /api/conversations?page=&size=` | mis chats con último mensaje y `unread` (sin leer), el más reciente primero |
| `POST /api/conversations` `{"userId": "…"}` | abre (o devuelve, si ya existe) el chat directo con esa persona. `200` |
| `GET /api/conversations/by-correction/{correctionId}` | el chat de una corrección |
| `GET /api/conversations/{id}/messages?before=&size=` | mensajes, del más reciente al más antiguo; `before` = id del último que ya tienes |
| `POST /api/conversations/{id}/messages` | envía un texto o una foto. `201` |
| `POST /api/conversations/{id}/read` | marca la conversación como leída |

- **Chat directo**: solo se abre si **al menos una de las dos personas es del equipo** (corrector, instructor o admin). Dos alumnas no pueden abrirse un chat entre ellas (`403`), para evitar mensajes no deseados. Con una misma persona o con una cuenta suspendida/inexistente: `400` y `404`. Es idempotente y simétrico: A→B y B→A devuelven el mismo chat, incluso si se abren a la vez (lo garantiza un índice único en la base de datos).
- Solo participan las dos personas; para cualquier otra, la conversación "no existe" (`404`).
- **Emojis**: se guardan y devuelven tal cual (UTF-8, incluidos tonos de piel, familias y banderas). El límite de 2000 caracteres cuenta caracteres reales: un 😀 cuenta como 1. El teclado de emojis lo pone la app cliente.
- **Capturas y fotos**: se suben antes con `POST /api/photos` (mismas validaciones: JPEG/PNG, 25 MB) y después se envían indicando su id:

```json
{"photoId": "…", "body": "Así me sale en pantalla"}
```

  `body` es el pie de foto y es opcional. Solo se puede adjuntar una foto **propia** (`422` si es de otra persona, no existe o está borrada). Al leer, cada mensaje de imagen trae `photo: {id, url, expiresAt}` con un enlace temporal; si quien la envió la borró después, el mensaje se queda sin `photo`. En la lista de chats el último mensaje no lleva enlace.

### Tiempo real (WebSocket)

`ws://host/ws/chat`, con el mismo `Authorization: Bearer <accessToken>` en el apretón de manos (sin token válido, `401`). El servidor avisa de cada mensaje nuevo a las dos personas de la conversación (también a los otros dispositivos de quien lo envió):

```json
{"type":"message.created","conversationId":"…","message":{"id":"…","senderId":"…","kind":"TEXT","body":"…","photo":null,"createdAt":"…"}}
```

- **Solo el servidor habla**: los mensajes se siguen enviando por `POST /api/conversations/{id}/messages`; lo que el cliente escriba por el socket se ignora.
- Es un **aviso, no una garantía**: al abrir la app o reconectar, ponte al día con `GET /api/conversations` (`unread`) y `…/messages`.
- El socket se cierra cuando caduca el token de acceso (30 min): renueva con `/api/auth/refresh` y reconecta. Máximo 5 conexiones por persona (se cierra la más antigua).
- Los sockets viven en memoria de cada instancia. Con varias instancias del servidor hará falta un bus (Redis pub/sub) entre ellas.

## API de perfiles

`GET /api/users?ids=a,b,c` (de 1 a 50 ids, requiere token) devuelve `[{id, displayName, staff, active}]` de las personas que existan; los ids desconocidos se omiten. No expone correo ni roles concretos. Sirve para pintar nombres en chats y correcciones con una sola llamada.

## Resto de la API

Todas las rutas exigen token. Los detalles de cada una están en el código del controlador de su contexto.

| Contexto | Rutas principales |
|---|---|
| Planes | `GET /api/plans`, `GET/POST /api/subscriptions[/me]`, `POST /api/subscriptions/me/cancel`. El plan gratuito permite 1 corrección al mes (`402` al agotarla); Premium no tiene límite. |
| Clases | `GET /api/lessons`, `/{id}`, `PUT /{id}/progress`, `POST /{id}/complete` (100 XP), favoritos, `continue`, `GET /api/topics`. Gestión: `/api/instructor/lessons`. Las clases premium se ven bloqueadas (`locked`, sin `videoUrl`) sin Premium. |
| Retos | `GET /api/challenges`, `/daily`, `POST /{id}/submissions` (XP del reto), `GET /submissions/mine`. Gestión: `/api/admin/challenges`. |
| Referencias | `GET /api/references`, `/{id}`, favoritos, `POST /{id}/attempts` (50 XP). Gestión: `/api/admin/references`. |
| Progreso | `GET /api/progress/me` (XP, nivel, racha, insignias), `GET /api/progress/me/xp`. El XP lo conceden otros contextos, no hay ruta para ganarlo. |
| Profesores y reservas | `PUT/GET /api/staff/me`, `/api/staff/me/slots`, `GET /api/teachers[/{id}]`, `POST /api/bookings`, `/{id}/cancel|complete|no-show`, `PUT /{id}/meeting-url`. |
| Pagos | `GET /api/payments/mine`. **No hay ruta para confirmar pagos** (sería un agujero): lo hará el webhook del proveedor. |
| Notificaciones | `GET /api/notifications`, `/unread-count`, `POST /{id}/read`, `/read-all`, `PUT/DELETE /api/devices`. |

**Pendiente de integrar con un proveedor externo** (sin credenciales no se puede): la pasarela de pago real (Stripe/Apple/Google) con su webhook y verificación de firma, el envío push real (APNs/FCM; ahora solo se registra en el log) y el alojamiento del vídeo de las clases (las URLs son externas).

## Configuración

| Variable | Para qué | Por defecto |
|---|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | base de datos | la de `docker-compose.yml` |
| `JWT_SECRET` | clave que firma los tokens (Base64, mínimo 32 bytes) | **solo en el perfil `local`** |
| `S3_ENDPOINT`, `S3_REGION`, `S3_BUCKET`, `S3_ACCESS_KEY`, `S3_SECRET_KEY` | almacén de fotos (cualquier servicio compatible con S3) | **solo en el perfil `local`** |
| `SPRING_PROFILES_ACTIVE` | perfil | `local` |

En producción: `SPRING_PROFILES_ACTIVE=prod`, `JWT_SECRET` propio (`openssl rand -base64 32`) y las variables `S3_*`.
Sin ellos la aplicación se niega a arrancar. Los secretos de `application-local.yml` son públicos y no sirven fuera de tu máquina.

### Elegir proveedor de almacenamiento

Como el código habla el protocolo S3, cambiar de proveedor es solo cambiar variables. Crea un bucket **privado** y una clave con acceso solo a él:

| Proveedor | `S3_ENDPOINT` | `S3_REGION` |
|---|---|---|
| Cloudflare R2 | `https://<id-de-cuenta>.r2.cloudflarestorage.com` | `auto` |
| Backblaze B2 | `https://s3.<región>.backblazeb2.com` | la región del bucket |
| AWS S3 | vacío | por ejemplo `eu-central-1` |

Para usuarios en la UE, elige jurisdicción o región europea. Tanto R2 como B2 ofrecen 10 GB gratis; comprueba en su página las condiciones vigentes y si piden tarjeta al registrarte.

## Tests

```bash
mvn test       # rápidos, sin Docker: dominio, casos de uso y reglas de arquitectura (67 tests)
mvn verify     # añade los *IT con PostgreSQL real: esquema y API completa (necesita Docker, 35 tests)
```

## Documentación

- [Base de datos](docs/database.md): esquema, decisiones y pendientes.
- [Arquitectura](docs/architecture.md): capas, reglas de dependencias, SOLID y estrategia de tests.
