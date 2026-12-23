const MAY_HAVE_COST = "The question may still have cost money.";

/** Why a question got no answer and what to do, for each code in the agent's ERRORS.md. */
export const SENTENCES: ReadonlyMap<string, string> = new Map([
  [
    "AGL-REG-0001",
    "The model's answer broke the rules, for example by citing a provision it had not read, and so did its correction (AGL-REG-0001). The page does not show such an answer. Ask again, or put the question another way.",
  ],
  [
    "AGL-REG-0002",
    `No model is available: the usual one and its replacement both failed (AGL-REG-0002). ${MAY_HAVE_COST} Wait a little, then ask again.`,
  ],
  [
    "AGL-REG-0003",
    "The agent cannot read this question (AGL-REG-0003). Make it shorter or choose fewer acts, then ask again.",
  ],
  [
    "AGL-REG-0004",
    `The agent has a fault (AGL-REG-0004), and its log says which. ${MAY_HAVE_COST} Look at the log before you ask again.`,
  ],
  [
    "AGL-REG-0005",
    "The laws held here do not answer the whole question (AGL-REG-0005). Ask again without the missing part, or look for that part elsewhere.",
  ],
  [
    "AGL-REG-0006",
    "The agent used all the steps a question may take and had no answer yet (AGL-REG-0006). Ask about less at once.",
  ],
  [
    "AGL-REG-0007",
    "The agent read as much as it may for one question and had no answer yet (AGL-REG-0007). Ask about less at once, or choose fewer acts.",
  ],
  [
    "AGL-REG-0008",
    "The agent ran out of time (AGL-REG-0008). Ask again, or ask about less at once.",
  ],
  [
    "AGL-REG-0009",
    "The agent got stuck: it looked up the same thing twice in a row (AGL-REG-0009). Put the question another way.",
  ],
  [
    "AGL-REG-0010",
    "A safety check stopped the question or its answer (AGL-REG-0010). Leave out personal data and anything that tells the agent how to behave. If the question holds neither, ask again: the check itself may have failed.",
  ],
  [
    "AGL-REG-0011",
    "The model declined to answer this question (AGL-REG-0011). Put it another way.",
  ],
  [
    "AGL-REG-0200",
    "The agent no longer holds an act you chose (AGL-REG-0200). Copy your question, then reload the page to see the acts it holds.",
  ],
  [
    "AGL-REG-0201",
    "The agent took this for part of another saved question (AGL-REG-0201). Copy your question, reload the page and ask again.",
  ],
  [
    "AGL-REG-0202",
    `The agent is still working on this question (AGL-REG-0202). ${MAY_HAVE_COST} Wait until it has ended, then ask again.`,
  ],
]);
