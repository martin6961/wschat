package org.study.wschat.domain.model;

import java.time.Instant;
import org.study.wschat.domain.validation.InvalidMessageException;

public record ChatMessage(long id, NewChatMessage content) {

  public ChatMessage {
    if (id <= 0) {
      throw new InvalidMessageException("id must be positive");
    }
    if (content == null) {
      throw new InvalidMessageException("content must not be null");
    }
  }

  public String room() {
    return content.room();
  }

  public String author() {
    return content.author();
  }

  public String text() {
    return content.text();
  }

  public Instant sentAt() {
    return content.sentAt();
  }
}
