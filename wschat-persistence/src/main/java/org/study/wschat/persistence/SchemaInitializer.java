package org.study.wschat.persistence;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SchemaInitializer {

  private static final Logger log = LoggerFactory.getLogger(SchemaInitializer.class);
  private static final String SCHEMA_RESOURCE = "/schema.sql";

  private SchemaInitializer() {}

  public static void initialize(DataSource dataSource) {
    String script = readScript();
    try (Connection connection = dataSource.getConnection();
        Statement statement = connection.createStatement()) {
      for (String command : script.split(";")) {
        String sql = command.strip();
        if (!sql.isEmpty()) {
          statement.execute(sql);
        }
      }
    } catch (SQLException e) {
      throw new IllegalStateException("Failed to initialize schema", e);
    }
    log.info("Initialized schema from {}", SCHEMA_RESOURCE);
  }

  private static String readScript() {
    try (InputStream in = SchemaInitializer.class.getResourceAsStream(SCHEMA_RESOURCE)) {
      if (in == null) {
        throw new IllegalStateException("Missing classpath resource " + SCHEMA_RESOURCE);
      }
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to read " + SCHEMA_RESOURCE, e);
    }
  }
}
