package com.agentlab.research.domain.weather;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.research.domain.exceptions.PlaceNotFoundException;

import lombok.NoArgsConstructor;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
public final class PlaceMatcher {

  private static final Map<String, String> COUNTRY_ALIASES =
      Map.of(
          "uk", "gb",
          "britain", "gb",
          "great britain", "gb",
          "usa", "us",
          "u.s.", "us",
          "u.s.a.", "us",
          "united states of america", "us",
          "turkey", "tr");

  public static String name(String query) {
    var comma = query.indexOf(',');
    return (comma < 0 ? query : query.substring(0, comma)).strip();
  }

  public static GeoPlace choose(String query, List<GeoPlace> candidates) {
    var name = normalized(name(query));
    var qualifiers = qualifiers(query);
    var named = candidates.stream().filter(place -> normalized(place.name()).equals(name)).toList();
    var pool = named.isEmpty() ? candidates : named;
    @Nullable GeoPlace best = null;
    for (var place : pool) {
      if (qualifiers.stream().allMatch(qualifier -> matches(place, qualifier))
          && (best == null || population(place) > population(best))) {
        best = place;
      }
    }
    if (best == null) {
      throw PlaceNotFoundException.forPlace(query.strip());
    }
    return best;
  }

  private static List<String> qualifiers(String query) {
    var comma = query.indexOf(',');
    if (comma < 0) {
      return List.of();
    }
    return Arrays.stream(query.substring(comma + 1).split(","))
        .map(PlaceMatcher::normalized)
        .filter(qualifier -> !qualifier.isEmpty())
        .toList();
  }

  private static long population(GeoPlace place) {
    return place.population() == null ? 0L : place.population();
  }

  private static boolean matches(GeoPlace place, String qualifier) {
    var code = normalized(place.countryCode());
    return code.equals(COUNTRY_ALIASES.getOrDefault(qualifier, qualifier))
        || normalized(place.country()).equals(qualifier)
        || startsWithWords(normalized(place.region()), qualifier);
  }

  private static boolean startsWithWords(String value, String prefix) {
    return value.equals(prefix) || value.startsWith(prefix + " ");
  }

  private static String normalized(@Nullable String value) {
    if (value == null) {
      return "";
    }
    return Normalizer.normalize(value, Normalizer.Form.NFD)
        .replaceAll("\\p{M}", "")
        .strip()
        .toLowerCase(Locale.ROOT);
  }
}
