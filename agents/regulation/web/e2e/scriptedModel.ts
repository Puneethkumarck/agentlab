import { type APIRequestContext, expect } from "@playwright/test";
import { z } from "zod";

const MODEL = `${process.env["MODEL_URL"]}/__admin`;

/** One call of a tool, as the model writes it. */
type ToolCall = { name: string; input: Record<string, unknown> };

export const CLAIM = "A keeper tests each paper lantern before its sale.";
export const READ: ToolCall = { name: "read_provision", input: { address: "lantern:3(1)(a)" } };
export const ANSWER: ToolCall = {
  name: "final_answer",
  input: { claims: [{ text: CLAIM, citations: ["lantern:3(1)(a)"] }] },
};

/** Every call to the model holds the question, so tests with questions of their own never meet. */
const callsAbout = (question: string) => ({
  method: "POST",
  urlPath: "/v1/messages",
  bodyPatterns: [{ contains: question }],
});

const messageWith = ({ name, input }: ToolCall, turn: number) => ({
  id: "msg_scripted",
  type: "message",
  role: "assistant",
  model: "claude-opus-5-5",
  content: [{ type: "tool_use", id: `toolu_${String(turn)}`, name, input }],
  stop_reason: "tool_use",
  stop_sequence: null,
  usage: {
    input_tokens: 100,
    output_tokens: 20,
    cache_creation_input_tokens: 0,
    cache_read_input_tokens: 0,
    server_tool_use: null,
    service_tier: "standard",
  },
});

/** Scripts the model's calls for one question, in turn. */
export async function scriptModel(
  request: APIRequestContext,
  question: string,
  calls: ToolCall[],
  { firstReplyAfter = 0 } = {},
): Promise<void> {
  for (const [turn, call] of calls.entries()) {
    const stubbed = await request.post(`${MODEL}/mappings`, {
      data: {
        scenarioName: question,
        requiredScenarioState: turn === 0 ? "Started" : `turn-${String(turn)}`,
        newScenarioState: `turn-${String(turn + 1)}`,
        request: callsAbout(question),
        response: {
          status: 200,
          headers: { "Content-Type": "application/json" },
          jsonBody: messageWith(call, turn),
          fixedDelayMilliseconds: turn === 0 ? firstReplyAfter : 0,
        },
      },
    });
    expect(stubbed.status()).toBe(201);
  }
}

/** Lets every call of the model fail for one question. */
export async function breakModel(request: APIRequestContext, question: string): Promise<void> {
  const error = { type: "api_error", message: "Internal server error" };
  const stubbed = await request.post(`${MODEL}/mappings`, {
    data: {
      request: callsAbout(question),
      response: {
        status: 500,
        headers: { "Content-Type": "application/json" },
        jsonBody: { type: "error", error },
      },
    },
  });
  expect(stubbed.status()).toBe(201);
}

export async function modelCallsAbout(
  request: APIRequestContext,
  question: string,
): Promise<number> {
  const counted = await request.post(`${MODEL}/requests/count`, { data: callsAbout(question) });
  return z.object({ count: z.number() }).parse(await counted.json()).count;
}

/** What only questions of these tests hold. */
const MARK = "(asked by a browser test";

/** Words of a question that no other test and no other project asks. */
export const questionFor = (project: string, words: string): string =>
  `${words} ${MARK}, ${project})`;

/** What a page that should ask no model must never cause: a call that is about no such question. */
export async function expectNoOtherModelCall(request: APIRequestContext): Promise<void> {
  const counted = await request.post(`${MODEL}/requests/count`, {
    data: { method: "ANY", urlPattern: ".*", bodyPatterns: [{ doesNotContain: MARK }] },
  });
  expect(await counted.json()).toMatchObject({ count: 0 });
}
