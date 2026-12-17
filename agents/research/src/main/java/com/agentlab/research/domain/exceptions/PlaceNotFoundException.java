package com.agentlab.research.domain.exceptions;

public class PlaceNotFoundException extends RuntimeException {

  private PlaceNotFoundException(String message) {
    super(message);
  }

  public static PlaceNotFoundException forPlace(String place) {
    return new PlaceNotFoundException("No place matches " + place);
  }
}
