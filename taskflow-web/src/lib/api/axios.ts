import axios from "axios";

// Permite que uma chamada pontual (ex: sondar se o usuário está logado
// numa página pública como /invite/[token]) opte por não disparar o
// redirect forçado abaixo — sem isso, qualquer 401 nessas páginas
// chuta o usuário pro /auth/login antes da própria página conseguir
// mostrar sua UI de "faça login ou crie conta" com contexto do convite.
declare module "axios" {
  export interface AxiosRequestConfig {
    skipAuthRedirect?: boolean;
  }
}

// Base URL points to Next.js API Routes (BFF layer) — never to the backend directly
const API_BASE_URL = "/api";

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 30000,
  headers: {
    "Content-Type": "application/json",
  },
  withCredentials: true,  // Sends HttpOnly cookies automatically
});

// Endpoints públicos de autenticação: um 401 aqui é uma resposta de negócio
// normal (credenciais inválidas, sem SSO, etc.), não uma sessão expirada —
// nunca deve disparar refresh silencioso nem redirect forçado.
const AUTH_ENDPOINTS = [
  "/auth/login",
  "/auth/register",
  "/auth/refresh",
  "/auth/sso/check",
  "/auth/forgot-password",
  "/auth/reset-password",
  "/auth/verify-email",
  "/auth/mfa/verify",
];

function isAuthEndpoint(url?: string): boolean {
  if (!url) return false;
  return AUTH_ENDPOINTS.some((endpoint) => url.includes(endpoint));
}

// Response interceptor — global error handling
apiClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;

    // Token expired: attempt refresh via BFF (nunca para os próprios
    // endpoints de auth, senão um 401 esperado vira um redirect forçado
    // que aborta a requisição original em andamento).
    if (
      error.response?.status === 401 &&
      !originalRequest._retry &&
      !isAuthEndpoint(originalRequest?.url)
    ) {
      originalRequest._retry = true;

      try {
        await axios.post("/api/auth/refresh", {}, { withCredentials: true });
        return apiClient(originalRequest);
      } catch {
        // Refresh failed — redirect to login, a menos que quem chamou
        // tenha marcado essa sondagem como silenciosa (ver skipAuthRedirect).
        if (!originalRequest?.skipAuthRedirect) {
          window.location.href = "/auth/login";
        }
        return Promise.reject(error);
      }
    }

    // 403 — access denied
    if (error.response?.status === 403) {
      // Could dispatch a global event here for the UI to handle
    }

    return Promise.reject(error);
  }
);
