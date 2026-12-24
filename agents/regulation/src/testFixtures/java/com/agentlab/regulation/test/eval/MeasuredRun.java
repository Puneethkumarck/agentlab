package com.agentlab.regulation.test.eval;

import com.agentlab.platform.eval.EvalReport;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MeasuredRun(String name, LocalDate day, EvalReport report, BigDecimal spent) {}
