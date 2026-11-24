package org.study.wschat.web.ws;

import jakarta.websocket.CloseReason;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

final class FakeConnection implements WsConnection {

  private final String id;
  private final List<String> sent = new ArrayList<>();
  private boolean open = true;
  private boolean completeSends = true;
  private Throwable failure;
  private CloseReason closeReason;

  FakeConnection(String id) {
    this.id = id;
  }

  FakeConnection open(boolean value) {
    open = value;
    return this;
  }

  FakeConnection completeSends(boolean value) {
    completeSends = value;
    return this;
  }

  FakeConnection failWith(Throwable error) {
    failure = error;
    return this;
  }

  List<String> sent() {
    return sent;
  }

  boolean isClosed() {
    return !open;
  }

  CloseReason closeReason() {
    return closeReason;
  }

  @Override
  public String id() {
    return id;
  }

  @Override
  public boolean isOpen() {
    return open;
  }

  @Override
  public void sendText(String json, Consumer<Throwable> onComplete) {
    if (!open) {
      throw new IllegalStateException("connection is closed");
    }
    sent.add(json);
    if (failure != null) {
      onComplete.accept(failure);
    } else if (completeSends) {
      onComplete.accept(null);
    }
  }

  @Override
  public void close(CloseReason reason) {
    open = false;
    closeReason = reason;
  }
}
