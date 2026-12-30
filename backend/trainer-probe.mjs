// Offline payload and report helpers for a separately approved one-shot test.
// No credentials, network transport or automatic retries.
import { completionSettings } from "../supabase/functions/fitness-chat/handler.ts";

export const introduction = {
  ...completionSettings,
  messages: [
    { role: "system", content: "Reply in one short sentence." },
    { role: "user", content: "Hello, introduce yourself as my personal fitness trainer." },
  ],
};

export function summarizeCompletion(data) {
  const first = data.choices?.[0];
  const text = first?.message?.content;
  const visible = typeof text === "string" && text.trim().length > 0;
  return {
    complete: first?.finish_reason === "stop" && visible,
    finish: first?.finish_reason ?? null,
    reply: visible ? text : null,
    input: data.usage?.prompt_tokens ?? null,
    output: data.usage?.completion_tokens ?? null,
    total: data.usage?.total_tokens ?? null,
    reasoningTokens: data.usage?.completion_tokens_details?.reasoning_tokens ??
      data.usage?.reasoning_tokens ?? null,
  };
}
