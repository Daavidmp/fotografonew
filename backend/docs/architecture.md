# Arquitectura del backend

Spring Boot 4.2 · Java 21 · Maven · PostgreSQL 16 + Flyway.
Arquitectura hexagonal (puertos y adaptadores), organizada **por contexto** y, dentro de cada uno, por capas.

## Estructura de paquetes

```
com.photographynow
├── PhotographyNowApplication        arranque: aquí se ensambla todo
└── <contexto>                       identity, corrections, learning, challenges, progress, booking, billing
    ├── domain                       Java puro: entidades, objetos de valor, reglas, excepciones de dominio
    ├── application
    │   ├── port.in                  casos de uso (interfaces que llaman los adaptadores de entrada)
    │   ├── port.out                 lo que la aplicación necesita del exterior (repositorios, almacén de fotos, reloj, pagos…)
    │   └── service                  implementa port.in usando port.out; aquí van las transacciones
    └── infrastructure
        ├── adapter.in.web           controladores REST, DTOs de petición/respuesta
        └── adapter.out.persistence  entidades JPA, repositorios Spring Data, mapeadores
```

Los contextos coinciden con los grupos de tablas de `docs/database.md`.

## Regla de dependencias

```
infrastructure  ──►  application  ──►  domain
 (adaptadores)       (casos de uso)    (reglas)
```

Las dependencias solo apuntan hacia dentro. El dominio no conoce a nadie.
Estas reglas **se comprueban en cada build** con `ArchitectureTest` (ArchUnit):

| Regla | Por qué |
|---|---|
| El dominio no depende de `application` ni `infrastructure` | las reglas de negocio no cambian porque cambie el framework |
| El dominio no usa Spring, JPA, Jakarta Validation, Jackson ni Hibernate | el dominio se prueba con JUnit puro, sin arrancar nada |
| `application` no depende de `infrastructure` | los casos de uso no saben si los llama REST o un listener |
| `application` no usa Spring Web, Spring Data, JPA ni Hibernate | ídem para la persistencia y la web |
| Los puertos (`port.in`, `port.out`) son interfaces | son contratos, no implementaciones |
| Los adaptadores de entrada y de salida no se conocen entre sí | hablan siempre a través de la aplicación |
| Nada de `@Autowired` en campos | todo se inyecta por constructor |

## SOLID en este diseño

- **S · Una sola responsabilidad.** Un caso de uso por interfaz de `port.in` (`SubmitCorrectionUseCase`, no un `CorrectionService` con veinte métodos). Un controlador por recurso. Un mapeador por traducción.
- **O · Abierto/cerrado.** Para soportar otro proveedor de pagos o de almacenamiento se añade un adaptador nuevo que implemente el puerto; no se toca la aplicación.
- **L · Sustitución de Liskov.** Cualquier implementación de un puerto de salida es intercambiable, de ahí que los tests de los servicios usen implementaciones en memoria en vez de mocks.
- **I · Segregación de interfaces.** Puertos pequeños y específicos (`LoadCorrectionPort`, `SaveCorrectionPort`) en lugar de un repositorio gigante.
- **D · Inversión de dependencias.** La aplicación define los puertos y la infraestructura los implementa. Es lo que hace que la flecha apunte hacia dentro.

## Convenciones

- **Entidades de dominio ≠ entidades JPA.** Cada adaptador de persistencia tiene sus propias entidades `*JpaEntity` y un mapeador hacia/desde el dominio. Cuesta unas clases más y evita que Hibernate contamine las reglas de negocio.
- **Transacciones** en los servicios de `application` (`@Transactional`), nunca en controladores ni en el dominio.
- **Errores**: el dominio lanza excepciones propias (`CorrectionAlreadyAssigned`); el adaptador web las traduce a códigos HTTP en un único `@RestControllerAdvice`.
- **Validación**: la sintaxis (campos obligatorios, formato) en el DTO de entrada; las reglas de negocio, en el dominio.
- **Identificadores**: UUID generados en el dominio, sin esperar a la base de datos.
- **Hora**: se inyecta un `Clock`, nunca `Instant.now()` directo; así los tests controlan el tiempo.

## Estrategia de tests

| Qué | Cómo | Velocidad |
|---|---|---|
| Reglas de dominio | JUnit puro | milisegundos |
| Casos de uso (`service`) | JUnit con implementaciones en memoria de los puertos de salida | milisegundos |
| Adaptador de persistencia | Testcontainers con PostgreSQL real y las migraciones reales | segundos |
| Adaptador web | `@WebMvcTest` con el caso de uso simulado | rápido |
| Arquitectura | `ArchitectureTest` | rápido |
| Esquema SQL | `DatabaseMigrationsIT` | segundos |

`mvn test` ejecuta lo rápido. `mvn verify` añade los `*IT` y necesita Docker.

## Referencia: el contexto `identity`

Es la primera rebanada completa y sirve de plantilla para las siguientes.

```
identity
├── domain                 User, RefreshToken, Email, RawPassword, UserId, Role… + excepciones de dominio
├── application
│   ├── port.in            RegisterUser · AuthenticateUser · RefreshSession · Logout · GetUserProfile (UseCase)
│   ├── port.out           LoadUserPort · SaveUserPort · Save/Load/RevokeRefreshTokenPort
│   │                      PasswordHasher · TokenIssuer · RefreshTokenCodec · SessionPolicy
│   └── service            un servicio por caso de uso + SessionIssuer (lo comparten login y renovación)
│                          (visibilidad de paquete: nadie los usa directamente)
└── infrastructure
    ├── adapter.in.web         AuthController · UserController · DTOs · IdentityExceptionHandler
    ├── adapter.out.persistence UserPersistenceAdapter · RefreshTokenPersistenceAdapter (+ entidades JPA y mapeadores)
    └── adapter.out.security    BcryptPasswordHasher · JwtTokenIssuer · SecureRefreshTokenCodec · ConfiguredSessionPolicy
```

Cosas que conviene saber:

- **Los servicios son privados al paquete.** Solo se conocen a través de su interfaz de `port.in`, que es lo que inyectan los controladores.
- **Las reglas de negocio están en el dominio** (formato del correo, mínimo 8 caracteres de contraseña, máximo 72 bytes por BCrypt). El DTO web solo comprueba que los campos lleguen.
- **El login no revela qué correos existen**: correo desconocido, correo mal formado, cuenta suspendida y contraseña incorrecta dan el mismo `401`, y el servicio compara un hash falso cuando la cuenta no existe para que tarde lo mismo.
- **Correo repetido en altas simultáneas**: la comprobación "¿existe?" no basta con dos peticiones a la vez. El índice único de la base de datos frena la segunda y el adaptador de persistencia traduce el error a `EmailAlreadyRegisteredException`.

## Contexto `photos`

Subir, ver y borrar fotos propias. Misma estructura que `identity`, y las reglas de arquitectura lo comprueban (incluido que **los dos contextos no se conocen entre sí**).

```
photos
├── domain         Photo, PhotoId, ImageInfo, ImageFormat + excepciones   (el dueño es un UUID, no un tipo de identity)
├── application
│   ├── port.in    UploadPhotoUseCase · GetPhotoUseCase · DeletePhotoUseCase
│   ├── port.out   LoadPhotoPort · SavePhotoPort · PhotoFileStore · PhotoUrlSigner · ImageInspector
│   └── service    un servicio por caso de uso
└── infrastructure
    ├── adapter.in.web           PhotoController · DTOs · PhotosExceptionHandler
    ├── adapter.out.persistence  PhotoPersistenceAdapter (JPA)
    ├── adapter.out.storage      S3PhotoFileStore · S3PhotoUrlSigner (AWS SDK v2)
    └── adapter.out.imaging      ImageIoImageInspector
```

- **Los archivos no están en la base de datos**: viven en un almacén de objetos compatible con S3; la tabla `photos` solo guarda la clave (`photos/<dueño>/<id>.jpg`, sin el nombre original del archivo).
- **Nunca se confía en el cliente**: el formato se detecta por los bytes de cabecera y las dimensiones se leen sin decodificar los píxeles (defensa contra "bombas de descompresión": un PNG diminuto que declara 400 megapíxeles se rechaza).
- **Orden de subida**: primero el archivo, luego la fila. Si guardar la fila falla, se borra el archivo. `UploadPhotoService` no es transaccional a propósito para no retener una conexión de base de datos mientras se sube a la nube.
- **Enlaces firmados**: el bucket es privado y la API entrega un enlace temporal (10 min). La firma se calcula en local, sin llamar al almacén.
- **Pedir la foto de otro da `404`, no `403`**, para no revelar qué identificadores existen.
- **Borrado**: se marca la fila (`deleted_at`) y se borra el archivo. Si el almacén falla, la foto ya no aparece para el usuario y el archivo queda huérfano para una limpieza periódica.

**Aún no** están: lectura de datos EXIF (la columna `exif` existe), eliminación de la ubicación GPS, miniaturas, subida directa al almacén con URL firmada de escritura (necesaria con muchos usuarios), listado de "mis fotos" ni cuotas por usuario.

## Contexto `corrections`

Pedir una corrección de una foto y que un corrector la coja. Es el primer contexto que **necesita datos de otro** (la foto), y por eso fija cómo se hace.

```
corrections
├── domain         Correction (agregado), Mark, Topic, CorrectionStatus + excepciones
├── application
│   ├── port.in    Request · Get · ListMine · ListQueue · Accept · Cancel (UseCase)
│   ├── port.out   Load/Save/AssignCorrector/CancelCorrectionPort · CorrectionPhotosPort
│   └── service    un servicio por caso de uso
└── infrastructure
    ├── adapter.in.web           CorrectionController · DTOs · CorrectionsExceptionHandler
    ├── adapter.out.persistence  CorrectionPersistenceAdapter (JPA: corrections, correction_topics, correction_marks)
    └── adapter.out.photos       CorrectionPhotosAdapter  ← único punto que toca el contexto de fotos
```

### Cómo se comunican dos contextos

- `corrections` define lo que necesita en su puerto `CorrectionPhotosPort` ("¿es esta foto tuya?", "dame un enlace"), con **sus propios tipos** (`PhotoLink`).
- Un adaptador de salida (`CorrectionPhotosAdapter`) lo implementa llamando al puerto de consulta **público** de fotos, `PhotoLookupUseCase`. No está expuesto por HTTP.
- `ArchitectureTest` lo vigila: `corrections` solo puede tocar `photos` desde `adapter.out.photos` y solo su puerto público (nunca sus servicios ni su infraestructura); ningún otro contexto puede depender de `corrections`.
- Las personas se referencian por `UUID`, no por tipos de `identity`. Los roles llegan en el token y se convierten en un `Actor(userId, corrector, admin)` en el adaptador web: el dominio de correcciones ni sabe que existe un enum `Role`.

**Lección (la encontró un test de integración):** un puerto pensado para ser llamado desde otro contexto **no debe lanzar excepciones para casos normales** (como "la foto ya no existe"). Si la excepción sale de un método `@Transactional`, la transacción compartida queda marcada como "solo rollback" **aunque quien llama la atrape**, y todo falla al confirmar con `UnexpectedRollbackException`. Por eso `PhotoLookupUseCase` devuelve `Optional`.

### Tres operaciones atómicas

Coger, cancelar y completar una corrección compiten entre sí, con otros correctores y con reintentos del propio cliente. Ninguna se resuelve con "leer y luego escribir":

- `AssignCorrectorPort.assignIfRequested`: `UPDATE ... SET corrector, status = IN_PROGRESS WHERE id = ? AND status = 'REQUESTED'`.
- `CancelCorrectionPort.cancelIfRequested`: `UPDATE ... SET status = CANCELLED WHERE id = ? AND student_id = ? AND status = 'REQUESTED'`.
- `CompleteCorrectionPort.completeIfInProgress`: `UPDATE ... SET status = COMPLETED, completed_at, crop_* WHERE id = ? AND corrector_id = ? AND status = 'IN_PROGRESS'`, y **solo si devolvió 1** se insertan las sugerencias (en la misma transacción). Así una entrega repetida no duplica ni mezcla sugerencias.

La base de datos devuelve cuántas filas cambió; solo quien recibe `1` ha ganado. El caso de uso hace antes las comprobaciones de negocio (propia foto, ya cogida, la lleva otro, sin sugerencias) para dar el mensaje de error correcto, pero **la decisión definitiva es el `UPDATE`**. Hay tests con hilos reales: 8 correctores a la vez, aceptar contra cancelar, y 6 entregas simultáneas de la misma corrección.

**Nota de persistencia:** `CorrectionJpaEntity` tiene tres colecciones (temas, marcas, sugerencias). Cada una lleva `@Fetch(FetchMode.SELECT)`: sin eso, Hibernate intenta traer dos listas en un único `JOIN` y falla con `MultipleBagFetchException`. `@BatchSize` evita una consulta por fila al listar.

### Chat (`chat`)

Misma estructura hexagonal. Habla con otros dos contextos, siempre por un adaptador de salida propio y su puerto público:

- `adapter.out.directory` → `identity.UserDirectoryUseCase` (¿existe?, ¿está activa?, ¿es del equipo?).
- `adapter.out.photos` → `photos.PhotoLookupUseCase` (¿es tuya esta foto?, enlace temporal).
- `corrections` es quien llama al chat (`OpenCorrectionConversationUseCase`), nunca al revés.

`ArchitectureTest` vigila las tres reglas (`chat_never_touches_corrections`, `chat_reaches_*_only_through_its_*_adapter`, `chat_uses_only_the_public_*_api`).

**Conversaciones directas.** La migración V10 añade `conversations.direct_key` (los dos UUID ordenados, `menor:mayor`), con un **índice único parcial** y un CHECK que exige clave exactamente cuando `kind = 'DIRECT'`. Así A→B y B→A son la misma fila y dos aperturas simultáneas no pueden crear dos chats. `OpenDirectConversationService` **no es `@Transactional`**: en PostgreSQL una violación de unicidad aborta la transacción, así que el reintento ("pierdo la carrera → leo la del ganador") tiene que ocurrir fuera de ella; la persistencia usa un `TransactionTemplate` pequeño y el `try/catch` queda por fuera.

**Mensajes con foto.** `Message` es `TEXT` o `IMAGE`; la imagen guarda solo el `photoId`. El archivo se sube por la API de fotos (mismas validaciones, mismo bucket privado) y el chat solo comprueba que la foto sea del que la envía. El enlace firmado se calcula en local al leer, sin llamar al almacén. Si se borra la foto, el mensaje se conserva sin imagen.

**Emojis.** No hace falta librería en el servidor: PostgreSQL y Jackson trabajan en UTF-8. Lo único que importa es medir el límite con `codePointCount` y no con `length()`, para que 😀 no cuente doble.

**Tiempo real.** El caso de uso solo conoce un puerto, `MessageEventsPort`; el WebSocket (`adapter.out.realtime.ChatRealtimeAdapter`) es un detalle de infraestructura. Decisiones: el canal es **solo de bajada** (se escribe por REST, una única vía con todas sus validaciones); el aviso sale **después de confirmar la transacción** (`afterCommit`), así que un mensaje que se deshace no llega a nadie; un fallo al avisar nunca rompe el envío; y el socket se cierra al caducar el token. El registro de conexiones está en memoria: para varias instancias habría que añadir un bus (Redis pub/sub) detrás del mismo puerto sin tocar los casos de uso.

**Perfiles.** `GET /api/users?ids=…` reutiliza `UserDirectoryUseCase.findAll` (una consulta con `IN`), sin correo ni roles.

**Aún no** está la valoración del corrector por la alumna (la columna `rating` existe). Notificaciones push reales y pasarela de pago: ver el README.

### Mapa de contextos y quién llama a quién

`identity`, `photos`, `plans` y `notifications` son la base. Encima: `corrections` (usa photos, plans, chat, progress, notifications), `chat` (identity, photos, notifications), `lessons` (plans, progress), `challenges` y `references` (photos, progress), `progress` (notifications), `bookings` ↔ `payments` (se llaman mutuamente por sus puertos públicos; es el único ciclo y es intencionado) e `identity` (directorio para chat y reservas).

`ArchitectureTest` lo impone de forma genérica para todos los pares de contextos: solo se llama desde `adapter.out.*`, solo a los `port.in` del otro, y los contextos base no conocen a los que se apoyan en ellos.

Decisiones con trampa, por si se retoman:
- **Cupo del plan gratuito:** `usedSinceLocking` toma un cerrojo consultivo por persona; sin él, dos peticiones simultáneas se colaban las dos por el último hueco (hay test con hilos).
- **Reservas:** `bookings.slot_id` es UNIQUE, así que un hueco liberado no vuelve a `OPEN`: se anula y se crea uno idéntico (la exclusión anti-solape ignora los anulados).
- **Pagos:** `ConfirmPaymentUseCase` confirma pago y reserva en la misma transacción; si la reserva ya se había cancelado por impago, el pago pasa a `REFUNDED`.
- **Retos:** sin índice único en `challenge_submissions`, el doble envío se evita con un cerrojo consultivo por (persona, reto) + `INSERT … WHERE NOT EXISTS`. Un índice único sería más simple; pide una migración.

### Seguridad compartida (`shared.infrastructure.security`)

- La aplicación **firma sus propios JWT** con HS256 (clave simétrica). El token lleva `sub` (id del usuario), `roles`, `iss`, `iat` y `exp`.
- El mismo secreto valida los tokens entrantes; se rechaza el token con otra firma, otro emisor o caducado.
- API sin sesión y sin CSRF (se usa `Authorization: Bearer`). Solo `register`, `login` y `/actuator/health` son públicos; todo lo demás exige token.
- Los roles del token se convierten en autoridades `ROLE_*` para proteger rutas por rol más adelante.

### Sesiones: token de acceso + token de refresco

- **Acceso**: JWT de 30 minutos, sin estado en el servidor.
- **Refresco**: 256 bits aleatorios, opaco, 30 días, **de un solo uso**. En la base de datos solo se guarda su huella SHA-256 (con el dispositivo, `user_agent`).
- **Rotación**: cada renovación revoca el token usado y entrega uno nuevo.
- **Detección de robo**: si llega un token ya revocado, se revocan todos los tokens activos de esa persona. `RefreshSessionService` lleva `noRollbackFor`: sin él, la excepción que rechaza la petición desharía justo ese cierre de sesiones (hay un test que lo vigila).
- **Atomicidad**: la revocación es un único `UPDATE ... WHERE revoked_at IS NULL`; si dos peticiones canjean el mismo token a la vez, solo una gana.
- **Cuenta suspendida**: no se puede renovar y se cierran sus sesiones.

**Aún no hay** limpieza periódica de tokens caducados (se acumulan filas en `refresh_tokens`), límite de intentos de login, verificación de correo ni login con Google/Apple. Cada uno será su propia rebanada.

## Cómo se trabaja una funcionalidad (rebanada vertical)

1. Dominio: modelar y probar las reglas.
2. Puertos `in` y `out` y el servicio, con sus tests.
3. Adaptador de persistencia con su test de integración.
4. Adaptador web con su test.

Se completa una rebanada de arriba abajo antes de empezar otra, para que siempre haya algo funcionando.
