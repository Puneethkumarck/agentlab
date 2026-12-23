/** Lists what a person would have to scroll sideways for. Playwright runs it inside the page. */
export const cutOff = (): string[] => {
  const width = document.documentElement.clientWidth;
  return Array.from(document.querySelectorAll("html, body *"))
    .filter((element) => {
      // The box of a single line scrolls with the typing, as everywhere.
      if (element instanceof HTMLInputElement) {
        return false;
      }
      const { left, right } = element.getBoundingClientRect();
      const wider = element.clientWidth > 0 && element.scrollWidth > element.clientWidth + 1;
      return left < 0 || Math.floor(right) > width || wider;
    })
    .map((element) => `${element.tagName}: ${element.textContent.slice(0, 60)}`);
};
