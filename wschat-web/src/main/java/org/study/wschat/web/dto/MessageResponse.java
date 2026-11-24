package org.study.wschat.web.dto;

import java.time.Instant;
import java.util.List;
import org.study.wschat.domain.model.ChatMessage;

public record MessageResponse(long id, String room, String author, String text, Instant sentAt) {

  public static MessageResponse from(ChatMessage message) {
    return new MessageResponse(
        message.id(), message.room(), message.author(), message.text(), message.sentAt());
  }

  public static List<MessageResponse> from(List<ChatMessage> messages) {
    return messages.stream().map(MessageResponse::from).toList();
  }
}
