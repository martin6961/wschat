package org.study.wschat.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.study.wschat.domain.model.ChatMessage;
import org.study.wschat.domain.model.NewChatMessage;
import org.study.wschat.domain.port.MessageRepository;
import org.study.wschat.domain.validation.InvalidMessageException;

class ChatServiceTest {

  private static final Instant NOW = Instant.parse("2026-01-01T12:00:00Z");

  private final StubRepository repository = new StubRepository();
  private final ChatService service =
      new ChatService(repository, Clock.fixed(NOW, ZoneOffset.UTC));

  @Test
  void postStampsCurrentTimeAndSaves() {
    ChatMessage saved = service.post("general", "alice", "hello");

    assertThat(saved.id()).isEqualTo(1L);
    assertThat(saved.room()).isEqualTo("general");
    assertThat(saved.author()).isEqualTo("alice");
    assertThat(saved.text()).isEqualTo("hello");
    assertThat(saved.sentAt()).isEqualTo(NOW);
  }

  @Test
  void postRejectsInvalidRoomBeforeSaving() {
    assertThatThrownBy(() -> service.post("Bad Room", "alice", "hello"))
        .isInstanceOf(InvalidMessageException.class)
        .hasMessageContaining("lowercase");
    assertThat(repository.saveCalls).isZero();
  }

  @Test
  void postRejectsBlankText() {
    assertThatThrownBy(() -> service.post("general", "alice", "   "))
        .isInstanceOf(InvalidMessageException.class)
        .hasMessageContaining("text must not be blank");
  }

  @Test
  void recentRejectsBlankRoom() {
    assertThatThrownBy(() -> service.recent("  ", 10))
        .isInstanceOf(InvalidMessageException.class)
        .hasMessageContaining("room must not be blank");
  }

  @Test
  void recentRejectsLimitBelowOne() {
    assertThatThrownBy(() -> service.recent("general", 0))
        .isInstanceOf(InvalidMessageException.class)
        .hasMessageContaining("between 1 and 100");
  }

  @Test
  void recentRejectsLimitAboveMaximum() {
    assertThatThrownBy(() -> service.recent("general", 101))
        .isInstanceOf(InvalidMessageException.class)
        .hasMessageContaining("between 1 and 100");
  }

  @Test
  void recentReturnsOldestFirst() {
    repository.recent.addAll(
        List.of(
            message(3, "2026-01-01T12:00:03Z"),
            message(2, "2026-01-01T12:00:02Z"),
            message(1, "2026-01-01T12:00:01Z")));

    List<ChatMessage> messages = service.recent("general", 10);

    assertThat(messages).extracting(ChatMessage::id).containsExactly(1L, 2L, 3L);
  }

  @Test
  void recentNormalizesRoomAndPassesLimitToRepository() {
    service.recent("  general  ", 25);

    assertThat(repository.lastRoom).isEqualTo("general");
    assertThat(repository.lastLimit).isEqualTo(25);
  }

  @Test
  void usesConfiguredLimits() {
    ChatService custom = new ChatService(repository, Clock.fixed(NOW, ZoneOffset.UTC), 10, 20);

    assertThat(custom.defaultLimit()).isEqualTo(10);
    assertThat(custom.maxLimit()).isEqualTo(20);
    assertThatThrownBy(() -> custom.recent("general", 21))
        .isInstanceOf(InvalidMessageException.class)
        .hasMessageContaining("between 1 and 20");
  }

  private static ChatMessage message(long id, String sentAt) {
    return new ChatMessage(
        id, new NewChatMessage("general", "alice", "message " + id, Instant.parse(sentAt)));
  }

  private static final class StubRepository implements MessageRepository {

    private final List<ChatMessage> recent = new ArrayList<>();
    private String lastRoom;
    private int lastLimit;
    private int saveCalls;
    private long nextId = 1;

    @Override
    public ChatMessage save(NewChatMessage message) {
      saveCalls++;
      return new ChatMessage(nextId++, message);
    }

    @Override
    public List<ChatMessage> findRecent(String room, int limit) {
      lastRoom = room;
      lastLimit = limit;
      return recent;
    }
  }
}
