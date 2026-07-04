import { renderHook, waitFor } from "@testing-library/react";
import {
  useNotificationPolling,
  useNotificationStore,
} from "@/hooks/useNotificationPolling";
import { apiClient } from "@/lib/api/axios";
import type { Notification } from "@/lib/types";

jest.mock("@/lib/api/axios", () => ({
  apiClient: { get: jest.fn() },
}));

const mockGet = apiClient.get as jest.Mock;

const notifNaoLida: Notification = {
  id: "n1",
  type: "TASK_ASSIGNED",
  title: "Tarefa atribuída a você",
  message: '"Tarefa teste" foi atribuída a você.',
  read: false,
  createdAt: "2026-01-10T12:00:00Z",
};

const notifLida: Notification = {
  id: "n2",
  type: "COMMENT_ADDED",
  title: "Novo comentário",
  message: "Comentário na tarefa",
  read: true,
  createdAt: "2026-01-09T12:00:00Z",
};

// Regressão: o backend real (NotificationController) devolve
// GET /notifications como { success, data: Notification[], timestamp }
// — uma lista simples, sem paginação e ignorando query params como
// "read"/"size". A versão anterior deste hook lia
// res.data.content/res.data.totalElements diretamente (um formato de
// Page do Spring que esse endpoint nunca retornou), então o contador de
// não lidas ficava sempre em 0 e o badge do sidebar nunca aparecia,
// mesmo havendo notificações não lidas reais. Estes testes travam o
// contrato correto: contagem vem de /notifications/unread-count e os
// itens são filtrados a partir da lista completa de /notifications.
describe("useNotificationPolling", () => {
  beforeEach(() => {
    jest.clearAllMocks();
    useNotificationStore.setState({ unreadCount: 0, items: [] });
  });

  it("usa o endpoint dedicado de contagem, não um campo inexistente da lista", async () => {
    mockGet.mockImplementation((url: string) => {
      if (url === "/notifications/unread-count") {
        return Promise.resolve({ data: { data: { count: 1 } } });
      }
      if (url === "/notifications") {
        return Promise.resolve({ data: { data: [notifNaoLida, notifLida] } });
      }
      throw new Error(`URL inesperada: ${url}`);
    });

    renderHook(() => useNotificationPolling());

    await waitFor(() => {
      expect(useNotificationStore.getState().unreadCount).toBe(1);
    });
  });

  it("deriva os itens não lidos filtrando a lista completa no cliente", async () => {
    mockGet.mockImplementation((url: string) => {
      if (url === "/notifications/unread-count") {
        return Promise.resolve({ data: { data: { count: 1 } } });
      }
      if (url === "/notifications") {
        return Promise.resolve({ data: { data: [notifNaoLida, notifLida] } });
      }
      throw new Error(`URL inesperada: ${url}`);
    });

    renderHook(() => useNotificationPolling());

    await waitFor(() => {
      expect(useNotificationStore.getState().items).toEqual([notifNaoLida]);
    });
  });

  it("não trava a contagem em zero quando a resposta não tem content/totalElements", async () => {
    // Simula o formato real do backend (sem "content" nem "totalElements"),
    // que é exatamente o que quebrava a implementação antiga.
    mockGet.mockImplementation((url: string) => {
      if (url === "/notifications/unread-count") {
        return Promise.resolve({ data: { data: { count: 3 } } });
      }
      return Promise.resolve({ data: { data: [] } });
    });

    renderHook(() => useNotificationPolling());

    await waitFor(() => {
      expect(useNotificationStore.getState().unreadCount).toBe(3);
    });
  });

  it("ignora erros de rede silenciosamente sem quebrar o polling", async () => {
    mockGet.mockRejectedValue(new Error("network error"));

    renderHook(() => useNotificationPolling());

    await waitFor(() => {
      expect(mockGet).toHaveBeenCalled();
    });
    expect(useNotificationStore.getState().unreadCount).toBe(0);
  });
});
