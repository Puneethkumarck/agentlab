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
