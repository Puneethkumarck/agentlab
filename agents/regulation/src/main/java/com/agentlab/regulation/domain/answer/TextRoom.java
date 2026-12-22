package com.agentlab.regulation.domain.answer;

import com.agentlab.regulation.domain.corpus.ProvisionText;

final class TextRoom {

  private final Asking asking;
  private int left;

  TextRoom(Asking asking) {
    this.asking = asking;
    this.left = asking.sizes().resultMaxChars();
  }

  boolean takes(String text) {
    var fits = text.length() <= Math.max(left, asking.sizes().shortenedChars());
    left -= fits ? text.length() : 0;
    return fits;
  }

  void giveWhole(ProvisionText text) {
    asking.given().add(text, text.parts(Integer.MAX_VALUE).getFirst(), asking.step());
  }

  String shorten(String text) {
    var shortened = text.substring(0, asking.sizes().shortenedChars()).stripTrailing() + " …";
    asking.given().addShown(shortened);
    return shortened;
  }

  ShownText show(ProvisionText text) {
    var provision = text.provision();
    if (takes(provision.text())) {
      giveWhole(text);
      return new ShownText(provision, false);
    }
    return new ShownText(provision.toBuilder().text(shorten(provision.text())).build(), true);
  }
}
