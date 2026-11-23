package org.study.wschat.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.study.wschat.domain.validation.InvalidMessageException;

class ChatMessageTest {

  private static final Instant SENT_AT = Instant.parse("2026-11-23T12:00:00Z");
  private static final NewChatMessage CONTENT =
      new NewChatMessage("general", "Alice", "hello", SENT_AT);

  @Test
  void createsSavedMessage() {
    ChatMessage message = new ChatMessage(42L, CONTENT);

    assertThat(message.id()).isEqualTo(42L);
    assertThat(message.content()).isEqualTo(CONTENT);
    assertThat(message.room()).isEqualTo("general");
    assertThat(message.author()).isEqualTo("Alice");
    assertThat(message.text()).isEqualTo("hello");
    assertThat(message.sentAt()).isEqualTo(SENT_AT);
  }

  @Test
  void rejectsZeroId() {
    assertThatThrownBy(() -> new ChatMessage(0L, CONTENT))
        .isInstanceOf(InvalidMessageException.class)
        .hasMessageContaining("id");
  }

  @Test
  void rejectsNegativeId() {
    assertThatThrownBy(() -> new ChatMessage(-1L, CONTENT))
        .isInstanceOf(InvalidMessageException.class)
        .hasMessageContaining("id");
  }

  @Test
  void rejectsNullContent() {
    assertThatThrownBy(() -> new ChatMessage(1L, null))
        .isInstanceOf(InvalidMessageException.class)
        .hasMessageContaining("content");
  }
}
