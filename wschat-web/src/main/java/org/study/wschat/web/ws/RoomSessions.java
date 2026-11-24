package org.study.wschat.web.ws;

import jakarta.websocket.CloseReason;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class RoomSessions {

  private final long maxPendingChars;
  private final ConcurrentMap<String, ConcurrentMap<WsConnection, SessionHandle>> rooms =
      new ConcurrentHashMap<>();

  public RoomSessions(long maxPendingChars) {
    if (maxPendingChars <= 0) {
      throw new IllegalArgumentException("maxPendingChars must be positive");
    }
    this.maxPendingChars = maxPendingChars;
  }

  void add(String room, WsConnection connection) {
    rooms
        .computeIfAbsent(room, key -> new ConcurrentHashMap<>())
        .put(connection, new SessionHandle(connection, maxPendingChars));
  }

  void remove(String room, WsConnection connection) {
    rooms.computeIfPresent(
        room,
        (key, sessions) -> {
          sessions.remove(connection);
          return sessions.isEmpty() ? null : sessions;
        });
  }

  void broadcast(String room, String json) {
    ConcurrentMap<WsConnection, SessionHandle> sessions = rooms.get(room);
    if (sessions == null) {
      return;
    }
    for (SessionHandle handle : List.copyOf(sessions.values())) {
      handle.send(json);
    }
  }

  void send(String room, WsConnection connection, String json) {
    ConcurrentMap<WsConnection, SessionHandle> sessions = rooms.get(room);
    if (sessions == null) {
      return;
    }
    SessionHandle handle = sessions.get(connection);
    if (handle != null) {
      handle.send(json);
    }
  }

  void sendAndClose(WsConnection connection, String json, CloseReason reason) {
    new SessionHandle(connection, maxPendingChars).sendThenClose(json, reason);
  }
}
