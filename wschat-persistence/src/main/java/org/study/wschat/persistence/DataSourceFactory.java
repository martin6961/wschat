package org.study.wschat.persistence;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public final class DataSourceFactory {

  private DataSourceFactory() {}

  public static HikariDataSource create(
      String jdbcUrl, String username, String password, int poolSize) {
    if (poolSize < 1) {
      throw new IllegalArgumentException("poolSize must be positive");
    }
    HikariConfig config = new HikariConfig();
    config.setDriverClassName("org.h2.Driver");
    config.setJdbcUrl(jdbcUrl);
    config.setUsername(username);
    config.setPassword(password);
    config.setPoolName("wschat-pool");
    config.setMaximumPoolSize(poolSize);
    return new HikariDataSource(config);
  }
}
