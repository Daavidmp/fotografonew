#!/usr/bin/env node
// Runs every quality gate and prints one summary line per gate. A red gate is fixed, never baselined.
//
//   pnpm gates                 all gates
//   pnpm gates --only lint,test

import { spawnSync } from "node:child_process";

const GATES = [
  { id: "lint", command: "pnpm", args: ["lint"] },
  { id: "format", command: "pnpm", args: ["format:check"] },
  { id: "type-check", command: "pnpm", args: ["type-check"] },
  { id: "test", command: "pnpm", args: ["test"] },
  { id: "verify", command: "pnpm", args: ["verify"] },
  { id: "arch", command: "pnpm", args: ["arch"] },
  { id: "knip", command: "pnpm", args: ["knip"] },
  { id: "build", command: "pnpm", args: ["build"] },
];

const onlyArgument = process.argv.indexOf("--only");
const only = onlyArgument >= 0 ? process.argv[onlyArgument + 1].split(",") : null;

const results = [];
for (const gate of GATES.filter((candidate) => !only || only.includes(candidate.id))) {
  const started = Date.now();
  const run = spawnSync(gate.command, gate.args, { stdio: "inherit", shell: true });
  results.push({
    id: gate.id,
    ok: run.status === 0,
    seconds: Math.round((Date.now() - started) / 1000),
  });
}

console.log("\n── gates ──");
for (const { id, ok, seconds } of results)
  console.log(`${ok ? "PASS" : "FAIL"}  ${id.padEnd(11)} ${seconds}s`);
process.exit(results.every((result) => result.ok) ? 0 : 1);
