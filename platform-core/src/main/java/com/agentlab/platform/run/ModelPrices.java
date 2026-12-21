package com.agentlab.platform.run;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public record ModelPrices(Map<String, ModelPrice> byModel) {

  private static final Logger log = LoggerFactory.getLogger(ModelPrices.class);

  public ModelPrices {
    byModel = Map.copyOf(byModel);
  }

  public ModelPrice of(String modelId) {
    var price = byModel.get(modelId);
    if (price == null) {
      throw new IllegalArgumentException("No price for model " + modelId);
    }
    return price;
  }

  public BigDecimal cost(List<ModelCall> calls) {
    var cost = BigDecimal.ZERO;
    for (var call : calls) {
      var price = byModel.get(call.model());
      if (price == null) {
        log.warn("no price for model {}: its call is counted at 0", call.model());
      } else {
        cost = cost.add(price.cost(call.usage()));
      }
    }
    return cost;
  }

  public CacheEffect cacheEffect(List<ModelCall> calls) {
    return calls.stream()
        .filter(call -> byModel.containsKey(call.model()))
        .map(call -> of(call.model()).cacheEffect(call.usage()))
        .reduce(CacheEffect.NONE, CacheEffect::plus);
  }
}
