#!/usr/bin/env node
// Siembra contenido de DEMOSTRACIÓN (clases, retos, referencias y el reto del día) en un backend LOCAL, entrando por la
// API de gestión con el administrador de desarrollo. Pasa por las mismas validaciones que una persona usando la app.
// Es idempotente: lo que ya existe con el mismo título no se vuelve a crear.
//
//   node scripts/seed-demo.mjs                       contra http://localhost:8080
//   API=http://localhost:5173 node scripts/seed-demo.mjs
//
// Imágenes y vídeos: todos de libre uso, sin obligación de atribución (CC0 o dominio público). Origen y licencia de
// cada uno en scripts/seed-demo-CREDITOS.md. Nunca lo ejecutes contra producción: usa la contraseña pública de local.

const API = process.env.API ?? "http://localhost:8080";
const ADMIN = { email: "admin@photographynow.local", password: "Admin123!" };

const IMG = {
  dock: "https://cdn.stocksnap.io/img-thumbs/960w/BB5OTE559V.jpg",
  wheat:
    "https://images.rawpixel.com/editor_1024/czNmcy1wcml2YXRlL3Jhd3BpeGVsX2ltYWdlcy93ZWJzaXRlX2NvbnRlbnQvbHIvcHgxMjM0MjE1LWltYWdlLWt3dnkxM2oxLmpwZw.jpg",
  lens: "https://cdn.stocksnap.io/img-thumbs/960w/FUL7CILDYQ.jpg",
  portraitGold: "https://cdn.stocksnap.io/img-thumbs/960w/ZTNVVRFBWS.jpg",
  tramLights:
    "https://images.rawpixel.com/editor_1024/czNmcy1wcml2YXRlL3Jhd3BpeGVsX2ltYWdlcy93ZWJzaXRlX2NvbnRlbnQvbHIvZnJwcmFndWVfd2ludGVyX3RyYW1fbGlnaHRzLWltYWdlLWt5YmN5eWk5LmpwZw.jpg",
  colorPowders:
    "https://images.rawpixel.com/editor_1024/czNmcy1wcml2YXRlL3Jhd3BpeGVsX2ltYWdlcy93ZWJzaXRlX2NvbnRlbnQvbHIvZnJzdHJlZXRfbWFya2V0X2NvbG9yZnVsX2NvbG9ycy1pbWFnZS1reWJjbmgzYS5qcGc.jpg",
  lakeMountains: "https://cdn.stocksnap.io/img-thumbs/960w/VZBJUVPO25.jpg",
  photographerPalms: "https://cdn.stocksnap.io/img-thumbs/960w/L0D9N4OE1F.jpg",
  bokehStreet: "https://cdn.stocksnap.io/img-thumbs/960w/4RAOTUPSVQ.jpg",
  butterfly: "https://cdn.stocksnap.io/img-thumbs/960w/TOY767UCT6.jpg",
  cityNight:
    "https://images.rawpixel.com/editor_1024/czNmcy1wcml2YXRlL3Jhd3BpeGVsX2ltYWdlcy93ZWJzaXRlX2NvbnRlbnQvbHIvdXB3azYyMTYwMTQ4LXdpa2ltZWRpYS1pbWFnZS1rb3dqM2hpZC5qcGc.jpg",
  photographerWheat:
    "https://images.rawpixel.com/editor_1024/czNmcy1wcml2YXRlL3Jhd3BpeGVsX2ltYWdlcy93ZWJzaXRlX2NvbnRlbnQvbHIvbnM0NTk1LWltYWdlLWt3dnljNmJrLmpwZw.jpg",
};

const COMMONS = "https://upload.wikimedia.org/wikipedia/commons";
const VIDEO = {
  capeRoyal: `${COMMONS}/2/2e/Grand_Canyon_National_Park_B-roll_Video-_Cape_Royal_Sunset_-_Time-lapse_%288661965788%29.webm`,
  coloradoRiver: `${COMMONS}/6/63/Grand_Canyon_National_Park-_Colorado_River_Time-lapse_and_Sunset_%288616673351%29.webm`,
  eiffel: `${COMMONS}/a/a9/Sunset_on_Eiffel_Tower_in_Paris_-_Vimeo.webm`,
  balancedRock: `${COMMONS}/7/7e/Balanced_Rock%2C_Sunset_Time-lapse_%286550714077%29.webm`,
  hiddenValley: `${COMMONS}/e/e9/Sunset_Near_Hidden_Valley_timelapse_%2840734114682%29.webm`,
  klosterneuburg: `${COMMONS}/a/a9/Klosterneuburg-Korneuburg-Timelapse.webm`,
  athirapally: `${COMMONS}/a/a0/Athirapally_falls.webm`,
  kullaoja: `${COMMONS}/1/1e/Kullaojan_putous_7.webm`,
  berlinSunset: `${COMMONS}/a/a5/Time-lapse_sunset_Berlin_Brandenburg_Airport.webm`,
  moonSunrise: `${COMMONS}/f/f9/Artemis_II_Full_Moon_and_Sunrise_at_LC_39B_-_Timelapse_%28KSC-20260201-MH-JBS01-0001-Artemis_II_Full_Moon_Sunrise_Timelapse-M18703%29.webm`,
};

/** The frame Commons extracts from a video, to use as its lesson thumbnail. */
const poster = (path) => `${COMMONS}/thumb/${path}/960px--${path.split("/").pop()}.jpg`;

const LESSONS = [
  {
    title: "Composición: regla de tercios y líneas guía",
    description:
      "Coloca el horizonte y el sujeto donde la mirada los busca, y usa caminos, muelles y orillas para llevar al espectador hasta ellos.",
    level: "BEGINNER",
    durationSeconds: 22,
    videoUrl: VIDEO.balancedRock,
    thumbnailUrl: IMG.dock,
    premiumOnly: false,
    topics: ["COMPOSITION", "FRAMING"],
    chapters: [
      { title: "La cuadrícula de tercios", startSeconds: 0 },
      { title: "Líneas que guían la mirada", startSeconds: 11 },
    ],
  },
  {
    title: "La hora dorada: luz cálida y sombras largas",
    description:
      "Qué pasa con la luz la hora antes de la puesta de sol, cómo medirla y por qué el contraluz suave favorece casi todo.",
    level: "BEGINNER",
    durationSeconds: 90,
    videoUrl: VIDEO.capeRoyal,
    thumbnailUrl: IMG.wheat,
    premiumOnly: false,
    topics: ["LIGHT"],
    chapters: [
      { title: "Cuándo empieza la hora dorada", startSeconds: 0 },
      { title: "Contraluz y destellos", startSeconds: 30 },
      { title: "Cuando el sol desaparece", startSeconds: 60 },
    ],
  },
  {
    title: "El triángulo de exposición: ISO, apertura y velocidad",
    description:
      "Los tres controles que deciden cuánta luz entra y cómo se ve: profundidad de campo, movimiento congelado o barrido, y ruido.",
    level: "BEGINNER",
    durationSeconds: 72,
    videoUrl: VIDEO.coloradoRiver,
    thumbnailUrl: IMG.lens,
    premiumOnly: false,
    topics: ["EXPOSURE", "ISO", "APERTURE", "SHUTTER"],
    chapters: [
      { title: "Apertura y profundidad de campo", startSeconds: 0 },
      { title: "Velocidad de obturación", startSeconds: 24 },
      { title: "ISO y ruido", startSeconds: 48 },
    ],
  },
  {
    title: "Retrato con luz natural",
    description:
      "Sin flashes: cómo colocar a la persona respecto al sol o a una ventana, rellenar sombras con un reflector y enfocar los ojos.",
    level: "INTERMEDIATE",
    durationSeconds: 15,
    videoUrl: VIDEO.eiffel,
    thumbnailUrl: IMG.portraitGold,
    premiumOnly: true,
    topics: ["LIGHT", "FOCUS"],
    chapters: [
      { title: "Dónde poner a la persona", startSeconds: 0 },
      { title: "Enfoque a los ojos", startSeconds: 8 },
    ],
  },
  {
    title: "Fotografía nocturna y larga exposición",
    description:
      "Trípode, velocidades de varios segundos y estelas de luz: cómo convertir el tráfico de la ciudad en líneas de color.",
    level: "INTERMEDIATE",
    durationSeconds: 16,
    videoUrl: VIDEO.klosterneuburg,
    thumbnailUrl: IMG.tramLights,
    premiumOnly: false,
    topics: ["SHUTTER", "EXPOSURE"],
    chapters: [
      { title: "Estabilidad y disparo remoto", startSeconds: 0 },
      { title: "Estelas de luz", startSeconds: 8 },
    ],
  },
  {
    title: "Revelado y color: de RAW a la foto final",
    description: "Balance de blancos, curvas y HSL para que el color cuente lo que viste, sin pasarte de saturación.",
    level: "ADVANCED",
    durationSeconds: 11,
    videoUrl: VIDEO.hiddenValley,
    thumbnailUrl: IMG.colorPowders,
    premiumOnly: true,
    topics: ["POSTPRODUCTION", "COLOR", "RETOUCH"],
    chapters: [
      { title: "Balance de blancos", startSeconds: 0 },
      { title: "Curvas y HSL", startSeconds: 5 },
    ],
  },
  {
    title: "Agua en movimiento: cascadas con efecto seda",
    description:
      "Baja la velocidad, cierra el diafragma y deja que el agua dibuje: cuánto tiempo hace falta y cómo evitar que se queme.",
    level: "INTERMEDIATE",
    durationSeconds: 26,
    videoUrl: VIDEO.athirapally,
    thumbnailUrl: poster("a/a0/Athirapally_falls.webm"),
    premiumOnly: false,
    topics: ["SHUTTER","EXPOSURE"],
    chapters: [
      { title: "Elegir la velocidad", startSeconds: 0 },
      { title: "Filtros ND y luz", startSeconds: 13 },
    ],
  },
  {
    title: "Velocidad lenta sin trípode",
    description:
      "Trucos para disparar a 1/4 s o más a pulso: apoyos, respiración, ráfaga y estabilizador.",
    level: "BEGINNER",
    durationSeconds: 10,
    videoUrl: VIDEO.kullaoja,
    thumbnailUrl: poster("1/1e/Kullaojan_putous_7.webm"),
    premiumOnly: false,
    topics: ["SHUTTER","FOCUS"],
    chapters: [
      { title: "Apoyos improvisados", startSeconds: 0 },
      { title: "Ráfaga y estabilizador", startSeconds: 5 },
    ],
  },
  {
    title: "Atardeceres en la ciudad",
    description:
      "Expón para el cielo, rescata las sombras y aprovecha la hora azul cuando se encienden las luces.",
    level: "BEGINNER",
    durationSeconds: 41,
    videoUrl: VIDEO.berlinSunset,
    thumbnailUrl: poster("a/a5/Time-lapse_sunset_Berlin_Brandenburg_Airport.webm"),
    premiumOnly: false,
    topics: ["LIGHT","COLOR","EXPOSURE"],
    chapters: [
      { title: "Medir el cielo", startSeconds: 0 },
      { title: "La hora azul", startSeconds: 20 },
      { title: "Siluetas", startSeconds: 32 },
    ],
  },
  {
    title: "Fotografiar la luna y el cielo nocturno",
    description:
      "Por qué la luna sale quemada, la regla del 500 para las estrellas y cómo combinar luna y paisaje en una sola toma.",
    level: "ADVANCED",
    durationSeconds: 40,
    videoUrl: VIDEO.moonSunrise,
    thumbnailUrl: IMG.cityNight,
    premiumOnly: true,
    topics: ["EXPOSURE","ISO","FOCUS"],
    chapters: [
      { title: "Exponer la luna", startSeconds: 0 },
      { title: "Regla del 500", startSeconds: 14 },
      { title: "Luna y paisaje", startSeconds: 28 },
    ],
  },
  {
    title: "Enfoque y profundidad de campo",
    description:
      "Qué queda nítido y qué no: apertura, distancia y focal, y dónde poner el punto de enfoque en paisaje y retrato.",
    level: "BEGINNER",
    durationSeconds: 72,
    videoUrl: VIDEO.coloradoRiver,
    thumbnailUrl: IMG.butterfly,
    premiumOnly: false,
    topics: ["FOCUS","APERTURE"],
    chapters: [
      { title: "Qué es la profundidad de campo", startSeconds: 0 },
      { title: "Hiperfocal", startSeconds: 30 },
      { title: "Enfoque selectivo", startSeconds: 50 },
    ],
  },
  {
    title: "Paisaje en capas: primer plano, medio y fondo",
    description:
      "Construye profundidad con tres planos, busca un ancla en primer término y ordena la escena de delante hacia atrás.",
    level: "INTERMEDIATE",
    durationSeconds: 90,
    videoUrl: VIDEO.capeRoyal,
    thumbnailUrl: IMG.lakeMountains,
    premiumOnly: false,
    topics: ["COMPOSITION","FRAMING"],
    chapters: [
      { title: "El ancla en primer plano", startSeconds: 0 },
      { title: "Planos que se solapan", startSeconds: 40 },
      { title: "Ordenar el fondo", startSeconds: 70 },
    ],
  },
  {
    title: "Balance de blancos en la práctica",
    description:
      "Luz de día, sombra, tungsteno y LED: cuándo fiarte del automático y cuándo fijar la temperatura a mano.",
    level: "INTERMEDIATE",
    durationSeconds: 11,
    videoUrl: VIDEO.hiddenValley,
    thumbnailUrl: IMG.photographerWheat,
    premiumOnly: true,
    topics: ["COLOR","POSTPRODUCTION"],
    chapters: [
      { title: "Temperatura y tinte", startSeconds: 0 },
      { title: "Corregir en revelado", startSeconds: 6 },
    ],
  },
  {
    title: "Leer el histograma",
    description:
      "Aprende a mirar el histograma en vez de la pantalla para saber si una foto está bien expuesta.",
    level: "BEGINNER",
    durationSeconds: 22,
    videoUrl: VIDEO.balancedRock,
    thumbnailUrl: IMG.bokehStreet,
    premiumOnly: false,
    topics: ["EXPOSURE"],
    chapters: [
      { title: "Sombras, medios y luces", startSeconds: 0 },
      { title: "Exponer a la derecha", startSeconds: 11 },
    ],
  },
];

// `lesson` enlaza el reto con una clase por título ("Ver la clase").
const CHALLENGES = [
  {
    title: "Retrato ambiental",
    description: "Retrata a alguien en su sitio: que el entorno cuente quién es tanto como su cara.",
    category: "PORTRAIT",
    minLevel: 1,
    xpReward: 120,
    estimatedMinutes: 30,
    thumbnailUrl: IMG.photographerPalms,
    lesson: "Retrato con luz natural",
    tips: [
      { topicCode: "APERTURE", title: "Abre el diafragma", body: "Entre f/2.8 y f/4 separas a la persona sin perder el lugar." },
      { topicCode: "FOCUS", title: "Enfoca el ojo más cercano", body: "Si el ojo está nítido, el retrato funciona." },
    ],
  },
  {
    title: "Paisaje con reflejo",
    description: "Busca agua en calma y compón para que el reflejo duplique las montañas o el cielo.",
    category: "LANDSCAPE",
    minLevel: 1,
    xpReward: 100,
    estimatedMinutes: 45,
    thumbnailUrl: IMG.lakeMountains,
    lesson: "Composición: regla de tercios y líneas guía",
    tips: [
      { topicCode: "COMPOSITION", title: "Horizonte al medio", body: "Aquí sí: centrarlo hace que el reflejo sea simétrico." },
      { topicCode: "APERTURE", title: "Cierra a f/8–f/11", body: "Todo nítido, del primer plano a las cumbres." },
    ],
  },
  {
    title: "Calle con bokeh",
    description: "Sal de noche a una calle iluminada y usa las luces desenfocadas como fondo.",
    category: "STREET",
    minLevel: 1,
    xpReward: 100,
    estimatedMinutes: 40,
    thumbnailUrl: IMG.bokehStreet,
    lesson: "El triángulo de exposición: ISO, apertura y velocidad",
    tips: [
      { topicCode: "APERTURE", title: "Diafragma muy abierto", body: "Cuanto menor el número f/, más grandes los círculos de luz." },
      { topicCode: "ISO", title: "Sube el ISO sin miedo", body: "Mejor algo de ruido que una foto movida." },
    ],
  },
  {
    title: "Estelas de luz",
    description: "Con trípode y una exposición larga, convierte los coches o el tranvía en líneas de luz.",
    category: "NIGHT",
    minLevel: 2,
    xpReward: 150,
    estimatedMinutes: 60,
    thumbnailUrl: IMG.cityNight,
    lesson: "Fotografía nocturna y larga exposición",
    tips: [
      { topicCode: "SHUTTER", title: "Empieza en 5 segundos", body: "Ajusta según la velocidad del tráfico." },
      { topicCode: "ISO", title: "ISO al mínimo", body: "Con trípode no necesitas subirlo: menos ruido." },
    ],
  },
  {
    title: "Macro en el jardín",
    description: "Acércate todo lo que puedas a un insecto o a una flor y enseña un detalle que no se ve a simple vista.",
    category: "MACRO",
    minLevel: 2,
    xpReward: 130,
    estimatedMinutes: 45,
    thumbnailUrl: IMG.butterfly,
    tips: [
      { topicCode: "FOCUS", title: "Enfoque manual", body: "Mueve el cuerpo adelante y atrás en vez de girar el anillo." },
      { topicCode: "SHUTTER", title: "1/250 o más rápido", body: "A tan poca distancia cualquier temblor se nota." },
    ],
  },
  {
    title: "Tema libre: tu hora dorada",
    description: "Sal la hora antes del atardecer y trae la foto que mejor cuente esa luz.",
    category: "FREE",
    minLevel: 1,
    xpReward: 80,
    estimatedMinutes: 60,
    thumbnailUrl: IMG.photographerWheat,
    lesson: "La hora dorada: luz cálida y sombras largas",
    tips: [{ topicCode: "LIGHT", title: "Contraluz", body: "Pon el sol detrás del sujeto y mide la luz en él." }],
  },
];

const REFERENCES = [
  {
    title: "La joven de la perla — Vermeer",
    kind: "PAINTING",
    description: "Una sola fuente lateral, suave, y un fondo negro que hace brillar la piel y la perla.",
    imageUrl: `${COMMONS}/thumb/0/0f/1665_Girl_with_a_Pearl_Earring.jpg/1280px-1665_Girl_with_a_Pearl_Earring.jpg`,
    difficulty: "BEGINNER",
    guides: [
      { aspect: "LIGHT", body: "Ventana a 45° de la cara; sin relleno para que la sombra caiga a negro." },
      { aspect: "LENS", body: "85 mm o similar, a media distancia." },
      { aspect: "EXPOSURE", body: "Mide en la mejilla iluminada y subexpón un tercio." },
      { aspect: "COLOR", body: "Azul y amarillo como únicos acentos." },
    ],
  },
  {
    title: "Autorretrato — Rembrandt",
    kind: "PAINTING",
    description: "El origen de la «luz Rembrandt»: un triángulo de luz en la mejilla en sombra.",
    imageUrl: `${COMMONS}/thumb/b/bd/Rembrandt_van_Rijn_-_Self-Portrait_-_Google_Art_Project.jpg/1280px-Rembrandt_van_Rijn_-_Self-Portrait_-_Google_Art_Project.jpg`,
    difficulty: "INTERMEDIATE",
    guides: [
      { aspect: "LIGHT", body: "Luz alta y lateral; gira la cara hasta que aparezca el triángulo bajo el ojo." },
      { aspect: "EXPOSURE", body: "Expón para las luces y deja que las sombras se pierdan." },
      { aspect: "COLOR", body: "Tonos cálidos y tierra; baja la saturación de todo lo demás." },
    ],
  },
  {
    title: "La vocación de San Mateo — Caravaggio",
    kind: "PAINTING",
    description: "Claroscuro: un haz de luz dura que entra en diagonal y señala lo importante.",
    imageUrl: `${COMMONS}/thumb/4/48/The_Calling_of_Saint_Matthew-Caravaggo_%281599-1600%29.jpg/1280px-The_Calling_of_Saint_Matthew-Caravaggo_%281599-1600%29.jpg`,
    difficulty: "ADVANCED",
    guides: [
      { aspect: "LIGHT", body: "Una sola fuente dura, alta y lateral, en una habitación oscura." },
      { aspect: "COMPOSITION", body: "Que la diagonal de luz lleve hasta el personaje principal." },
      { aspect: "EXPOSURE", body: "Mide en la zona iluminada; el resto, casi negro." },
    ],
  },
  {
    title: "Impresión, sol naciente — Monet",
    kind: "PAINTING",
    description: "Niebla, contraluz y un único punto naranja: el color como protagonista.",
    imageUrl: `${COMMONS}/thumb/5/59/Monet_-_Impression%2C_Sunrise.jpg/1280px-Monet_-_Impression%2C_Sunrise.jpg`,
    difficulty: "BEGINNER",
    guides: [
      { aspect: "LIGHT", body: "Amanecer con bruma, sol bajo en el encuadre." },
      { aspect: "COLOR", body: "Balance de blancos frío para que el sol naranja destaque." },
      { aspect: "COMPOSITION", body: "Siluetas pequeñas en primer plano para dar escala." },
    ],
  },
  {
    title: "Madre migrante — Dorothea Lange",
    kind: "PHOTOGRAPHER",
    description: "Retrato documental de 1936: encuadre cerrado, luz plana y la mirada fuera de cámara.",
    imageUrl: `${COMMONS}/thumb/5/54/Lange-MigrantMother02.jpg/1280px-Lange-MigrantMother02.jpg`,
    difficulty: "INTERMEDIATE",
    guides: [
      { aspect: "LIGHT", body: "Sombra abierta o día nublado: luz suave sin sombras duras." },
      { aspect: "LENS", body: "Normal o corto tele; acércate en vez de recortar." },
      { aspect: "COLOR", body: "Blanco y negro con contraste medio." },
    ],
  },
  {
    title: "Los Tetons y el río Snake — Ansel Adams",
    kind: "PHOTOGRAPHER",
    description: "Paisaje en blanco y negro con todo el rango tonal, del negro puro a la nieve.",
    imageUrl: `${COMMONS}/thumb/2/21/Adams_The_Tetons_and_the_Snake_River.jpg/1280px-Adams_The_Tetons_and_the_Snake_River.jpg`,
    difficulty: "ADVANCED",
    guides: [
      { aspect: "LENS", body: "Gran angular y f/11–f/16 para tener todo nítido." },
      { aspect: "EXPOSURE", body: "Expón para las sombras y revela para las luces (sistema de zonas)." },
      { aspect: "COMPOSITION", body: "Que la curva del río guíe hacia las montañas." },
    ],
  },
  {
    title: "El gabinete del doctor Caligari (1920)",
    kind: "FILM",
    description: "Expresionismo alemán: formas angulosas, contraste extremo y sombras pintadas.",
    imageUrl: `${COMMONS}/5/52/Das_Cabinet_des_Dr._Caligari.JPG`,
    difficulty: "ADVANCED",
    guides: [
      { aspect: "LIGHT", body: "Luz dura desde abajo o desde un lado para deformar las sombras." },
      { aspect: "COMPOSITION", body: "Busca líneas inclinadas: inclina la cámara si hace falta." },
      { aspect: "COLOR", body: "Duotono o blanco y negro muy contrastado." },
    ],
  },
];

let token = "";

async function call(method, path, body) {
  const response = await fetch(`${API}${path}`, {
    method,
    headers: { "Content-Type": "application/json", ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const text = await response.text();
  if (!response.ok) throw new Error(`${method} ${path} -> ${response.status} ${text.slice(0, 300)}`);
  return text ? JSON.parse(text) : null;
}

/** The management lists may come as a plain array or as a page object. */
const asList = (data) => (Array.isArray(data) ? data : (data?.content ?? data?.items ?? []));

async function ensure(kind, listPath, createPath, publishPath, items, toBody) {
  const existing = new Map(asList(await call("GET", `${listPath}?size=200`)).map((item) => [item.title, item]));
  const ids = new Map();
  for (const item of items) {
    let current = existing.get(item.title);
    if (!current) {
      current = await call("POST", createPath, toBody(item));
      console.log(`+ ${kind}: ${item.title}`);
    } else {
      console.log(`= ${kind}: ${item.title} (ya existía)`);
    }
    if (current.status !== "PUBLISHED") await call("POST", publishPath(current.id));
    ids.set(item.title, current.id);
  }
  return ids;
}

const login = await call("POST", "/api/auth/login", ADMIN);
token = login.accessToken;

const lessonIds = await ensure(
  "clase",
  "/api/instructor/lessons",
  "/api/instructor/lessons",
  (id) => `/api/instructor/lessons/${id}/publish`,
  LESSONS,
  (lesson) => lesson,
);

const challengeIds = await ensure(
  "reto",
  "/api/admin/challenges",
  "/api/admin/challenges",
  (id) => `/api/admin/challenges/${id}/publish`,
  CHALLENGES,
  ({ lesson, ...challenge }) => ({ ...challenge, lessonId: lesson ? lessonIds.get(lesson) : null }),
);

await ensure(
  "referencia",
  "/api/admin/references",
  "/api/admin/references",
  (id) => `/api/admin/references/${id}/publish`,
  REFERENCES,
  (reference) => reference,
);

const today = new Date().toISOString().slice(0, 10);
await call("PUT", `/api/admin/challenges/daily/${today}`, { challengeId: challengeIds.get("Tema libre: tu hora dorada") });
console.log(`Reto del día (${today}) listo. Contenido de demo sembrado en ${API}.`);
