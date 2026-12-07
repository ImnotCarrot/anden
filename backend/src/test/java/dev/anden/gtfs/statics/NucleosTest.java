package dev.anden.gtfs.statics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;

class NucleosTest {

  private static String padded(String origin, String destination) {
    return String.format("%-40s-%-40s", origin, destination);
  }

  @Test
  void nucleoIsTheRouteIdPrefix() {
    assertThat(Nucleos.fromRouteId("41T0001C1")).isEqualTo("41");
    assertThatIllegalArgumentException().isThrownBy(() -> Nucleos.fromRouteId("4"));
  }

  @Test
  void splitsFixedWidthLongNames() {
    assertThat(Nucleos.routeLongName(padded("Murcia del Carmen", "Alacant Terminal")))
        .isEqualTo("Murcia del Carmen - Alacant Terminal");
    // Hyphens inside station names are kept.
    assertThat(Nucleos.routeLongName(padded("Principe Pio", "Aeropuerto-T4")))
        .isEqualTo("Principe Pio - Aeropuerto-T4");
  }

  @Test
  void handlesBlankSides() {
    assertThat(Nucleos.routeLongName(padded("", "Sant Vicent Centre")))
        .isEqualTo("Sant Vicent Centre");
    assertThat(Nucleos.routeLongName(padded("Cercedilla", ""))).isEqualTo("Cercedilla");
    assertThat(Nucleos.routeLongName(padded("", ""))).isNull();
    assertThat(Nucleos.routeLongName("  ")).isNull();
  }

  @Test
  void collapsesWhitespaceInOtherFormats() {
    assertThat(Nucleos.routeLongName("  Lorca   Aguilas ")).isEqualTo("Lorca Aguilas");
  }
}
