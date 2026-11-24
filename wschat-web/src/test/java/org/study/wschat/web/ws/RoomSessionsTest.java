package org.study.wschat.web.ws;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.websocket.CloseReason;
import org.junit.jupiter.api.Test;

class RoomSessionsTest {

  private final RoomSessions rooms = new RoomSessions(1_000_000);

  @Test
  void broadcastsToAllSessionsInRoom() {
    FakeConnection alice = new FakeConnection("alice");
    FakeConnection bob = new FakeConnection("bob");
    FakeConnection other = new FakeConnection("other");

    rooms.add("general", alice);
    rooms.add("general", bob);
    rooms.add("random", other);

    rooms.broadcast("general", "{\"text\":\"hi\"}");

    assertThat(alice.sent()).containsExactly("{\"text\":\"hi\"}");
    assertThat(bob.sent()).containsExactly("{\"text\":\"hi\"}");
    assertThat(other.sent()).isEmpty();
  }

  @Test
  void removesClosedSession() {
    FakeConnection alice = new FakeConnection("alice");
    rooms.add("general", alice);

    rooms.remove("general", alice);
    rooms.broadcast("general", "{\"text\":\"hi\"}");

    assertThat(alice.sent()).isEmpty();
  }

  @Test
  void skipsClosedSession() {
    FakeConnection alice = new FakeConnection("alice").open(false);
    rooms.add("general", alice);

    rooms.broadcast("general", "{\"text\":\"hi\"}");

    assertThat(alice.sent()).isEmpty();
  }

  @Test
  void closesSlowSessionInsteadOfQueueing() {
    FakeConnection alice = new FakeConnection("alice").completeSends(false);
    RoomSessions slowRooms = new RoomSessions(5);
    slowRooms.add("general", alice);

    String big = "x".repeat(10);
    slowRooms.broadcast("general", big);
    slowRooms.broadcast("general", big);

    assertThat(alice.sent()).hasSize(1);
    assertThat(alice.isClosed()).isTrue();
    assertThat(alice.closeReason().getCloseCode().getCode()).isEqualTo(1013);
  }

  @Test
  void sendsToSingleSession() {
    FakeConnection alice = new FakeConnection("alice");
    FakeConnection bob = new FakeConnection("bob");
    rooms.add("general", alice);
    rooms.add("general", bob);

    rooms.send("general", alice, "{\"error\":\"no\"}");

    assertThat(alice.sent()).containsExactly("{\"error\":\"no\"}");
    assertThat(bob.sent()).isEmpty();
  }

  @Test
  void sendAndCloseDeliversThenCloses() {
    FakeConnection alice = new FakeConnection("alice");

    rooms.sendAndClose(
        alice, "bye", new CloseReason(CloseReason.CloseCodes.CANNOT_ACCEPT, "invalid room"));

    assertThat(alice.sent()).containsExactly("bye");
    assertThat(alice.isClosed()).isTrue();
    assertThat(alice.closeReason().getReasonPhrase()).isEqualTo("invalid room");
  }

  @Test
  void removeOfUnknownRoomIsNoOp() {
    rooms.remove("missing", new FakeConnection("alice"));

    rooms.broadcast("missing", "{}");
  }
}
