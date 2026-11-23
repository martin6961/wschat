package org.study.wschat.persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.study.wschat.domain.model.ChatMessage;
import org.study.wschat.domain.model.NewChatMessage;
import org.study.wschat.domain.port.MessageRepository;

public final class JdbcMessageRepository implements MessageRepository {

  private static final Logger log = LoggerFactory.getLogger(JdbcMessageRepository.class);

  private static final String INSERT =
      "INSERT INTO messages (room, author, message_text, sent_at) VALUES (?, ?, ?, ?)";

  private static final String SELECT_RECENT =
      "SELECT id, room, author, message_text, sent_at FROM messages"
          + " WHERE room = ? ORDER BY sent_at DESC, id DESC LIMIT ?";

  private final DataSource dataSource;

  public JdbcMessageRepository(DataSource dataSource) {
    this.dataSource = dataSource;
  }

  @Override
  public ChatMessage save(NewChatMessage message) {
    try (Connection connection = dataSource.getConnection();
        PreparedStatement statement =
            connection.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
      statement.setString(1, message.room());
      statement.setString(2, message.author());
      statement.setString(3, message.text());
      statement.setObject(4, OffsetDateTime.ofInstant(message.sentAt(), ZoneOffset.UTC));
      statement.executeUpdate();
      try (ResultSet keys = statement.getGeneratedKeys()) {
        if (!keys.next()) {
          throw new IllegalStateException("Insert did not return a generated id");
        }
        long id = keys.getLong(1);
        log.debug("Saved message id={} room={}", id, message.room());
        return new ChatMessage(id, message);
      }
    } catch (SQLException e) {
      throw new IllegalStateException("Failed to save message", e);
    }
  }

  @Override
  public List<ChatMessage> findRecent(String room, int limit) {
    if (limit <= 0) {
      return List.of();
    }
    try (Connection connection = dataSource.getConnection();
        PreparedStatement statement = connection.prepareStatement(SELECT_RECENT)) {
      statement.setString(1, room);
      statement.setInt(2, limit);
      try (ResultSet results = statement.executeQuery()) {
        List<ChatMessage> messages = new ArrayList<>();
        while (results.next()) {
          messages.add(toMessage(results));
        }
        List<ChatMessage> recent = List.copyOf(messages);
        log.debug("Loaded {} message(s) for room={}", recent.size(), room);
        return recent;
      }
    } catch (SQLException e) {
      throw new IllegalStateException("Failed to read messages", e);
    }
  }

  private static ChatMessage toMessage(ResultSet results) throws SQLException {
    Instant sentAt = results.getObject("sent_at", OffsetDateTime.class).toInstant();
    NewChatMessage content =
        new NewChatMessage(
            results.getString("room"),
            results.getString("author"),
            results.getString("message_text"),
            sentAt);
    return new ChatMessage(results.getLong("id"), content);
  }
}
