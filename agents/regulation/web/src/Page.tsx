import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { useState } from "react";

import { ActsView } from "./acts/ActsView";
import { AskView } from "./ask/AskView";
import { SearchView } from "./search/SearchView";

export function Page() {
  const [client] = useState(() => new QueryClient());

  return (
    <QueryClientProvider client={client}>
      <div className="mx-auto max-w-3xl p-4">
        <header>
          <h1 className="text-2xl font-bold">Regulation assistant</h1>
        </header>
        <main className="mt-6 grid gap-10">
          <AskView />
          <SearchView />
          <ActsView />
        </main>
      </div>
    </QueryClientProvider>
  );
}
