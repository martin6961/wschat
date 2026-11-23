package org.study.wschat.domain.model;

import java.time.Instant;
import org.study.wschat.domain.validation.InvalidMessageException;
import org.study.wschat.domain.validation.MessageValidator;

public record NewChatMessage(String room, String author, String text, Instant sentAt) {

  public NewChatMessage {
    room = stripToNull(room);
    author = stripToNull(author);
    MessageValidator.validate(room, author, text);
    if (sentAt == null) {
      throw new InvalidMessageException("sentAt must not be null");
    }
  }

  private static String stripToNull(String value) {
    if (value == null) {
      return null;
    }
    String stripped = value.strip();
    return stripped.isEmpty() ? null : stripped;
  }
}
