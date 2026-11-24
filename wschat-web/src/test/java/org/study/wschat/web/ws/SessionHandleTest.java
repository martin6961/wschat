package org.study.wschat.web.ws;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.websocket.CloseReason;
import org.junit.jupiter.api.Test;

class SessionHandleTest {

  @Test
  void sendsToOpenConnection() {
    FakeConnection connection = new FakeConnection("alice");

    new SessionHandle(connection, 100).send("hi");

    assertThat(connection.sent()).containsExactly("hi");
  }

  @Test
  void skipsClosedConnection() {
    FakeConnection connection = new FakeConnection("alice").open(false);

    new SessionHandle(connection, 100).send("hi");

    assertThat(connection.sent()).isEmpty();
  }

  @Test
  void closesSlowConnection() {
    FakeConnection connection = new FakeConnection("alice").completeSends(false);
    SessionHandle handle = new SessionHandle(connection, 5);

    handle.send("0123456789");
    handle.send("0123456789");

    assertThat(connection.sent()).hasSize(1);
    assertThat(connection.isClosed()).isTrue();
    assertThat(connection.closeReason().getCloseCode().getCode()).isEqualTo(1013);
  }

  @Test
  void closesOnSendFailure() {
    FakeConnection connection =
        new FakeConnection("alice").failWith(new IllegalStateException("boom"));

    new SessionHandle(connection, 100).send("hi");

    assertThat(connection.sent()).containsExactly("hi");
    assertThat(connection.isClosed()).isTrue();
    assertThat(connection.closeReason().getCloseCode().getCode()).isEqualTo(1011);
  }

  @Test
  void sendThenCloseClosesAfterSuccess() {
    FakeConnection connection = new FakeConnection("alice");

    new SessionHandle(connection, 100)
        .sendThenClose(
            "bye", new CloseReason(CloseReason.CloseCodes.CANNOT_ACCEPT, "invalid room"));

    assertThat(connection.sent()).containsExactly("bye");
    assertThat(connection.isClosed()).isTrue();
    assertThat(connection.closeReason().getReasonPhrase()).isEqualTo("invalid room");
  }
}
