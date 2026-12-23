import { render } from "vitest-browser-react";

import { Page } from "../Page";

export const renderPage = () => render(<Page />);

export const renderSearch = async () => {
  const page = await renderPage();
  const search = page.getByRole("region", { name: "Search the provisions" });
  return {
    page,
    search,
    words: search.getByRole("searchbox", { name: "Words to search for" }),
    button: search.getByRole("button", { name: "Search" }),
  };
};

export const renderAsk = async () => {
  const page = await renderPage();
  const ask = page.getByRole("region", { name: "Ask a question" });
  return {
    page,
    ask,
    question: ask.getByRole("textbox", { name: "Your question" }),
    button: ask.getByRole("button", { name: "Ask" }),
  };
};
