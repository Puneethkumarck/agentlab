import { createServer } from "node:http";

/** Serves one page on a port of its own, which makes it another site to a browser. */
export async function otherSite(html: string): Promise<{ url: string; close: () => void }> {
  const server = createServer((_request, response) => {
    response.setHeader("Content-Type", "text/html").end(html);
  });
  await new Promise<void>((resolve) => {
    server.listen(0, "127.0.0.1", resolve);
  });
  const address = server.address();
  if (address === null || typeof address === "string") {
    throw new Error("The other site has no port");
  }
  return {
    url: `http://127.0.0.1:${String(address.port)}/`,
    close: () => {
      server.closeAllConnections();
      server.close();
    },
  };
}
