package org.study.wschat.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.study.wschat.domain.validation.InvalidMessageException;

class NewChatMessageTest {

  private static final Instant SENT_AT = Instant.parse("2026-11-23T12:00:00Z");

  @Test
  void createsValidMessage() {
    NewChatMessage message = new NewChatMessage("general", "Alice", "hello", SENT_AT);

    assertThat(message.room()).isEqualTo("general");
    assertThat(message.author()).isEqualTo("Alice");
    assertThat(message.text()).isEqualTo("hello");
    assertThat(message.sentAt()).isEqualTo(SENT_AT);
  }

  @Test
  void stripsRoomAndAuthorButKeepsText() {
    NewChatMessage message = new NewChatMessage("  general  ", "  Alice  ", "  hello  ", SENT_AT);

    assertThat(message.room()).isEqualTo("general");
    assertThat(message.author()).isEqualTo("Alice");
    assertThat(message.text()).isEqualTo("  hello  ");
  }

  @Test
  void rejectsBlankText() {
    assertThatThrownBy(() -> new NewChatMessage("general", "Alice", "   ", SENT_AT))
        .isInstanceOf(InvalidMessageException.class)
        .hasMessageContaining("text");
  }

  @Test
  void rejectsInvalidRoom() {
    assertThatThrownBy(() -> new NewChatMessage("General", "Alice", "hello", SENT_AT))
        .isInstanceOf(InvalidMessageException.class)
        .hasMessageContaining("room");
  }

  @Test
  void rejectsNullSentAt() {
    assertThatThrownBy(() -> new NewChatMessage("general", "Alice", "hello", null))
        .isInstanceOf(InvalidMessageException.class)
        .hasMessageContaining("sentAt");
  }
}
