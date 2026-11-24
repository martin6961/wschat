package org.study.wschat.web.ws;

import jakarta.websocket.CloseReason;
import jakarta.websocket.Session;
import java.io.IOException;
import java.util.Objects;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class SessionConnection implements WsConnection {

  private static final Logger log = LoggerFactory.getLogger(SessionConnection.class);

  private final Session session;

  SessionConnection(Session session) {
    this.session = Objects.requireNonNull(session, "session");
  }

  @Override
  public String id() {
    return session.getId();
  }

  @Override
  public boolean isOpen() {
    return session.isOpen();
  }

  @Override
  public void sendText(String json, Consumer<Throwable> onComplete) {
    session
        .getAsyncRemote()
        .sendText(
            json,
            result -> {
              if (result.isOK()) {
                onComplete.accept(null);
              } else {
                onComplete.accept(result.getException());
              }
            });
  }

  @Override
  public void close(CloseReason reason) {
    try {
      session.close(reason);
    } catch (IOException e) {
      log.debug("Failed to close WebSocket session {}", session.getId(), e);
    }
  }
}
