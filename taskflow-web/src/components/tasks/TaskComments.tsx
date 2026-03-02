"use client";

import { useRef } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { Avatar } from "@/components/ui/avatar";
import { Button } from "@/components/ui/button";
import { Textarea } from "@/components/ui/textarea";
import { Spinner } from "@/components/ui/spinner";
import { apiClient } from "@/lib/api/axios";
import { formatRelative } from "@/lib/utils";
import { getErrorMessage } from "@/lib/utils";
import type { Comment } from "@/lib/types";

const schema = z.object({
  content: z.string().min(1, "Comentário não pode estar vazio").max(2000),
});
type FormData = z.infer<typeof schema>;

interface TaskCommentsProps {
  orgId: string;
  projectId: string;
  taskId: string;
}

export function TaskComments({ orgId, projectId, taskId }: TaskCommentsProps) {
  const qc = useQueryClient();
  const bottomRef = useRef<HTMLDivElement>(null);

  const { data: comments = [], isLoading } = useQuery({
    queryKey: ["comments", orgId, projectId, taskId],
    queryFn: async () => {
      const res = await apiClient.get<{ content: Comment[] }>(
        `/organizations/${orgId}/projects/${projectId}/tasks/${taskId}/comments`
      );
      return res.data.content;
    },
    enabled: !!orgId && !!projectId && !!taskId,
  });

  const { register, handleSubmit, reset, formState: { isSubmitting } } = useForm<FormData>({
    resolver: zodResolver(schema),
  });

  const addMutation = useMutation({
    mutationFn: async (body: FormData) => {
      const res = await apiClient.post<Comment>(
        `/organizations/${orgId}/projects/${projectId}/tasks/${taskId}/comments`,
        body
      );
      return res.data;
    },
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ["comments", orgId, projectId, taskId] });
      reset();
      setTimeout(() => bottomRef.current?.scrollIntoView({ behavior: "smooth" }), 100);
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  return (
    <section aria-label="Comentários" className="space-y-4">
      <h3 className="text-sm font-semibold text-[var(--color-text)]">
        Comentários {comments.length > 0 && `(${comments.length})`}
      </h3>

      {isLoading ? (
        <div className="flex justify-center py-4">
          <Spinner size="sm" />
        </div>
      ) : comments.length === 0 ? (
        <p className="text-sm text-[var(--color-text-muted)] py-2">
          Nenhum comentário ainda. Seja o primeiro!
        </p>
      ) : (
        <ul className="space-y-4 max-h-64 overflow-y-auto pr-1">
          {comments.map((comment) => (
            <li key={comment.id} className="flex gap-3">
              <Avatar
                src={comment.author.avatarUrl}
                name={comment.author.name}
                size="sm"
                className="shrink-0 mt-0.5"
              />
              <div className="flex-1 min-w-0">
                <div className="flex items-baseline gap-2 flex-wrap">
                  <span className="text-sm font-medium text-[var(--color-text)]">
                    {comment.author.name}
                  </span>
                  <span className="text-xs text-[var(--color-text-muted)]">
                    {formatRelative(comment.createdAt)}
                  </span>
                </div>
                <p className="mt-1 text-sm text-[var(--color-text)] leading-relaxed whitespace-pre-wrap break-words">
                  {comment.content}
                </p>
              </div>
            </li>
          ))}
          <div ref={bottomRef} />
        </ul>
      )}

      <form
        onSubmit={handleSubmit((d) => addMutation.mutateAsync(d))}
        className="space-y-2"
      >
        <Textarea
          placeholder="Adicionar comentário…"
          rows={3}
          {...register("content")}
        />
        <div className="flex justify-end">
          <Button type="submit" size="sm" loading={isSubmitting}>
            Comentar
          </Button>
        </div>
      </form>
    </section>
  );
}
