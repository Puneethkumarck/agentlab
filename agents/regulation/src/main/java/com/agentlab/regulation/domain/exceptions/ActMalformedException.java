package com.agentlab.regulation.domain.exceptions;

public class ActMalformedException extends InternalException {

  private ActMalformedException(String message) {
    super(message);
  }

  private ActMalformedException(String message, Throwable cause) {
    super(message, cause);
  }

  public static ActMalformedException noWordFile(String act, Throwable cause) {
    return new ActMalformedException(
        "Could not read all of %s: it is no Word file".formatted(act), cause);
  }

  public static ActMalformedException noArticle(String act) {
    return new ActMalformedException("The act %s has no article or section".formatted(act));
  }

  public static ActMalformedException articleWithoutNumberOrTitle(String act, String element) {
    return new ActMalformedException(
        "The act %s has an article or section without a number or a title at %s"
            .formatted(act, element));
  }

  public static ActMalformedException divisionWithoutName(String act, String element) {
    return new ActMalformedException(
        "The act %s has a title or chapter without a number at %s".formatted(act, element));
  }

  public static ActMalformedException notReadWhole(String address, String reason) {
    return new ActMalformedException("Could not read all of %s: %s".formatted(address, reason));
  }

  public static ActMalformedException tooLongToSearch(String address) {
    return new ActMalformedException(
        "The embedding model cannot read the own words of %s whole".formatted(address));
  }

  public static ActMalformedException notAnAddress(String address) {
    return new ActMalformedException("%s is not a provision's address".formatted(address));
  }

  public static ActMalformedException repeatedAddress(String address) {
    return new ActMalformedException("Two provisions have the address %s".formatted(address));
  }
}
