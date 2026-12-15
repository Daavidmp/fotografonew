#!/usr/bin/env node
// Rellena un backend LOCAL con actividad inventada para que la app parezca usada: alumnas, correctores y profesores,
// fotos, correcciones en todos sus estados, chats, reservas, progreso de clases, envíos a retos, intentos de
// referencias, XP, insignias y notificaciones. Casi todo entra por la API normal, con sus validaciones.
//
// Requisitos: backend en marcha con el perfil local y el contenido de `node scripts/seed-demo.mjs` ya sembrado.
//
//   node scripts/seed-mock.mjs
//   API=http://localhost:8080 PSQL="C:/ruta/psql.exe" node scripts/seed-mock.mjs
//
// Solo dos cosas van por SQL contra la base LOCAL, porque la API no las ofrece: conceder los roles de corrector y
// profesor, y repartir las fechas por las últimas semanas (y dar por pagadas algunas reservas, que sin pasarela de pago
// se quedarían pendientes). Nunca lo ejecutes contra producción. Se ejecuta una sola vez: si ya hay datos, no hace nada.
//
// Todas las cuentas de prueba usan la contraseña `Demo123!` (la de `prueba@photographynow.local` es `Prueba123!`).
// Las fotos que «suben» son imágenes CC0 de StockSnap (ver scripts/seed-demo-CREDITOS.md).

import { spawnSync } from "node:child_process";
import { mkdtempSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";

const API = process.env.API ?? "http://localhost:8080";
const PSQL =
  process.env.PSQL ?? join(process.env.LOCALAPPDATA ?? "", "Programs/postgresql-16/pgsql/bin/psql.exe");
const DB = { host: "localhost", port: "5433", user: "photography", password: "photography", name: "photography_now" };
const PASSWORD = "Demo123!";
const DOMAIN = "demo.photographynow.local";

// ── Azar con semilla: los mismos datos en cada máquina ──
let seed = 20261215;
function random() {
  seed = (seed + 0x6d2b79f5) | 0;
  let t = Math.imul(seed ^ (seed >>> 15), 1 | seed);
  t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
  return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
}
const pick = (list) => list[Math.floor(random() * list.length)];
const between = (min, max) => min + Math.floor(random() * (max - min + 1));
const chance = (p) => random() < p;
const shuffle = (list) => [...list].sort(() => random() - 0.5);
const sample = (list, n) => shuffle(list).slice(0, n);
const round1 = (n) => Math.round(n * 10) / 10;

// ── Personas ──
const SHOWCASE = { email: "prueba@photographynow.local", password: "Prueba123!", name: "Alumna Prueba", premium: true, corrections: 4 };
const STUDENTS = [
  { slug: "lucia.ferrer", name: "Lucía Ferrer", level: "PRACTICING", premium: true },
  { slug: "marcos.ibanez", name: "Marcos Ibáñez", level: "BEGINNER", premium: false },
  { slug: "sara.dominguez", name: "Sara Domínguez", level: "BEGINNER", premium: false },
  { slug: "hugo.navarro", name: "Hugo Navarro", level: "ADVANCED", premium: true },
  { slug: "carmen.ortega", name: "Carmen Ortega", level: "BEGINNER", premium: false },
  { slug: "diego.ruiz", name: "Diego Ruiz", level: "PRACTICING", premium: false },
  { slug: "paula.mendez", name: "Paula Méndez", level: "PRACTICING", premium: true },
  { slug: "alvaro.castillo", name: "Álvaro Castillo", level: "BEGINNER", premium: false },
];
const CORRECTORS = [
  {
    slug: "elena.prieto",
    name: "Elena Prieto",
    headline: "Fotógrafa de retrato y correctora",
    bio: "Diez años haciendo retrato en estudio y en exteriores. Me fijo sobre todo en la luz y en la expresión.",
    topics: ["LIGHT", "FOCUS", "RETOUCH"],
  },
  {
    slug: "javier.molina",
    name: "Javier Molina",
    headline: "Paisaje y composición",
    bio: "Fotógrafo de naturaleza. Te ayudo a ordenar el encuadre y a sacar partido al horizonte.",
    topics: ["COMPOSITION", "FRAMING", "EXPOSURE"],
  },
  {
    slug: "nuria.sanz",
    name: "Nuria Sanz",
    headline: "Color y postproducción",
    bio: "Retocadora profesional. Revelado, color y cómo no pasarse con los filtros.",
    topics: ["COLOR", "POSTPRODUCTION", "RETOUCH"],
  },
];
const TEACHERS = [
  {
    slug: "andres.vidal",
    name: "Andrés Vidal",
    headline: "Retrato con luz natural",
    bio: "Clases individuales de retrato: dirigir a la persona, buscar la luz y elegir el objetivo.",
    topics: ["LIGHT", "FOCUS", "APERTURE"],
    price: 3500,
    minutes: 60,
  },
  {
    slug: "marta.solis",
    name: "Marta Solís",
    headline: "Paisaje y viajes",
    bio: "Planifico salidas de paisaje contigo: horas de luz, composición y exposición en escenas difíciles.",
    topics: ["COMPOSITION", "EXPOSURE", "FRAMING"],
    price: 4000,
    minutes: 60,
  },
  {
    slug: "raul.herrera",
    name: "Raúl Herrera",
    headline: "Nocturna y larga exposición",
    bio: "Estrellas, ciudad de noche y estelas de luz. Te enseño a sacar partido al trípode.",
    topics: ["SHUTTER", "ISO", "EXPOSURE"],
    price: 3000,
    minutes: 45,
  },
];

// Fotos CC0 de StockSnap que hacen de «fotos de las alumnas».
const PHOTO_POOL = [
  "BB5OTE559V", "FUL7CILDYQ", "ZTNVVRFBWS", "VZBJUVPO25", "L0D9N4OE1F", "4RAOTUPSVQ", "TOY767UCT6", "EOXUUZXICK",
  "0XAACTIEKS", "0YEQU9SK3P", "XUHRMUP6FH", "Y6D78CWBC5", "IWEKYL0UFN", "9KKTMNC9TP", "XX0FZY0UPY", "RPYXEFBOBR",
  "AL4SMWIJHD", "85B3GBFBZK", "ODS9H3QHAY", "LWKE5NGA77",
].map((id) => `https://cdn.stocksnap.io/img-thumbs/960w/${id}.jpg`);

// ── Textos ──
const TOPICS = ["FRAMING", "LIGHT", "FOCUS", "COLOR", "RETOUCH", "EXPOSURE", "ISO", "APERTURE", "SHUTTER", "COMPOSITION", "POSTPRODUCTION"];
const NOTES = [
  "No sé por qué me sale tan plana, en persona era espectacular.",
  "Quiero que el cielo destaque más.",
  "¿El horizonte está bien colocado?",
  "Me gusta, pero siento que le falta algo.",
  "Primera vez que pruebo en manual, sed buenos 😅",
  "¿Se nota mucho el ruido?",
  "No consigo que el sujeto se separe del fondo.",
  "La saqué con el móvil, ¿se puede salvar?",
  "",
];
const SUGGESTIONS = [
  ["Mueve el sujeto a un tercio", "Ahora está centrado y la foto queda estática. Prueba a dejar aire en la dirección de su mirada."],
  ["Baja un tercio la exposición", "Las luces del cielo están quemadas: al bajar un poco recuperas detalle en las nubes."],
  ["Endereza el horizonte", "Está inclinado unos 2°. Se corrige en un segundo con la herramienta de recorte."],
  ["Enfoca el ojo más cercano", "El enfoque se ha ido a la nariz; en retrato el ojo manda."],
  ["Abre el diafragma", "Con f/2.8 separarías mucho mejor al sujeto del fondo."],
  ["Cuidado con el fondo", "Hay un elemento brillante detrás que roba la atención. Muévete un paso a la izquierda."],
  ["Prueba un encuadre más cerrado", "Sobra espacio arriba: recortando ganas fuerza."],
  ["Calienta un poco el balance de blancos", "La piel tira a azul; sube unos 300 K."],
  ["Sube las sombras con cuidado", "Hay detalle escondido en la zona oscura que merece la pena enseñar."],
  ["Usa una velocidad más rápida", "Hay una ligera trepidación: con 1/250 la congelarías."],
  ["Aprovecha las líneas guía", "El camino de la izquierda puede llevar la mirada hasta el sujeto si bajas la cámara."],
  ["Baja la saturación", "El verde está muy forzado; con un −15 en HSL queda más natural."],
];
const CHAT_STUDENT = [
  "¡Hola! Gracias por coger mi foto 🙌",
  "¿Qué objetivo me recomiendas para esto?",
  "Vale, entendido. ¿Y si no tengo trípode?",
  "La repetiré este finde con lo que me dices 📸",
  "¡Muchas gracias, me ha ayudado un montón!",
  "¿Lo del balance de blancos lo hago en el móvil o en el ordenador?",
  "Te enseño cómo me ha quedado la segunda versión",
  "Jajaja sí, el horizonte torcido es mi especialidad 😂",
];
const CHAT_STAFF = [
  "¡Hola! Ya la estoy mirando, tiene muy buena base 👌",
  "Te he dejado las sugerencias numeradas sobre la foto.",
  "Con un 50 mm f/1.8 tendrías de sobra, y es barato.",
  "Sin trípode, apoya la cámara en un muro y usa el temporizador.",
  "¡Genial! Súbela cuando la tengas y le echamos un ojo.",
  "Mejor en el ordenador si disparas en RAW, tienes mucho más margen.",
  "Eso es, se nota muchísimo la diferencia 🔥",
  "Cualquier duda me escribes por aquí.",
];
const BOOKING_NOTES = [
  "Me gustaría repasar mis últimas fotos de retrato.",
  "Quiero preparar una salida a la montaña.",
  "Dudas con el modo manual.",
  "",
];

// ── HTTP ──
async function call(method, path, { token, body, form } = {}) {
  const headers = token ? { Authorization: `Bearer ${token}` } : {};
  if (body !== undefined) headers["Content-Type"] = "application/json";
  const response = await fetch(`${API}${path}`, {
    method,
    headers,
    body: form ?? (body === undefined ? undefined : JSON.stringify(body)),
  });
  const text = await response.text();
  if (!response.ok) {
    const error = new Error(`${method} ${path} -> ${response.status} ${text.slice(0, 200)}`);
    error.status = response.status;
    throw error;
  }
  return text ? JSON.parse(text) : null;
}
const asList = (data) => (Array.isArray(data) ? data : (data?.content ?? data?.items ?? []));
let warnings = 0;
async function tryCall(label, fn) {
  try {
    return await fn();
  } catch (error) {
    warnings++;
    console.warn(`  ! ${label}: ${error.message}`);
    return null;
  }
}

async function account(person) {
  const email = person.email ?? `${person.slug}@${DOMAIN}`;
  const password = person.password ?? PASSWORD;
  try {
    await call("POST", "/api/auth/register", {
      body: { email, password, displayName: person.name, experienceLevel: person.level ?? "BEGINNER" },
    });
  } catch (error) {
    if (error.status !== 409) throw error;
  }
  const session = await call("POST", "/api/auth/login", { body: { email, password } });
  const me = await call("GET", "/api/me", { token: session.accessToken });
  return { ...person, email, password, id: me.id, token: session.accessToken };
}
const relogin = async (user) => {
  user.token = (await call("POST", "/api/auth/login", { body: { email: user.email, password: user.password } })).accessToken;
};

function sql(statements) {
  const file = join(mkdtempSync(join(tmpdir(), "pn-mock-")), "mock.sql");
  writeFileSync(file, statements);
  const run = spawnSync(PSQL, ["-h", DB.host, "-p", DB.port, "-U", DB.user, "-d", DB.name, "-v", "ON_ERROR_STOP=1", "-q", "-f", file], {
    env: { ...process.env, PGPASSWORD: DB.password },
    encoding: "utf8",
  });
  if (run.status !== 0) throw new Error(`psql falló: ${run.stderr || run.error}`);
}
const quoted = (ids) => ids.map((id) => `'${id}'`).join(",");

// ── Fotos ──
const photoBytes = [];
async function loadPhotoPool() {
  for (const url of PHOTO_POOL) {
    const response = await fetch(url, { headers: { "User-Agent": "Mozilla/5.0" } });
    if (response.ok && (response.headers.get("content-type") ?? "").includes("jpeg")) {
      photoBytes.push(new Uint8Array(await response.arrayBuffer()));
    }
  }
  if (photoBytes.length === 0) throw new Error("No se pudo descargar ninguna foto de StockSnap");
}
let photoCursor = 0;
async function upload(user) {
  const form = new FormData();
  form.append("file", new Blob([photoBytes[photoCursor++ % photoBytes.length]], { type: "image/jpeg" }), "foto.jpg");
  return (await call("POST", "/api/photos", { token: user.token, form })).id;
}

// ═══════════════════════════════════════════════════════════════════════════
console.log(`Sembrando actividad de prueba en ${API}…`);

const admin = { token: (await call("POST", "/api/auth/login", { body: { email: "admin@photographynow.local", password: "Admin123!" } })).accessToken };
const lessons = asList(await call("GET", "/api/lessons?size=50", { token: admin.token }));
const challenges = asList(await call("GET", "/api/challenges?size=50", { token: admin.token }));
const references = asList(await call("GET", "/api/references?size=50", { token: admin.token }));
if (lessons.length === 0 || challenges.length === 0 || references.length === 0) {
  throw new Error("Falta el contenido de demostración: ejecuta antes `node scripts/seed-demo.mjs`.");
}

const showcase = await account(SHOWCASE);
if (asList(await call("GET", "/api/corrections/mine?size=1", { token: showcase.token })).length > 1) {
  console.log("Ya hay actividad de prueba sembrada: no se hace nada.");
  process.exit(0);
}

const students = [showcase, ...(await Promise.all(STUDENTS.map(account)))];
const correctors = await Promise.all(CORRECTORS.map((p) => account({ ...p, level: "ADVANCED" })));
const teachers = await Promise.all(TEACHERS.map((p) => account({ ...p, level: "ADVANCED" })));
console.log(`· ${students.length} alumnas, ${correctors.length} correctores y ${teachers.length} profesores`);

// Roles: la API no tiene ruta para concederlos (en local lo hace un caso de uso al arrancar, solo para el admin).
sql(`
INSERT INTO user_roles (user_id, role)
SELECT id, 'CORRECTOR' FROM users WHERE id IN (${quoted(correctors.map((u) => u.id))})
ON CONFLICT DO NOTHING;
INSERT INTO user_roles (user_id, role)
SELECT id, 'INSTRUCTOR' FROM users WHERE id IN (${quoted(teachers.map((u) => u.id))})
ON CONFLICT DO NOTHING;
`);
await Promise.all([...correctors, ...teachers].map(relogin));

for (const c of correctors) {
  await call("PUT", "/api/staff/me", {
    token: c.token,
    body: { headline: c.headline, bio: c.bio, acceptsCorrections: true, acceptsBookings: false, sessionPriceCents: null, sessionMinutes: 60, topics: c.topics },
  });
}
for (const t of teachers) {
  await call("PUT", "/api/staff/me", {
    token: t.token,
    body: { headline: t.headline, bio: t.bio, acceptsCorrections: false, acceptsBookings: true, sessionPriceCents: t.price, sessionMinutes: t.minutes, topics: t.topics },
  });
  const slots = [];
  for (let day = 1; day <= 14; day++) {
    if (!chance(0.6)) continue;
    for (const hour of sample([10, 12, 16, 18, 19], between(1, 3))) {
      const start = new Date();
      start.setDate(start.getDate() + day);
      start.setHours(hour, 0, 0, 0);
      slots.push({ startsAt: start.toISOString(), endsAt: new Date(start.getTime() + t.minutes * 60_000).toISOString() });
    }
  }
  slots.sort((a, b) => a.startsAt.localeCompare(b.startsAt));
  await tryCall(`huecos de ${t.name}`, () => call("POST", "/api/staff/me/slots", { token: t.token, body: { slots } }));
}
console.log("· perfiles de equipo y agenda de los profesores");

// Premium (empieza en prueba de 7 días): el plan gratuito solo permite 1 corrección al mes.
for (const s of students.filter((s) => s.premium)) {
  await tryCall(`premium de ${s.name}`, () =>
    call("POST", "/api/subscriptions", { token: s.token, body: { planCode: "PREMIUM", interval: chance(0.5) ? "MONTH" : "YEAR" } }),
  );
}

await loadPhotoPool();

// ── Correcciones: pedidas, cogidas, entregadas o canceladas ──
const correctionsByStudent = new Map();
for (const s of students) {
  const count = s.corrections ?? (s.premium ? between(2, 4) : 1);
  const list = [];
  for (let i = 0; i < count; i++) {
    const photoId = await upload(s);
    const marks = Array.from({ length: between(0, 3) }, () => ({ x: round1(10 + random() * 80), y: round1(10 + random() * 80) }));
    const correction = await tryCall(`corrección de ${s.name}`, () =>
      call("POST", "/api/corrections", { token: s.token, body: { photoId, topics: sample(TOPICS, between(0, 3)), marks, note: pick(NOTES) || null } }),
    );
    if (correction) list.push(correction.id);
  }
  correctionsByStudent.set(s, list);
}

// Destino de cada una: la de la alumna de prueba, una de cada estado; el resto, al azar.
const plan = [];
for (const [s, ids] of correctionsByStudent) {
  ids.forEach((id, i) => {
    const fate =
      s === showcase ? ["COMPLETED", "COMPLETED", "IN_PROGRESS", "REQUESTED"][i] ?? "COMPLETED"
      : pick(["COMPLETED", "COMPLETED", "COMPLETED", "IN_PROGRESS", "REQUESTED", "CANCELLED"]);
    plan.push({ student: s, id, fate, corrector: pick(correctors) });
  });
}

const conversations = []; // { id, student, staff }
for (const item of plan) {
  if (item.fate === "CANCELLED") {
    await tryCall("cancelar", () => call("POST", `/api/corrections/${item.id}/cancel`, { token: item.student.token }));
    continue;
  }
  if (item.fate === "REQUESTED") continue;
  const accepted = await tryCall("coger", () => call("POST", `/api/corrections/${item.id}/accept`, { token: item.corrector.token }));
  if (!accepted) continue;
  const chat = await tryCall("chat de corrección", () =>
    call("GET", `/api/conversations/by-correction/${item.id}`, { token: item.student.token }),
  );
  if (chat) conversations.push({ id: chat.id, student: item.student, staff: item.corrector });
  if (item.fate === "COMPLETED") {
    const suggestions = sample(SUGGESTIONS, between(2, 4)).map(([title, detail]) =>
      chance(0.7) ? { title, detail, x: round1(15 + random() * 70), y: round1(15 + random() * 70) } : { title, detail },
    );
    const x = round1(random() * 20);
    const y = round1(random() * 20);
    const crop = chance(0.5) ? { x, y, width: round1(60 + random() * (40 - x)), height: round1(60 + random() * (40 - y)) } : null;
    await tryCall("entregar", () => call("POST", `/api/corrections/${item.id}/complete`, { token: item.corrector.token, body: { suggestions, crop } }));
  }
}
const fates = Object.groupBy(plan, (p) => p.fate);
console.log(`· ${plan.length} correcciones: ${Object.entries(fates).map(([k, v]) => `${v.length} ${k}`).join(", ")}`);

// ── Chats directos con profesores ──
for (const s of students) {
  for (const t of sample(teachers, s === showcase ? 2 : between(0, 1))) {
    const chat = await tryCall("chat directo", () => call("POST", "/api/conversations", { token: s.token, body: { userId: t.id } }));
    if (chat) conversations.push({ id: chat.id, student: s, staff: t });
  }
}
let messageCount = 0;
for (const c of conversations) {
  const turns = between(2, 6);
  let studentLines = shuffle(CHAT_STUDENT);
  let staffLines = shuffle(CHAT_STAFF);
  let staffFirst = chance(0.5);
  for (let i = 0; i < turns; i++) {
    const fromStaff = (i % 2 === 0) === staffFirst;
    const sender = fromStaff ? c.staff : c.student;
    const body = fromStaff ? staffLines.pop() : studentLines.pop();
    if (!body) break;
    const ok = await tryCall("mensaje", () => call("POST", `/api/conversations/${c.id}/messages`, { token: sender.token, body: { body } }));
    if (ok) messageCount++;
  }
  if (chance(0.25)) {
    const photoId = await upload(c.student);
    await tryCall("foto en chat", () =>
      call("POST", `/api/conversations/${c.id}/messages`, { token: c.student.token, body: { photoId, body: "Así me ha quedado la segunda" } }),
    );
    messageCount++;
  }
  staffFirst = !staffFirst;
}
console.log(`· ${conversations.length} chats y ${messageCount} mensajes`);

// ── Reservas ──
const bookingIds = [];
for (const s of students) {
  for (const t of sample(teachers, s === showcase ? 2 : between(0, 1))) {
    const detail = await call("GET", `/api/teachers/${t.id}`, { token: s.token });
    const slot = pick(detail.openSlots ?? []);
    if (!slot) continue;
    const booking = await tryCall("reserva", () => call("POST", "/api/bookings", { token: s.token, body: { slotId: slot.id, note: pick(BOOKING_NOTES) || null } }));
    if (booking) bookingIds.push(booking.id);
  }
}
console.log(`· ${bookingIds.length} reservas`);

// ── Clases, retos y referencias (dan XP e insignias) ──
for (const s of students) {
  // Las clases premium solo las ve quien tiene Premium.
  const watchable = lessons.filter((lesson) => s.premium || !lesson.premiumOnly);
  const watched = sample(watchable, s === showcase ? 5 : between(1, Math.min(4, watchable.length)));
  for (const lesson of watched) {
    const duration = lesson.durationSeconds ?? 60;
    const finished = chance(s === showcase ? 0.7 : 0.5);
    await tryCall("progreso", () =>
      call("PUT", `/api/lessons/${lesson.id}/progress`, { token: s.token, body: { positionSeconds: finished ? duration : between(1, Math.max(1, duration - 2)) } }),
    );
    if (finished) await tryCall("completar clase", () => call("POST", `/api/lessons/${lesson.id}/complete`, { token: s.token }));
    if (chance(0.3)) await tryCall("favorita", () => call("PUT", `/api/lessons/${lesson.id}/favorite`, { token: s.token }));
  }
  // Los retos de nivel 2 se abren con 300 XP: solo quien ya ha completado clases suele llegar.
  const xp = (await call("GET", "/api/progress/me", { token: s.token })).level?.number ?? 1;
  const open = challenges.filter((challenge) => (challenge.minLevel ?? 1) <= xp);
  for (const challenge of sample(open, s === showcase ? 3 : between(0, 2))) {
    const photoId = await upload(s);
    await tryCall("envío a reto", () => call("POST", `/api/challenges/${challenge.id}/submissions`, { token: s.token, body: { photoId } }));
  }
  for (const reference of sample(references, s === showcase ? 2 : between(0, 2))) {
    if (chance(0.5)) await tryCall("referencia favorita", () => call("PUT", `/api/references/${reference.id}/favorite`, { token: s.token }));
    const photoId = await upload(s);
    await tryCall("intento", () => call("POST", `/api/references/${reference.id}/attempts`, { token: s.token, body: { photoId } }));
  }
}
console.log("· progreso de clases, envíos a retos e intentos de referencias");

// ── Fechas repartidas en las últimas semanas, rachas y reservas pagadas (solo base de datos LOCAL) ──
const mockIds = quoted([...students, ...correctors, ...teachers].map((u) => u.id));
const studentIds = quoted(students.filter((s) => s !== showcase).map((u) => u.id));
sql(`
BEGIN;
SELECT setseed(0.42);

-- Cada corrección (y su foto y su chat) se mueve entera hacia atrás: el orden interno no cambia.
CREATE TEMP TABLE corr_shift AS
SELECT c.id, c.photo_id,
       (floor(random() * 24) + 1) * interval '1 day' + random() * interval '9 hours' AS d
FROM corrections c WHERE c.student_id IN (${mockIds});
UPDATE corrections c SET requested_at = c.requested_at - s.d, accepted_at = c.accepted_at - s.d, completed_at = c.completed_at - s.d
FROM corr_shift s WHERE c.id = s.id;
UPDATE photos p SET created_at = p.created_at - s.d FROM corr_shift s WHERE p.id = s.photo_id;
UPDATE conversations v SET created_at = v.created_at - s.d FROM corr_shift s WHERE v.correction_id = s.id;
UPDATE messages m SET created_at = m.created_at - s.d
FROM conversations v JOIN corr_shift s ON s.id = v.correction_id WHERE m.conversation_id = v.id;

-- Chats directos: unos días atrás.
CREATE TEMP TABLE conv_shift AS
SELECT v.id, (floor(random() * 6) + 1) * interval '1 day' + random() * interval '6 hours' AS d
FROM conversations v WHERE v.kind = 'DIRECT'
  AND EXISTS (SELECT 1 FROM conversation_participants p WHERE p.conversation_id = v.id AND p.user_id IN (${mockIds}));
UPDATE conversations v SET created_at = v.created_at - s.d FROM conv_shift s WHERE v.id = s.id;
UPDATE messages m SET created_at = m.created_at - s.d FROM conv_shift s WHERE m.conversation_id = s.id;

-- Los mensajes de un chat se mandaron en ráfaga: se separan unos minutos entre sí.
WITH ordered AS (
  SELECT m.id, row_number() OVER (PARTITION BY m.conversation_id ORDER BY m.created_at) AS n
  FROM messages m WHERE m.sender_id IN (${mockIds})
)
UPDATE messages m SET created_at = m.created_at + o.n * (interval '4 minutes' + random() * interval '20 minutes')
FROM ordered o WHERE m.id = o.id;

-- Todo leído, salvo dos chats de la alumna de prueba.
UPDATE conversation_participants p SET last_read_at = (SELECT max(created_at) FROM messages m WHERE m.conversation_id = p.conversation_id)
WHERE p.user_id IN (${mockIds});
UPDATE conversation_participants p SET last_read_at = p.last_read_at - interval '30 minutes'
WHERE p.user_id = '${showcase.id}' AND p.conversation_id IN (
  SELECT conversation_id FROM conversation_participants WHERE user_id = '${showcase.id}' ORDER BY random() LIMIT 2
);

-- Fotos sueltas, envíos, intentos, XP, insignias y clases vistas: repartidos en cuatro semanas.
UPDATE photos SET created_at = created_at - (random() * 27) * interval '1 day'
WHERE owner_id IN (${mockIds}) AND id NOT IN (SELECT photo_id FROM corr_shift);
UPDATE challenge_submissions SET submitted_at = submitted_at - (random() * 20 + 1) * interval '1 day' WHERE user_id IN (${mockIds});
UPDATE reference_attempts SET created_at = created_at - (random() * 20 + 1) * interval '1 day' WHERE user_id IN (${mockIds});
UPDATE xp_events SET created_at = created_at - (random() * 27) * interval '1 day' WHERE user_id IN (${mockIds});
UPDATE user_badges SET awarded_at = awarded_at - (random() * 20) * interval '1 day' WHERE user_id IN (${mockIds});
UPDATE lesson_progress SET last_watched_at = last_watched_at - (random() * 10) * interval '1 day' WHERE user_id IN (${mockIds});
UPDATE lesson_progress SET completed_at = last_watched_at WHERE completed_at IS NOT NULL AND user_id IN (${mockIds});

-- Notificaciones: las de hace más de dos días ya están leídas.
UPDATE notifications SET created_at = created_at - (random() * 12) * interval '1 day' WHERE user_id IN (${mockIds});
UPDATE notifications SET read_at = created_at + interval '1 hour'
WHERE user_id IN (${mockIds}) AND created_at < now() - interval '2 days' AND read_at IS NULL;

-- Fotos de perfil: caras CC0 de StockSnap recortadas, servidas por el frontend en /demo/avatars (ver CREDITOS).
UPDATE users SET avatar_url = '/demo/avatars/prueba.jpg' WHERE email = '${SHOWCASE.email}';
UPDATE users SET avatar_url = '/demo/avatars/' || split_part(email, '@', 1) || '.jpg' WHERE email LIKE '%@${DOMAIN}';

-- Rachas: la alumna de prueba lleva 9 días seguidos; el resto, días sueltos.
INSERT INTO activity_days (user_id, day)
SELECT '${showcase.id}', current_date - g FROM generate_series(0, 8) g ON CONFLICT DO NOTHING;
-- Las insignias se dan por eventos: con la racha puesta a mano, la de 7 días se concede aquí.
INSERT INTO user_badges (user_id, badge_code, awarded_at) VALUES ('${showcase.id}', 'STREAK_7', now() - interval '2 days') ON CONFLICT DO NOTHING;
INSERT INTO activity_days (user_id, day)
SELECT '${showcase.id}', current_date - g FROM generate_series(11, 27) g WHERE random() < 0.5 ON CONFLICT DO NOTHING;
INSERT INTO activity_days (user_id, day)
SELECT u.id, current_date - g FROM unnest(ARRAY[${studentIds}]::uuid[]) u(id), generate_series(0, 27) g
WHERE random() < 0.35 ON CONFLICT DO NOTHING;

-- Sin pasarela de pago las reservas caducarían a los 15 minutos: la mayoría se dan por pagadas.
CREATE TEMP TABLE paid AS SELECT id FROM bookings WHERE id IN (${quoted(bookingIds) || "NULL"}) AND random() < 0.75;
UPDATE bookings b SET status = 'CONFIRMED', meeting_url = 'https://meet.jit.si/photography-now-' || left(b.id::text, 8)
WHERE b.id IN (SELECT id FROM paid);
UPDATE payments SET status = 'SUCCEEDED' WHERE booking_id IN (SELECT id FROM paid);
COMMIT;
`);
console.log("· fechas repartidas en las últimas cuatro semanas, rachas y reservas pagadas");

console.log(`\nListo${warnings ? ` (${warnings} avisos, ver arriba)` : ""}. Entra con:`);
console.log(`  alumna de prueba  ${SHOWCASE.email} / ${SHOWCASE.password}`);
console.log(`  alumna            ${STUDENTS[0].slug}@${DOMAIN} / ${PASSWORD}`);
console.log(`  corrector         ${CORRECTORS[0].slug}@${DOMAIN} / ${PASSWORD}`);
console.log(`  profesor          ${TEACHERS[0].slug}@${DOMAIN} / ${PASSWORD}`);
console.log(`  admin             admin@photographynow.local / Admin123!`);
