package com.agentlab.repodesk.domain.spending;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface SpendingRepository {

  BigDecimal add(LocalDate day, BigDecimal usd);

  BigDecimal spentOn(LocalDate day);
}
