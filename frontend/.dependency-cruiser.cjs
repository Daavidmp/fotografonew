/**
 * dependency-cruiser: architectural boundaries of `src/`.
 *
 * Direction: shared -> domains -> app. A domain is reached only through its `index.ts`.
 * Run: pnpm arch
 */

/** @type {import('dependency-cruiser').IConfiguration} */
module.exports = {
  forbidden: [
    {
      name: "no-domain-cycles",
      comment:
        "The domain graph must stay acyclic. Push the shared piece down to the kernel or invert one dependency.",
      severity: "error",
      from: { path: "^src/domains/" },
      to: { circular: true },
    },
    {
      name: "shared-no-domain",
      comment: "The shared kernel must never import a domain.",
      severity: "error",
      from: { path: "^src/shared/" },
      to: { path: "^src/domains/" },
    },
    {
      name: "domains-no-app",
      comment: "A domain must never import the app layer (composition root).",
      severity: "error",
      from: { path: "^src/domains/" },
      to: { path: "^src/app/" },
    },
    {
      name: "shared-no-app",
      comment: "The shared kernel must never import the app layer.",
      severity: "error",
      from: { path: "^src/shared/" },
      to: { path: "^src/app/" },
    },
    {
      name: "no-deep-cross-domain",
      comment:
        "Deep import into another domain's internals. Import another domain only through `~/domains/<domain>` (its index.ts).",
      severity: "error",
      from: { path: "^src/domains/([^/]+)/" },
      to: {
        path: "^src/domains/([^/]+)/",
        pathNot: ["^src/domains/$1/", "^src/domains/[^/]+/index\\.ts$"],
      },
    },
  ],
  options: {
    doNotFollow: { path: "node_modules" },
    exclude: { path: "\\.spec\\.ts$" },
    tsConfig: { fileName: "tsconfig.json" },
    enhancedResolveOptions: {
      extensions: [".ts", ".vue", ".json"],
      exportsFields: ["exports"],
      conditionNames: ["import", "require", "node", "default", "types"],
    },
  },
};
