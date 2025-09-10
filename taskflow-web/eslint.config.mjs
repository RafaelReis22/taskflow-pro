import { dirname } from "path";
import { fileURLToPath } from "url";
import { FlatCompat } from "@eslint/eslintrc";

const __filename = fileURLToPath(import.meta.url);
const __dirname = dirname(__filename);

const compat = new FlatCompat({
  baseDirectory: __dirname,
});

const eslintConfig = [
  ...compat.extends("next/core-web-vitals", "next/typescript"),
  {
    rules: {
      // Proibido: exposição de dados sensíveis via console
      "no-console": ["warn", { allow: ["error", "warn"] }],
      // Preferência por const
      "prefer-const": "error",
      // Sem variáveis não utilizadas
      "@typescript-eslint/no-unused-vars": [
        "error",
        { argsIgnorePattern: "^_", varsIgnorePattern: "^_" },
      ],
      // Sem any explícito
      "@typescript-eslint/no-explicit-any": "warn",
    },
  },
];

export default eslintConfig;
