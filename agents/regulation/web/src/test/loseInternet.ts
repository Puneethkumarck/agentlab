import { onTestFinished } from "vitest";

/** Tells the page what a browser tells it when the machine goes offline. Call it on a shown page. */
export const loseInternet = (): void => {
  window.dispatchEvent(new Event("offline"));
  onTestFinished(() => {
    window.dispatchEvent(new Event("online"));
  });
};
