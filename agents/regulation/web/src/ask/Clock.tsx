import { useEffect, useState } from "react";

import { timePassed } from "./timePassed";

export function Clock({ since }: { since: number }) {
  const [now, setNow] = useState(() => Date.now());

  useEffect(() => {
    const clock = setInterval(() => {
      setNow(Date.now());
    }, 1000);
    return () => {
      clearInterval(clock);
    };
  }, []);

  return <span role="timer">{timePassed(now - since)}</span>;
}
