#!/usr/bin/env node
// Structural architecture verifier: the fitness functions that oxlint (textual import rules) and
// dependency-cruiser (the import graph) cannot express, because they are about files on disk and naming.
//
//   pnpm verify
//
// A domain is `src/domains/<kebab-case>/` and is split by KIND, one folder each:
//   components/   .vue pieces (never a page)             composables/   use<X>.ts
//   pages/        the views, <Name>Page.vue              transformers/  <stem>.transformer.ts
//   services/     <stem>.service.ts (the only HTTP)      stores/        <stem>.store.ts (Pinia setup stores)
//   lib/          optional pure helpers
// plus `index.ts` (the public API) and `<domain>.routes.ts` at the root. Specs sit next to what they test.
//
// Rules (each prints its id):
//   index            every domain has a public-API barrel `index.ts`
//   domain-root      a domain root holds only index.ts, <domain>.routes.ts, <domain>.arch.json and the kind folders
//   folder-kind      each kind folder holds only the file shape its kind allows
//   naming           domain folders kebab-case; .vue files PascalCase
//   page-via-routes  a *Page.vue is imported only by its own <domain>.routes.ts
//   http-via-service only services (and the interceptors plugin) import the HTTP client
//   endpoint-private a `/api/...` literal lives only in a service module
//   no-star-export   no `export * from`
//   shared-prefix    kernel components are Ui*, Layout* or Feature*
//   agnostic-prefix  a domain component never carries Ui*, Layout* or Feature*
//   the-prefix       The*.vue only in src/app/components
//   group-prefix     a domain component is <Group><Purpose>, <Group> = the domain stem or a declared subsystem
//   store-setup      every store is a setup store
//   palette          a hex colour lives only in colors.css
//   no-console-log   no console.log left behind
//   locale-parity    every locale namespace exists in es and en with the same keys
//   unique-nav-id    navigation entry ids are unique

import { existsSync, readdirSync, readFileSync, statSync } from "node:fs";
import { basename, join, relative, sep } from "node:path";

const ROOT = new URL("..", import.meta.url).pathname.replace(/^\/([A-Za-z]:)/, "$1");
const SRC = join(ROOT, "src");
const DOMAINS = join(SRC, "domains");

const KIND_FOLDERS = [
  "components",
  "composables",
  "pages",
  "services",
  "stores",
  "transformers",
  "lib",
];
const KEBAB_CASE = /^[a-z][a-z0-9]*(-[a-z0-9]+)*$/;
const PASCAL_CASE = /^[A-Z][A-Za-z0-9]*$/;

const problems = [];
const report = (rule, file, message) =>
  problems.push(`[${rule}] ${relative(ROOT, file).split(sep).join("/")}: ${message}`);

function walk(dir) {
  if (!existsSync(dir)) return [];
  return readdirSync(dir).flatMap((entry) => {
    const full = join(dir, entry);
    return statSync(full).isDirectory() ? walk(full) : [full];
  });
}

const isSpec = (file) => file.endsWith(".spec.ts");
const rel = (file) => relative(SRC, file).split(sep).join("/");
const files = walk(SRC);
const source = (file) => readFileSync(file, "utf8");
const pascal = (kebab) =>
  kebab
    .split("-")
    .map((w) => w[0].toUpperCase() + w.slice(1))
    .join("");

const domains = existsSync(DOMAINS)
  ? readdirSync(DOMAINS).filter((entry) => statSync(join(DOMAINS, entry)).isDirectory())
  : [];

// ── Domain structure ─────────────────────────────────────────────────────────────────────────────
for (const domain of domains) {
  const dir = join(DOMAINS, domain);
  if (!KEBAB_CASE.test(domain)) report("naming", dir, "domain folders are kebab-case");
  if (!existsSync(join(dir, "index.ts")))
    report("index", dir, "a domain exposes a public-API barrel index.ts");

  const rootFiles = [
    `index.ts`,
    `${domain}.routes.ts`,
    `${domain}.routes.spec.ts`,
    `${domain}.arch.json`,
  ];
  for (const entry of readdirSync(dir)) {
    const full = join(dir, entry);
    const isDir = statSync(full).isDirectory();
    if (isDir && !KIND_FOLDERS.includes(entry)) {
      report(
        "domain-root",
        full,
        `unknown folder; a domain splits into ${KIND_FOLDERS.join(", ")}`,
      );
    } else if (!isDir && !rootFiles.includes(entry) && !entry.endsWith(".routes.ts")) {
      report(
        "domain-root",
        full,
        "a domain root holds only index.ts, <domain>.routes.ts and <domain>.arch.json",
      );
    }
  }
}

const KIND_SHAPES = {
  services: { test: (n) => n.endsWith(".service.ts"), expected: "<stem>.service.ts" },
  stores: { test: (n) => n.endsWith(".store.ts"), expected: "<stem>.store.ts" },
  transformers: { test: (n) => n.endsWith(".transformer.ts"), expected: "<stem>.transformer.ts" },
  composables: { test: (n) => /^use[A-Z][A-Za-z0-9]*\.ts$/.test(n), expected: "use<X>.ts" },
  pages: { test: (n) => /^[A-Z][A-Za-z0-9]*Page\.vue$/.test(n), expected: "<Name>Page.vue" },
  components: { test: (n) => n.endsWith(".vue"), expected: "<Group><Purpose>.vue" },
};

for (const file of files.filter((f) => f.startsWith(DOMAINS) && !isSpec(f))) {
  const [domain, kind, ...rest] = rel(file).replace("domains/", "").split("/");
  const shape = KIND_SHAPES[kind];
  if (shape && rest.length > 0 && !shape.test(basename(file))) {
    report("folder-kind", file, `${kind}/ holds ${shape.expected}`);
  }
  if (kind === "components" && /Page\.vue$/.test(file))
    report("folder-kind", file, "a page belongs in pages/");
}

// ── Naming and prefixes ──────────────────────────────────────────────────────────────────────────
for (const file of files.filter((f) => f.endsWith(".vue"))) {
  const name = basename(file, ".vue");
  if (!PASCAL_CASE.test(name)) report("naming", file, ".vue files are PascalCase");

  if (name.startsWith("The") && !rel(file).startsWith("app/components/")) {
    report(
      "the-prefix",
      file,
      "The* is single-instance app chrome, allowed only in src/app/components",
    );
  }
  if (rel(file).startsWith("shared/components/") && !/^(Ui|Layout|Feature)[A-Z]/.test(name)) {
    report("shared-prefix", file, "kernel components are Ui*, Layout* or Feature*");
  }
  if (file.startsWith(DOMAINS)) {
    const domain = rel(file).split("/")[1];
    if (/^(Ui|Layout|Feature)[A-Z]/.test(name)) {
      report(
        "agnostic-prefix",
        file,
        "Ui*/Layout*/Feature* name the agnostic layer; a domain component knows the product",
      );
    }
    if (!/Page$/.test(name)) {
      const archFile = join(DOMAINS, domain, `${domain}.arch.json`);
      const subsystems = existsSync(archFile)
        ? Object.keys(JSON.parse(source(archFile)).subsystems ?? {})
        : [];
      const stem = pascal(domain);
      const groups = [stem, stem.replace(/ies$/, "y"), stem.replace(/s$/, ""), ...subsystems];
      if (!groups.some((group) => name.startsWith(group))) {
        report(
          "group-prefix",
          file,
          `start the name with ${groups[0]} (or a subsystem declared in ${domain}.arch.json)`,
        );
      }
    }
  }
}

// ── Imports ──────────────────────────────────────────────────────────────────────────────────────
for (const file of files.filter((f) => /\.(ts|vue)$/.test(f))) {
  const text = source(file);
  const where = rel(file);

  if (/export\s+\*\s+from/.test(text))
    report("no-star-export", file, "a barrel enumerates what it publishes");

  if (!isSpec(file)) {
    if (/console\.log\(/.test(text)) report("no-console-log", file, "remove the debug log");
    if (/defineStore\(\s*["'][^"']+["']\s*,\s*\{/.test(text))
      report("store-setup", file, "use the setup-store shape");
    if (/#[0-9a-fA-F]{6}\b/.test(text) && !where.endsWith("styles/colors.css")) {
      report("palette", file, "a hex colour lives only in shared/styles/colors.css");
    }
  }

  const importsHttpClient = [
    ...text.matchAll(
      /import\s+(?:type\s+)?([^;]*?)\s+from\s+["']~\/shared\/services\/httpClient["']/g,
    ),
  ];
  for (const [, specifier] of importsHttpClient) {
    const onlyCancellation = specifier.replace(/\s/g, "") === "{isRequestCancelled}";
    const isTypeOnly = /^type\s|^\{\s*type\s/.test(specifier.trim());
    const allowed =
      /(^|\/)services\//.test(where) ||
      where === "app/plugins/interceptors.ts" ||
      isSpec(file) ||
      onlyCancellation ||
      isTypeOnly;
    if (!allowed) report("http-via-service", file, "only a service module imports the HTTP client");
  }

  const isServiceModule = /(^|\/)services\//.test(where);
  if (
    !isSpec(file) &&
    !isServiceModule &&
    /["'`]\/api\//.test(text) &&
    where !== "app/plugins/interceptors.ts"
  ) {
    report("endpoint-private", file, "an endpoint path lives only in its service module");
  }

  // `LayoutPage.vue` is a kernel component, not a view: only what lives under a `pages/` folder counts.
  const importsAPage = /(?:from\s+|import\(\s*)["'][^"']*\/pages\/[^"']*Page\.vue["']/.test(text);
  if (importsAPage && !isSpec(file) && !/\.routes\.ts$/.test(file)) {
    report("page-via-routes", file, "a page is imported only by its <domain>.routes.ts");
  }
}

// ── Locales: es and en carry the same namespaces and the same keys ──────────────────────────────
const localeDir = join(SRC, "shared", "locales");
const flatten = (value, prefix = "") =>
  Object.entries(value).flatMap(([key, v]) =>
    v && typeof v === "object" ? flatten(v, `${prefix}${key}.`) : [`${prefix}${key}`],
  );
const namespaces = new Set(
  ["es", "en"].flatMap((lang) =>
    existsSync(join(localeDir, lang)) ? readdirSync(join(localeDir, lang)) : [],
  ),
);
for (const namespace of namespaces) {
  const [es, en] = ["es", "en"].map((lang) => join(localeDir, lang, namespace));
  if (!existsSync(es) || !existsSync(en)) {
    report("locale-parity", existsSync(es) ? en : es, "this namespace exists in only one language");
    continue;
  }
  const keysEs = new Set(flatten(JSON.parse(source(es))));
  const keysEn = new Set(flatten(JSON.parse(source(en))));
  for (const key of keysEs) if (!keysEn.has(key)) report("locale-parity", en, `missing key ${key}`);
  for (const key of keysEn) if (!keysEs.has(key)) report("locale-parity", es, `missing key ${key}`);
}

// ── Navigation ids are unique ────────────────────────────────────────────────────────────────────
const navigation = join(SRC, "app", "navigation.ts");
if (existsSync(navigation)) {
  const ids = [...source(navigation).matchAll(/\bid:\s*"([^"]+)"/g)].map((m) => m[1]);
  const duplicated = ids.filter((id, index) => ids.indexOf(id) !== index);
  for (const id of new Set(duplicated))
    report("unique-nav-id", navigation, `duplicate navigation id "${id}"`);
}

if (problems.length > 0) {
  console.error(problems.join("\n"));
  console.error(`\nverify: ${problems.length} problem(s)`);
  process.exit(1);
}
console.log(`verify: ok (${domains.length} domains, ${files.length} files)`);
