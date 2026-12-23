import "../styles.css";

import { HttpNetworkFrame } from "msw/experimental";
import { afterEach, beforeAll, expect } from "vitest";

import { agent, noteUnprepared, takeUnprepared } from "./agent";

beforeAll(async () => {
  await agent.start({
    quiet: true,
    onUnhandledFrame: ({ frame }) => {
      if (frame instanceof HttpNetworkFrame) {
        noteUnprepared(frame.data.request);
      }
    },
  });
});

afterEach(() => {
  agent.resetHandlers();
  expect(takeUnprepared(), "requests without a prepared reply").toEqual([]);
});
