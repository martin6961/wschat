package org.study.wschat.web.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import java.util.Properties;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class AppConfigTest {

  private static final Function<String, String> NONE = key -> null;

  @Test
  void usesDefaultsWhenNothingIsConfigured() {
    AppConfig config = AppConfig.resolve(new Properties(), NONE, NONE);

    assertThat(config.dbUrl()).isEqualTo(AppConfig.DEFAULT_DB_URL);
    assertThat(config.dbUser()).isEqualTo("sa");
    assertThat(config.dbPassword()).isEmpty();
    assertThat(config.poolSize()).isEqualTo(10);
    assertThat(config.maxPendingChars()).isEqualTo(1L << 20);
    assertThat(config.defaultLimit()).isEqualTo(50);
    assertThat(config.maxLimit()).isEqualTo(100);
  }

  @Test
  void readsValuesFromFile() {
    Properties file = new Properties();
    file.setProperty("wschat.db.url", "jdbc:h2:mem:file");
    file.setProperty("wschat.db.pool-size", "4");
    file.setProperty("wschat.ws.max-pending-chars", "2048");
    file.setProperty("wschat.chat.default-limit", "10");
    file.setProperty("wschat.chat.max-limit", "20");

    AppConfig config = AppConfig.resolve(file, NONE, NONE);

    assertThat(config.dbUrl()).isEqualTo("jdbc:h2:mem:file");
    assertThat(config.poolSize()).isEqualTo(4);
    assertThat(config.maxPendingChars()).isEqualTo(2048);
    assertThat(config.defaultLimit()).isEqualTo(10);
    assertThat(config.maxLimit()).isEqualTo(20);
  }

  @Test
  void envOverridesFile() {
    Properties file = new Properties();
    file.setProperty("wschat.db.url", "jdbc:h2:mem:file");
    file.setProperty("wschat.db.pool-size", "4");

    AppConfig config =
        AppConfig.resolve(
            file,
            NONE,
            Map.of("WSCHAT_DB_URL", "jdbc:h2:mem:env", "WSCHAT_DB_POOL_SIZE", "7")::get);

    assertThat(config.dbUrl()).isEqualTo("jdbc:h2:mem:env");
    assertThat(config.poolSize()).isEqualTo(7);
  }

  @Test
  void systemOverridesEnvAndFile() {
    Properties file = new Properties();
    file.setProperty("wschat.db.url", "jdbc:h2:mem:file");

    AppConfig config =
        AppConfig.resolve(
            file,
            Map.of("wschat.db.url", "jdbc:h2:mem:system")::get,
            Map.of("WSCHAT_DB_URL", "jdbc:h2:mem:env")::get);

    assertThat(config.dbUrl()).isEqualTo("jdbc:h2:mem:system");
  }

  @Test
  void blankSystemValueFallsBackToEnv() {
    AppConfig config =
        AppConfig.resolve(
            new Properties(),
            Map.of("wschat.db.url", "  ")::get,
            Map.of("WSCHAT_DB_URL", "jdbc:h2:mem:env")::get);

    assertThat(config.dbUrl()).isEqualTo("jdbc:h2:mem:env");
  }

  @Test
  void blankUrlUsesDefault() {
    Properties file = new Properties();
    file.setProperty("wschat.db.url", "  ");

    AppConfig config = AppConfig.resolve(file, NONE, NONE);

    assertThat(config.dbUrl()).isEqualTo(AppConfig.DEFAULT_DB_URL);
  }

  @Test
  void rejectsInvalidPoolSize() {
    Properties file = new Properties();
    file.setProperty("wschat.db.pool-size", "0");

    assertThatThrownBy(() -> AppConfig.resolve(file, NONE, NONE))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("wschat.db.pool-size");
  }

  @Test
  void rejectsDefaultLimitAboveMax() {
    Properties file = new Properties();
    file.setProperty("wschat.chat.default-limit", "50");
    file.setProperty("wschat.chat.max-limit", "10");

    assertThatThrownBy(() -> AppConfig.resolve(file, NONE, NONE))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("wschat.chat");
  }

  @Test
  void rejectsNonNumericLimit() {
    Properties file = new Properties();
    file.setProperty("wschat.chat.max-limit", "many");

    assertThatThrownBy(() -> AppConfig.resolve(file, NONE, NONE))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("wschat.chat.max-limit");
  }
}
