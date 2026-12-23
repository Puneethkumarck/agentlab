import { useQuery } from "@tanstack/react-query";

import { type AgentFailure, read } from "../api/read";
import { untilTheLawsAreStored } from "../api/untilTheLawsAreStored";
import { type Acts, actsShape } from "./actsShape";

export const useActs = () =>
  useQuery<Acts, AgentFailure>({
    queryKey: ["acts"],
    queryFn: () => read("/v1/acts", actsShape),
    // The acts change only when the agent restarts.
    staleTime: Infinity,
    refetchOnMount: false,
    refetchOnReconnect: false,
    refetchOnWindowFocus: false,
    ...untilTheLawsAreStored,
  });
