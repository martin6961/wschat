package org.study.wschat.service;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.study.wschat.domain.model.ChatMessage;
import org.study.wschat.domain.model.NewChatMessage;
import org.study.wschat.domain.port.MessageRepository;
import org.study.wschat.domain.validation.InvalidMessageException;
import org.study.wschat.domain.validation.MessageValidator;

public final class ChatService {

  public static final int DEFAULT_LIMIT = 50;
  public static final int MAX_LIMIT = 100;

  private static final Logger log = LoggerFactory.getLogger(ChatService.class);

  private final MessageRepository repository;
  private final Clock clock;
  private final int defaultLimit;
  private final int maxLimit;

  public ChatService(MessageRepository repository) {
    this(repository, Clock.systemUTC(), DEFAULT_LIMIT, MAX_LIMIT);
  }

  public ChatService(MessageRepository repository, int defaultLimit, int maxLimit) {
    this(repository, Clock.systemUTC(), defaultLimit, maxLimit);
  }

  ChatService(MessageRepository repository, Clock clock) {
    this(repository, clock, DEFAULT_LIMIT, MAX_LIMIT);
  }

  ChatService(MessageRepository repository, Clock clock, int defaultLimit, int maxLimit) {
    this.repository = Objects.requireNonNull(repository, "repository");
    this.clock = Objects.requireNonNull(clock, "clock");
    if (defaultLimit < 1 || maxLimit < defaultLimit) {
      throw new IllegalArgumentException("limits must satisfy 1 <= defaultLimit <= maxLimit");
    }
    this.defaultLimit = defaultLimit;
    this.maxLimit = maxLimit;
  }

  public int defaultLimit() {
    return defaultLimit;
  }

  public int maxLimit() {
    return maxLimit;
  }

  public ChatMessage post(String room, String author, String text) {
    NewChatMessage message = new NewChatMessage(room, author, text, clock.instant());
    ChatMessage saved = repository.save(message);
    log.info("Saved message id={} room={} author={}", saved.id(), saved.room(), saved.author());
    return saved;
  }

  public List<ChatMessage> recent(String room, int limit) {
    String normalizedRoom = room == null ? null : room.strip();
    MessageValidator.validateRoom(normalizedRoom);
    if (limit < 1 || limit > maxLimit) {
      throw new InvalidMessageException("limit must be between 1 and %d".formatted(maxLimit));
    }
    List<ChatMessage> newestFirst = repository.findRecent(normalizedRoom, limit);
    List<ChatMessage> oldestFirst = new ArrayList<>(newestFirst);
    Collections.reverse(oldestFirst);
    log.debug("Loaded {} message(s) for room={}", oldestFirst.size(), normalizedRoom);
    return List.copyOf(oldestFirst);
  }
}
