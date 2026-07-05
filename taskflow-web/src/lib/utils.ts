import { clsx, type ClassValue } from "clsx";
import { twMerge } from "tailwind-merge";
import { formatDistance, format, parseISO } from "date-fns";
import { ptBR } from "date-fns/locale";
import { isAxiosError } from "axios";

export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs));
}

export function formatDate(date: string | Date): string {
  const d = typeof date === "string" ? parseISO(date) : date;
  return format(d, "dd/MM/yyyy");
}

export function formatDateTime(date: string | Date): string {
  const d = typeof date === "string" ? parseISO(date) : date;
  return format(d, "dd/MM/yyyy 'às' HH:mm");
}

export function formatRelative(date: string | Date): string {
  const d = typeof date === "string" ? parseISO(date) : date;
  return formatDistance(d, new Date(), { addSuffix: true, locale: ptBR });
}

export function truncate(text: string, length: number): string {
  if (text.length <= length) return text;
  return `${text.slice(0, length)}…`;
}

export function formatBytes(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`;
  const units = ["KB", "MB", "GB"];
  let value = bytes / 1024;
  let unitIndex = 0;
  while (value >= 1024 && unitIndex < units.length - 1) {
    value /= 1024;
    unitIndex++;
  }
  return `${value.toFixed(value < 10 ? 1 : 0)} ${units[unitIndex]}`;
}

export function initials(name: string): string {
  return name
    .split(" ")
    .slice(0, 2)
    .map((n) => n[0])
    .join("")
    .toUpperCase();
}

/** Gera um slug válido (letras minúsculas, números e hífens) a partir de um
 * texto livre — os endpoints de organização e projeto exigem slug. */
export function slugify(text: string): string {
  return text
    .normalize("NFD")
    .replace(/[̀-ͯ]/g, "")
    .toLowerCase()
    .trim()
    .replace(/[^a-z0-9]+/g, "-")
    .replace(/^-+|-+$/g, "")
    .slice(0, 100);
}

export function getErrorMessage(error: unknown): string {
  // Erro do axios sem response (ERR_NETWORK, timeout, servidor fora do ar)
  // — nesses casos error.message é sempre o texto genérico em inglês do
  // axios ("Network Error"), que não diz nada útil pro usuário. Precisa
  // ser checado antes de qualquer outro branch.
  if (isAxiosError(error) && !error.response) {
    return "Não foi possível conectar ao servidor. Verifique sua internet e tente novamente.";
  }

  // Erros do axios trazem a mensagem real do backend em
  // error.response.data.message — error.message é só um texto genérico
  // do axios ("Request failed with status code 422"), então precisa
  // checar isso ANTES de cair no Error.message.
  if (
    typeof error === "object" &&
    error !== null &&
    "response" in error &&
    typeof (error as { response?: unknown }).response === "object"
  ) {
    const response = (error as { response?: { status?: number; data?: unknown } }).response;
    const data = response?.data;
    if (
      typeof data === "object" &&
      data !== null &&
      "message" in data &&
      typeof (data as { message: unknown }).message === "string"
    ) {
      return (data as { message: string }).message;
    }
    if (response?.status === 429) {
      return "Muitas tentativas em pouco tempo. Aguarde um momento e tente novamente.";
    }
  }
  if (error instanceof Error) return error.message;
  if (
    typeof error === "object" &&
    error !== null &&
    "message" in error &&
    typeof (error as { message: unknown }).message === "string"
  ) {
    return (error as { message: string }).message;
  }
  return "Ocorreu um erro inesperado";
}
