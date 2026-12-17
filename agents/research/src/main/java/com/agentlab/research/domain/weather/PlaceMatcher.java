package com.agentlab.research.domain.weather;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.research.domain.exceptions.PlaceNotFoundException;

import lombok.NoArgsConstructor;

import java.util.List;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
public final class PlaceMatcher {

  public static String name(String query) {
    var comma = query.indexOf(',');
    return (comma < 0 ? query : query.substring(0, comma)).strip();
  }

  public static GeoPlace choose(String query, List<GeoPlace> candidates) {
    var comma = query.indexOf(',');
    var qualifier = comma < 0 ? "" : query.substring(comma + 1).strip();
    @Nullable GeoPlace best = null;
    for (var place : candidates) {
      if ((qualifier.isEmpty() || matches(place, qualifier))
          && (best == null || population(place) > population(best))) {
        best = place;
      }
    }
    if (best == null) {
      throw PlaceNotFoundException.forPlace(query.strip());
    }
    return best;
  }

  private static long population(GeoPlace place) {
    return place.population() == null ? 0L : place.population();
  }

  private static boolean matches(GeoPlace place, String qualifier) {
    return qualifier.equalsIgnoreCase(place.countryCode())
        || qualifier.equalsIgnoreCase(place.country())
        || qualifier.equalsIgnoreCase(place.region());
  }
}
