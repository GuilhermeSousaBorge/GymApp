import { defineConfig, globalIgnores } from "eslint/config";
import nextVitals from "eslint-config-next/core-web-vitals";
import nextTs from "eslint-config-next/typescript";
import pluginQuery from "@tanstack/eslint-plugin-query";

// Regras do Next (Core Web Vitals + TypeScript) e as boas práticas do TanStack Query.
export default defineConfig([
  ...nextVitals,
  ...nextTs,
  ...pluginQuery.configs["flat/recommended"],
  globalIgnores([
    ".next/**",
    "out/**",
    "build/**",
    "next-env.d.ts",
    // gerado por "pnpm api:types": não é editado à mão
    "src/lib/api/schema.d.ts",
  ]),
]);
