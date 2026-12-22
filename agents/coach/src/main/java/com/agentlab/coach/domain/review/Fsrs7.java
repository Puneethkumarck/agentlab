package com.agentlab.coach.domain.review;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
public final class Fsrs7 {

  private static final double[] W = {
    0.1104, 2.2395, 3.9221, 11.7841, 6.1686, 0.6457, 3.6807, 1.9795, 0.0, 1.3826, 0.7024, 0.5999,
    0.8146, 0.6398, 1.0, 1.3207, 0.6707, 3.8668, 0.4416, 0.0934, 1.8631, 0.6162, 1.0869, 0.1567,
    0.0801, 0.2421, 0.9464, 0.1433, 0.7145, 0.0, 0.5667, 0.3734, 0.5333, 0.3048
  };
  private static final int SLOW = 7;
  private static final int FAST = 15;
  private static final int EASY = 4;
  private static final double WANTED_RETENTION = 0.9;
  private static final double SHORTEST = 0.0001;
  private static final double LONGEST = 36_500;
  private static final int HALVINGS = 60;

  public static Step next(@Nullable RecallState state, Rating rating, double elapsedDays) {
    var next = state == null ? first(rating) : after(state, rating, Math.max(elapsedDays, 0));
    return new Step(next, interval(next));
  }

  static double retention(RecallState state, double days) {
    var fast = fastRetention(state.fastStability(), days);
    var slowDecay = -Math.clamp(W[24], 0.01, 0.95);
    var slowFactor = Math.pow(W[26], 1 / slowDecay) - 1;
    var hardness = state.difficulty() - 5;
    var pace = Math.exp(hardness * (W[32] - 0.3));
    var slow = Math.pow(1 + slowFactor * pace * days / state.stability(), slowDecay);
    var fastWeight = W[27] * Math.pow(state.fastStability(), -W[29]);
    var slowWeight =
        W[28] * Math.pow(state.stability(), W[30]) * Math.exp(hardness * (W[31] - 0.5));
    var retention = (fastWeight * fast + slowWeight * slow) / (fastWeight + slowWeight);
    return retention * (1 - 2e-5) + 1e-5;
  }

  private static RecallState first(Rating rating) {
    var stability = W[rating.ordinal()];
    return new RecallState(stability, stability * 0.8, difficulty(firstDifficulty(number(rating))));
  }

  private static RecallState after(RecallState state, Rating rating, double days) {
    var retention = retention(state, days);
    var slow = stability(SLOW, state.stability(), state.difficulty(), retention, rating);
    var fast =
        stability(
            FAST,
            state.fastStability(),
            state.difficulty(),
            fastRetention(state.fastStability(), days),
            rating);
    return new RecallState(
        slow,
        stability(rating == Rating.AGAIN ? Math.min(fast, slow * 0.8) : fast),
        difficultyAfter(state.difficulty(), rating, retention));
  }

  private static double fastRetention(double stability, double days) {
    var decay = -Math.clamp(W[23] * Math.pow(stability, W[33] - 0.3), 0.01, 0.95);
    var factor = Math.exp(Math.min(Math.log(W[25]) / decay, 60)) - 1;
    return Math.pow(1 + factor * days / stability, decay);
  }

  private static double stability(
      int from, double last, double difficulty, double retention, Rating rating) {
    var forgotten = 1 - retention;
    var afterFailure =
        Math.min(
            last,
            W[from + 3]
                * (Math.pow(last + 1, W[from + 4]) - 1)
                * Math.exp(forgotten * W[from + 5]));
    if (rating == Rating.AGAIN) {
      return stability(afterFailure);
    }
    var growth =
        Math.exp(W[from] - 1.5)
            * (11 - difficulty)
            * Math.pow(last, -W[from + 1])
            * (Math.exp(forgotten * W[from + 2]) - 1)
            * (rating == Rating.HARD ? W[from + 6] : 1);
    return stability(Math.max(afterFailure, last * (growth + 1)));
  }

  private static double difficultyAfter(double last, Rating rating, double retention) {
    var change = -W[6] * (number(rating) - 3);
    var weighted = rating == Rating.AGAIN ? change * (retention + 0.1) : change;
    var damped = last + (10 - last) * weighted / 9;
    return difficulty(firstDifficulty(EASY) * 0.01 + damped * 0.99);
  }

  private static double firstDifficulty(int number) {
    return W[4] - Math.exp(W[5] * (number - 1)) + 1;
  }

  private static int number(Rating rating) {
    return rating.ordinal() + 1;
  }

  private static double interval(RecallState state) {
    var shortest = 0.0;
    var longest = LONGEST;
    for (var halving = 0; halving < HALVINGS; halving++) {
      var middle = (shortest + longest) / 2;
      if (retention(state, middle) > WANTED_RETENTION) {
        shortest = middle;
      } else {
        longest = middle;
      }
    }
    return longest;
  }

  private static double stability(double days) {
    return Math.clamp(days, SHORTEST, LONGEST);
  }

  private static double difficulty(double difficulty) {
    return Math.clamp(difficulty, 1, 10);
  }

  public record Step(RecallState state, double intervalDays) {}
}
