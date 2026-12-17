package com.agentlab.platform.run;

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
}
