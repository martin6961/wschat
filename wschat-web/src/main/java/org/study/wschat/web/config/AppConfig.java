package org.study.wschat.web.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.function.Function;
import org.study.wschat.service.ChatService;

public record AppConfig(
    String dbUrl,
    String dbUser,
    String dbPassword,
    int poolSize,
    long maxPendingChars,
    int defaultLimit,
    int maxLimit) {

  public static final String RESOURCE = "/wschat.properties";
  public static final String DEFAULT_DB_URL =
      "jdbc:h2:file:./data/wschat;DB_CLOSE_ON_EXIT=FALSE";
  public static final String DEFAULT_DB_USER = "sa";
  public static final String DEFAULT_DB_PASSWORD = "";
  public static final int DEFAULT_POOL_SIZE = 10;
  public static final long DEFAULT_MAX_PENDING_CHARS = 1L << 20;

  public AppConfig {
    requireText(dbUrl, "wschat.db.url");
    if (poolSize < 1 || poolSize > 100) {
      throw new IllegalStateException("wschat.db.pool-size must be between 1 and 100");
    }
    if (maxPendingChars <= 0) {
      throw new IllegalStateException("wschat.ws.max-pending-chars must be positive");
    }
    if (defaultLimit < 1 || maxLimit < defaultLimit || maxLimit > 1000) {
      throw new IllegalStateException(
          "wschat.chat limits must satisfy 1 <= default-limit <= max-limit <= 1000");
    }
  }

  public static AppConfig load() {
    return resolve(readProperties(), System::getProperty, System::getenv);
  }

  static AppConfig resolve(
      Properties file, Function<String, String> system, Function<String, String> env) {
    return new AppConfig(
        value("wschat.db.url", "WSCHAT_DB_URL", file, system, env, DEFAULT_DB_URL),
        value("wschat.db.user", "WSCHAT_DB_USER", file, system, env, DEFAULT_DB_USER),
        rawValue(
            "wschat.db.password",
            "WSCHAT_DB_PASSWORD",
            file,
            system,
            env,
            DEFAULT_DB_PASSWORD),
        intValue(
            "wschat.db.pool-size",
            "WSCHAT_DB_POOL_SIZE",
            file,
            system,
            env,
            DEFAULT_POOL_SIZE),
        longValue(
            "wschat.ws.max-pending-chars",
            "WSCHAT_WS_MAX_PENDING_CHARS",
            file,
            system,
            env,
            DEFAULT_MAX_PENDING_CHARS),
        intValue(
            "wschat.chat.default-limit",
            "WSCHAT_CHAT_DEFAULT_LIMIT",
            file,
            system,
            env,
            ChatService.DEFAULT_LIMIT),
        intValue(
            "wschat.chat.max-limit",
            "WSCHAT_CHAT_MAX_LIMIT",
            file,
            system,
            env,
            ChatService.MAX_LIMIT));
  }

  private static Properties readProperties() {
    Properties properties = new Properties();
    try (InputStream in = AppConfig.class.getResourceAsStream(RESOURCE)) {
      if (in != null) {
        properties.load(in);
      }
    } catch (IOException e) {
      throw new IllegalStateException("Failed to read " + RESOURCE, e);
    }
    return properties;
  }

  private static void requireText(String value, String key) {
    if (value == null || value.isBlank()) {
      throw new IllegalStateException(key + " must not be blank");
    }
  }

  private static String value(
      String key,
      String envKey,
      Properties file,
      Function<String, String> system,
      Function<String, String> env,
      String fallback) {
    String value = system.apply(key);
    if (value != null && !value.isBlank()) {
      return value;
    }
    value = env.apply(envKey);
    if (value != null && !value.isBlank()) {
      return value;
    }
    value = file.getProperty(key);
    if (value != null && !value.isBlank()) {
      return value;
    }
    return fallback;
  }

  private static String rawValue(
      String key,
      String envKey,
      Properties file,
      Function<String, String> system,
      Function<String, String> env,
      String fallback) {
    String value = system.apply(key);
    if (value != null) {
      return value;
    }
    value = env.apply(envKey);
    if (value != null) {
      return value;
    }
    value = file.getProperty(key);
    return value != null ? value : fallback;
  }

  private static int intValue(
      String key,
      String envKey,
      Properties file,
      Function<String, String> system,
      Function<String, String> env,
      int fallback) {
    String raw = value(key, envKey, file, system, env, null);
    if (raw == null) {
      return fallback;
    }
    try {
      return Integer.parseInt(raw.strip());
    } catch (NumberFormatException e) {
      throw new IllegalStateException(key + " must be an integer, got: " + raw);
    }
  }

  private static long longValue(
      String key,
      String envKey,
      Properties file,
      Function<String, String> system,
      Function<String, String> env,
      long fallback) {
    String raw = value(key, envKey, file, system, env, null);
    if (raw == null) {
      return fallback;
    }
    try {
      return Long.parseLong(raw.strip());
    } catch (NumberFormatException e) {
      throw new IllegalStateException(key + " must be a long, got: " + raw);
    }
  }
}
