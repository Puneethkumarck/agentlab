package com.agentlab.research.infrastructure.client.frankfurter.mapper;

import com.agentlab.research.domain.exchange.CurrencyPair;
import com.agentlab.research.domain.exchange.ExchangeRate;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import org.mapstruct.Mapper;

@Mapper
public interface FrankfurterRateMapper {

  ExchangeRate toDomain(CurrencyPair pair, BigDecimal rate, LocalDate date, Instant fetchedAt);
}
