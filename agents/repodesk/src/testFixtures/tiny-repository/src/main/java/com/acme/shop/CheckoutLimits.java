package com.acme.shop;

final class CheckoutLimits {

  static final int MAX_ITEMS = 40;

  static boolean allows(int items) {
    return items > 0 && items <= MAX_ITEMS;
  }
}
