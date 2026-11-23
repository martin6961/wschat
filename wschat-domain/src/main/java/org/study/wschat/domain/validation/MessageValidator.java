package org.study.wschat.domain.validation;

import java.util.regex.Pattern;

public final class MessageValidator {

  public static final int MAX_ROOM_LENGTH = 32;
  public static final int MAX_AUTHOR_LENGTH = 32;
  public static final int MAX_TEXT_LENGTH = 2000;

  private static final Pattern ROOM_PATTERN = Pattern.compile("[a-z0-9-]+");

  private MessageValidator() {}

  public static void validate(String room, String author, String text) {
    validateRoom(room);
    validateAuthor(author);
    validateText(text);
  }

  public static void validateRoom(String room) {
    if (room == null || room.isBlank()) {
      throw new InvalidMessageException("room must not be blank");
    }
    if (room.length() > MAX_ROOM_LENGTH) {
      throw new InvalidMessageException(
          "room must be at most %d characters".formatted(MAX_ROOM_LENGTH));
    }
    if (!ROOM_PATTERN.matcher(room).matches()) {
      throw new InvalidMessageException(
          "room must contain only lowercase letters, digits, and hyphens");
    }
  }

  public static void validateAuthor(String author) {
    if (author == null || author.isBlank()) {
      throw new InvalidMessageException("author must not be blank");
    }
    if (author.length() > MAX_AUTHOR_LENGTH) {
      throw new InvalidMessageException(
          "author must be at most %d characters".formatted(MAX_AUTHOR_LENGTH));
    }
  }

  public static void validateText(String text) {
    if (text == null || text.isBlank()) {
      throw new InvalidMessageException("text must not be blank");
    }
    if (text.length() > MAX_TEXT_LENGTH) {
      throw new InvalidMessageException(
          "text must be at most %d characters".formatted(MAX_TEXT_LENGTH));
    }
  }
}
