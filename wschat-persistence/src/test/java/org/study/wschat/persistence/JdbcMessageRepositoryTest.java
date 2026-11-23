package org.study.wschat.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.zaxxer.hikari.HikariDataSource;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.study.wschat.domain.model.ChatMessage;
import org.study.wschat.domain.model.NewChatMessage;

class JdbcMessageRepositoryTest {

  private HikariDataSource dataSource;
  private JdbcMessageRepository repository;

  @BeforeEach
  void setUp() {
    String url = "jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
    dataSource = DataSourceFactory.create(url, "sa", "", 4);
    SchemaInitializer.initialize(dataSource);
    repository = new JdbcMessageRepository(dataSource);
  }

  @AfterEach
  void tearDown() {
    dataSource.close();
  }

  @Test
  void savesMessageAndAssignsId() {
    NewChatMessage input =
        message("general", "Alice", "hello", "2026-11-23T12:00:00.123456Z");

    ChatMessage saved = repository.save(input);

    assertThat(saved.id()).isPositive();
    assertThat(saved.room()).isEqualTo("general");
    assertThat(saved.author()).isEqualTo("Alice");
    assertThat(saved.text()).isEqualTo("hello");
    assertThat(saved.sentAt()).isEqualTo(input.sentAt());
  }

  @Test
  void readsMessagesNewestFirst() {
    repository.save(message("general", "Alice", "first", "2026-11-23T12:00:00Z"));
    repository.save(message("general", "Bob", "second", "2026-11-23T12:01:00Z"));
    repository.save(message("general", "Carol", "third", "2026-11-23T12:02:00Z"));

    List<ChatMessage> recent = repository.findRecent("general", 10);

    assertThat(recent)
        .extracting(ChatMessage::text)
        .containsExactly("third", "second", "first");
  }

  @Test
  void filtersByRoom() {
    repository.save(message("general", "Alice", "general message", "2026-11-23T12:00:00Z"));
    repository.save(message("random", "Bob", "random message", "2026-11-23T12:01:00Z"));

    List<ChatMessage> recent = repository.findRecent("general", 10);

    assertThat(recent).extracting(ChatMessage::text).containsExactly("general message");
  }

  @Test
  void respectsLimit() {
    repository.save(message("general", "Alice", "one", "2026-11-23T12:00:00Z"));
    repository.save(message("general", "Bob", "two", "2026-11-23T12:01:00Z"));
    repository.save(message("general", "Carol", "three", "2026-11-23T12:02:00Z"));

    List<ChatMessage> recent = repository.findRecent("general", 2);

    assertThat(recent).extracting(ChatMessage::text).containsExactly("three", "two");
  }

  @Test
  void returnsEmptyForUnknownRoom() {
    assertThat(repository.findRecent("missing", 10)).isEmpty();
  }

  @Test
  void returnsEmptyForNonPositiveLimit() {
    repository.save(message("general", "Alice", "hello", "2026-11-23T12:00:00Z"));

    assertThat(repository.findRecent("general", 0)).isEmpty();
  }

  @Test
  void schemaInitializationIsIdempotent() {
    SchemaInitializer.initialize(dataSource);

    repository.save(message("general", "Alice", "hello", "2026-11-23T12:00:00Z"));

    assertThat(repository.findRecent("general", 10)).hasSize(1);
  }

  private static NewChatMessage message(String room, String author, String text, String sentAt) {
    return new NewChatMessage(room, author, text, Instant.parse(sentAt));
  }
}
