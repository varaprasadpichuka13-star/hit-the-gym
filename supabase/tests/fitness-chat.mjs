import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync, existsSync } from "node:fs";
import { makeHandler } from "../functions/fitness-chat/handler.ts";
import { introduction, summarizeCompletion } from "../../backend/trainer-probe.mjs";

test("direct introduction probe distinguishes the recorded empty result from a reply", () => {
  assert.equal(introduction.model, "sarvam-105b-conversations");
  assert.equal(introduction.messages.at(-1).content, "Hello, introduce yourself as my personal fitness trainer.");
  const recorded = summarizeCompletion({
    choices: [{ finish_reason: "length", message: { content: "" } }],
    usage: { prompt_tokens: 20, completion_tokens: 64, total_tokens: 84 },
  });
  assert.deepEqual(recorded, { complete: false, finish: "length", reply: null,
    input: 20, output: 64, total: 84, reasoningTokens: null });
  const mock = summarizeCompletion({
    choices: [{ finish_reason: "stop", message: { content: "Hello!", reasoning_content: "private" } }],
    usage: { completion_tokens_details: { reasoning_tokens: 0 } },
  });
  assert.equal(mock.complete, true);
  assert.equal(mock.reasoningTokens, 0);
  assert.equal(mock.reply, "Hello!");
  assert.ok(!JSON.stringify(mock).includes("private"));
});

const sample = { language: "Tenglish", question: "progress ela undi?", history: [],
  allowed: ["progress", "help", "unknown"] };
function fixture({ user = "pilot", mode = "approved-test", key = "dummy", status = 200,
  content = '{"choice":"progress"}', finish = "stop", expected = sample } = {}) {
  const env = { SUPABASE_URL: "https://test.invalid", SUPABASE_ANON_KEY: "public",
    FITNESS_PILOT_USER: "pilot", SARVAM_API_KEY: key, FITNESS_CHAT_MODE: mode };
  let calls = 0;
  const handler = makeHandler(k => env[k], async (url, options) => {
    if (url === "https://test.invalid/auth/v1/user") return Response.json({ id: user, email_confirmed_at: "verified", is_anonymous: false });
    calls++;
    assert.equal(url, "https://api.sarvam.ai/v2/chat/completions");
    assert.equal(options.headers["api-subscription-key"], "dummy");
    assert.equal(options.headers.Authorization, undefined);
    const body = JSON.parse(options.body);
    assert.equal(body.model, "sarvam-105b-conversations");
    assert.equal(body.stream, false);
    assert.equal(body.max_tokens, 64);
    assert.equal("reasoning_effort" in body, false);
    assert.deepEqual(body.response_format, { type: "json_object" });
    assert.equal(body.messages[0].role, "system");
    assert.deepEqual(JSON.parse(body.messages[1].content), expected);
    if (!status) throw Error("timeout");
    return Response.json({ choices: [{ finish_reason: finish, message: { content } }] }, { status });
  });
  return {
    send: (data = sample, headers = { Authorization: "Bearer fake" }) =>
      handler(new Request("https://test.invalid", { method: "POST", headers, body: JSON.stringify(data) })),
    calls: () => calls,
  };
}

const android = new URL("../../android/app/build/coach-contract.json", import.meta.url);
test("deployed entrypoint blocks provider calls even with test mode configured", async () => {
  const originalFetch = globalThis.fetch;
  let handler;
  const names = [];
  const calls = [];
  try {
    globalThis.Deno = {
      serve(fn) { handler = fn; },
      env: { get(name) {
        names.push(name);
        return { FITNESS_CHAT_MODE: "approved-test", FITNESS_PILOT_USER: "pilot",
          SUPABASE_URL: "https://test.invalid", SARVAM_API_KEY: "dummy" }[name];
      } },
    };
    globalThis.fetch = async url => {
      calls.push(url);
      return Response.json({ id: "pilot", email_confirmed_at: "verified", is_anonymous: false });
    };
    await import("../functions/fitness-chat/index.ts");
    const res = await handler(new Request("https://test.invalid", {
      method: "POST", headers: { Authorization: "Bearer fake" }, body: JSON.stringify(sample),
    }));
    assert.equal(res.status, 503);
    assert.ok(names.includes("SARVAM_API_KEY"));
    assert.deepEqual(calls, ["https://test.invalid/auth/v1/user"]);
  } finally {
    globalThis.fetch = originalFetch;
    delete globalThis.Deno;
  }
});

test("Android request through Edge handler and simulated Sarvam", { skip: !existsSync(android) }, async () => {
  const expected = JSON.parse(readFileSync(android, "utf8"));
  const f = fixture({ expected });
  assert.deepEqual(await (await f.send(expected)).json(), { choice: "progress" });
  assert.equal(f.calls(), 1);
});

test("pilot only, explicit enable required", async () => {
  const mock = fixture();
  assert.equal((await mock.send(sample, {})).status, 401);
  assert.equal(mock.calls(), 0);
  for (const options of [{ user: "other" }, { mode: "off" }, { key: "" }]) {
    const f = fixture(options);
    assert.equal((await f.send()).status, options.user ? 403 : 503);
    assert.equal(f.calls(), 0);
  }
});

test("reject invalid input before provider", async () => {
  const f = fixture();
  for (const change of [{ question: "" }, { language: "xx" }, { allowed: ["100 kg"] },
    { history: Array(5).fill({}) }, { question: "a".repeat(601) }]) {
    assert.equal((await f.send({ ...sample, ...change })).status, 400);
  }
  assert.equal(f.calls(), 0);
});

test("mock contract and throttle", async () => {
  const f = fixture();
  assert.deepEqual(await (await f.send()).json(), { choice: "progress" });
  assert.equal((await f.send()).status, 429);
  assert.equal(f.calls(), 1);
});

test("HTTP 200 with a length stop never counts as success or triggers a retry", async () => {
  for (const content of ["", null, '{"choice":"progress"}']) {
    const f = fixture({ finish: "length", content });
    const res = await f.send();
    assert.equal(res.status, 502);
    assert.deepEqual(await res.json(), { error: "output_limit" });
    assert.equal(f.calls(), 1);
  }
});

test("empty visible replies are rejected even on a normal stop", async () => {
  for (const content of [null, "", "  "]) {
    const f = fixture({ content });
    const res = await f.send();
    assert.equal(res.status, 502);
    assert.deepEqual(await res.json(), { error: "empty_reply" });
    assert.equal(f.calls(), 1);
  }
});

test("reject invented targets, malformed output, outages, timeout and rate limits", async () => {
  for (const options of [{ content: '{"choice":"target.squat"}' }, { content: "100 kg" },
    { status: 500 }, { status: 0 }, { status: 429 }]) {
    const f = fixture(options);
    const result = await f.send();
    assert.equal(result.status, options.status === 429 ? 429 : 502);
    assert.deepEqual(await result.json(), { error: "unavailable" });
  }
});

test("reject unrelated data and malformed history without sending a completion", async () => {
  const f = fixture();
  for (const extra of [{ profile: {} }, { weight: 82 }, { history: [{ question: "q", answer: "a", token: "x" }] },
    { history: [{}] }, { recorded: [] }, { screen: "Workout history", recorded: [{ sets: [1], kg: 10 }] },
    { screen: "Today", assigned: [{ checked: "false" }] }, { steps: { private: true } }]) {
    assert.equal((await f.send({ ...sample, ...extra })).status, 400);
  }
  assert.equal(f.calls(), 0);
});

test("refuse a valid choice with extra instructions", async () => {
  const f = fixture({ content: JSON.stringify({ choice: "progress", action: "change_plan" }) });
  assert.equal((await f.send()).status, 502);
  assert.equal(f.calls(), 1);
});

const screens = new URL("../../android/app/build/coach-screens.json", import.meta.url);
test("actual Android screen contracts pass the handler", { skip: !existsSync(screens) }, async () => {
  const payloads = JSON.parse(readFileSync(screens, "utf8"));
  assert.deepEqual(payloads.map(p => p.screen), ["Workout history", "Weekly plan", "Today", "Exercise", "Category"]);
  for (const expected of payloads) {
    const f = fixture({ expected });
    assert.equal((await f.send(expected)).status, 200, expected.screen);
    assert.equal(f.calls(), 1);
  }
});

test("missing pilot, invalid sessions and Auth outage fail closed before provider access", async () => {
  for (const scenario of ["no pilot", "expired", "timeout", "wrong token format"]) {
    let requests = 0;
    const handler = makeHandler(name => ({
      FITNESS_PILOT_USER: scenario === "no pilot" ? undefined : "pilot",
      SUPABASE_URL: "https://test.invalid", SUPABASE_ANON_KEY: "public",
      FITNESS_CHAT_MODE: "approved-test", SARVAM_API_KEY: "dummy",
    })[name], async (url, options) => {
      requests++;
      assert.equal(url, "https://test.invalid/auth/v1/user");
      assert.equal(options.headers.Authorization, "Bearer session");
      if (scenario === "timeout") throw Error("Auth unavailable");
      return Response.json({ error: "invalid" }, { status: 401 });
    });
    const res = await handler(new Request("https://test.invalid", {
      method: "POST", body: JSON.stringify(sample), headers: {
        Authorization: scenario === "wrong token format" ? "Basic session" : "Bearer session",
      },
    }));
    assert.equal(res.status, scenario === "expired" ? 403 : scenario === "timeout" ? 503 : 401);
    assert.equal(requests, ["expired", "timeout"].includes(scenario) ? 1 : 0);
  }
});

test("private pin requires the verified non-anonymous account, probes never use Sarvam", async () => {
  const pin = Buffer.from(await crypto.subtle.digest("SHA-256", new TextEncoder().encode("pilot"))).toString("hex");
  for (const [id, confirmed, anonymous, status] of [
    ["pilot", true, false, 200], ["other", true, false, 403],
    ["pilot", false, false, 403], ["pilot", true, true, 403],
  ]) {
    const calls = [];
    const handle = makeHandler(k => ({ SUPABASE_URL: "https://test.invalid",
      SARVAM_API_KEY: "fake", FITNESS_CHAT_MODE: "approved-test" })[k], async url => {
      calls.push(url);
      return Response.json({ id, email_confirmed_at: confirmed ? "verified" : null, is_anonymous: anonymous });
    }, pin);
    const response = await handle(new Request("https://test.invalid", { method: "POST",
      headers: { Authorization: "Bearer test", "x-fitness-check": "auth" }, body: JSON.stringify(sample) }));
    assert.equal(response.status, status);
    if (status === 200) assert.deepEqual(await response.json(), { authenticated: true,
      providerEnabled: true, configured: true, model: "sarvam-105b-conversations" });
    assert.deepEqual(calls, ["https://test.invalid/auth/v1/user"]);
  }
});
