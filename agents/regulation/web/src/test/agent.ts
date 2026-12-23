import { setupWorker } from "msw/browser";
import { expect } from "vitest";

const unprepared: string[] = [];

/** Stands for the agent in component tests: each test prepares its replies with `agent.use`. */
export const agent = setupWorker();

export const noteUnprepared = (request: Request): void => {
  // The browser's own requests for scripts and styles name what they load; those of the page do not.
  if (request.destination === "") {
    unprepared.push(`${request.method} ${new URL(request.url).pathname}`);
  }
};

export const expectEveryRequestPrepared = (): void => {
  expect(unprepared.splice(0), "requests without a prepared reply").toEqual([]);
};
