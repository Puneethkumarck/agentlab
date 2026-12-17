package com.agentlab.platform.run;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record ModelPrices(Map<String, ModelPrice> byModel) {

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
    return calls.stream()
        .filter(call -> byModel.containsKey(call.model()))
        .map(call -> byModel.get(call.model()).cost(call.usage()))
        .reduce(BigDecimal.ZERO, BigDecimal::add);
  }
}
