package com.agentlab.regulation.domain.corpus;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ActFormatTest {

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "CONSOLIDATED_EU_ACT|MiCA|mica:36(1)(a)|MiCA Art. 36(1)(a)",
        "CONSOLIDATED_EU_ACT|MiCA|mica:110a|MiCA Art. 110a",
        "US_PUBLIC_LAW|GENIUS Act|genius:4(a)(1)|GENIUS Act § 4(a)(1)",
        "US_PUBLIC_LAW|GENIUS Act|genius:20|GENIUS Act § 20",
        "JAPANESE_ACT_IN_ENGLISH|Payment Services Act|psa:62-3(1)(i)|Payment Services Act Art. 62-3(1)(i)",
      })
  void shouldWriteAPinpointAsTheLawDoes(
      ActFormat format, String shortName, String address, String expected) {
    // when
    var pinpoint = format.pinpoint(shortName, ProvisionAddress.parse(address));

    // then
    assertThat(pinpoint).isEqualTo(expected);
  }
}
