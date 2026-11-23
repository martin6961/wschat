package org.study.wschat.domain.validation;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class MessageValidatorTest {

  @Nested
  class RoomValidation {

    @ParameterizedTest
    @ValueSource(strings = {"a", "general", "room-42", "abcdefghijklmnopqrstuvwxyz012345"})
    void acceptsValidRooms(String room) {
      assertThatCode(() -> MessageValidator.validateRoom(room)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "General", "room_1", "room 1", "room!"})
    void rejectsInvalidRooms(String room) {
      assertThatThrownBy(() -> MessageValidator.validateRoom(room))
          .isInstanceOf(InvalidMessageException.class);
    }

    @Test
    void rejectsRoomLongerThanLimit() {
      String room = "a".repeat(MessageValidator.MAX_ROOM_LENGTH + 1);

      assertThatThrownBy(() -> MessageValidator.validateRoom(room))
          .isInstanceOf(InvalidMessageException.class)
          .hasMessageContaining("at most");
    }
  }

  @Nested
  class AuthorValidation {

    @ParameterizedTest
    @ValueSource(strings = {"A", "Alice", "abcdefghijklmnopqrstuvwxyz012345"})
    void acceptsValidAuthors(String author) {
      assertThatCode(() -> MessageValidator.validateAuthor(author)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejectsBlankAuthors(String author) {
      assertThatThrownBy(() -> MessageValidator.validateAuthor(author))
          .isInstanceOf(InvalidMessageException.class);
    }

    @Test
    void rejectsAuthorLongerThanLimit() {
      String author = "a".repeat(MessageValidator.MAX_AUTHOR_LENGTH + 1);

      assertThatThrownBy(() -> MessageValidator.validateAuthor(author))
          .isInstanceOf(InvalidMessageException.class)
          .hasMessageContaining("at most");
    }
  }

  @Nested
  class TextValidation {

    @ParameterizedTest
    @ValueSource(strings = {"hi", "hello world"})
    void acceptsValidText(String text) {
      assertThatCode(() -> MessageValidator.validateText(text)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\n\t"})
    void rejectsBlankText(String text) {
      assertThatThrownBy(() -> MessageValidator.validateText(text))
          .isInstanceOf(InvalidMessageException.class);
    }

    @Test
    void acceptsTextAtLimit() {
      String text = "a".repeat(MessageValidator.MAX_TEXT_LENGTH);

      assertThatCode(() -> MessageValidator.validateText(text)).doesNotThrowAnyException();
    }

    @Test
    void rejectsTextOverLimit() {
      String text = "a".repeat(MessageValidator.MAX_TEXT_LENGTH + 1);

      assertThatThrownBy(() -> MessageValidator.validateText(text))
          .isInstanceOf(InvalidMessageException.class)
          .hasMessageContaining("at most");
    }
  }

  @Test
  void validatesCompleteMessage() {
    assertThatCode(() -> MessageValidator.validate("general", "Alice", "hello"))
        .doesNotThrowAnyException();
  }
}
