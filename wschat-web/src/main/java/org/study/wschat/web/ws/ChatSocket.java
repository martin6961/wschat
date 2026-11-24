package org.study.wschat.web.ws;

import jakarta.websocket.CloseReason;
import jakarta.websocket.OnClose;
import jakarta.websocket.OnError;
import jakarta.websocket.OnMessage;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.PathParam;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.study.wschat.domain.model.ChatMessage;
import org.study.wschat.domain.validation.InvalidMessageException;
import org.study.wschat.domain.validation.MessageValidator;
import org.study.wschat.service.ChatService;
import org.study.wschat.web.dto.IncomingMessage;
import org.study.wschat.web.dto.MessageResponse;
import org.study.wschat.web.json.MessageJson;
import tools.jackson.core.JacksonException;

public final class ChatSocket {

  private static final Logger log = LoggerFactory.getLogger(ChatSocket.class);

  private final ChatService chatService;
  private final RoomSessions rooms;

  private String room;
  private WsConnection connection;

  public ChatSocket(ChatService chatService, RoomSessions rooms) {
    this.chatService = chatService;
    this.rooms = rooms;
  }

  @OnOpen
  public void onOpen(Session session, @PathParam("room") String room) {
    connection = new SessionConnection(session);
    try {
      MessageValidator.validateRoom(room);
    } catch (InvalidMessageException e) {
      rooms.sendAndClose(
          connection,
          errorJson(e.getMessage()),
          new CloseReason(CloseReason.CloseCodes.CANNOT_ACCEPT, "invalid room"));
      return;
    }
    this.room = room;
    rooms.add(room, connection);
    log.info("WebSocket opened id={} room={}", connection.id(), room);
  }

  @OnMessage
  public void onMessage(String text, Session session) {
    if (connection == null) {
      log.warn("Ignoring message from uninitialized WebSocket session {}", session.getId());
      return;
    }

    IncomingMessage incoming;
    try {
      incoming = MessageJson.read(text, IncomingMessage.class);
    } catch (JacksonException e) {
      log.debug("Rejected malformed WebSocket message from {}", connection.id(), e);
      sendError("Malformed JSON message");
      return;
    }

    try {
      ChatMessage saved = chatService.post(room, incoming.author(), incoming.text());
      rooms.broadcast(room, MessageJson.writeAsString(MessageResponse.from(saved)));
    } catch (InvalidMessageException e) {
      sendError(e.getMessage());
    } catch (RuntimeException e) {
      log.error("Failed to handle WebSocket message from {}", connection.id(), e);
      sendError("Internal server error");
    }
  }

  @OnClose
  public void onClose(Session session) {
    if (room != null && connection != null) {
      rooms.remove(room, connection);
    }
    log.info("WebSocket closed id={} room={}", connectionId(session), room);
  }

  @OnError
  public void onError(Session session, Throwable error) {
    if (room != null && connection != null) {
      rooms.remove(room, connection);
    }
    log.warn("WebSocket error id={} room={}", connectionId(session), room, error);
  }

  private void sendError(String message) {
    if (room != null && connection != null) {
      rooms.send(room, connection, errorJson(message));
    }
  }

  private String connectionId(Session session) {
    return connection != null ? connection.id() : session.getId();
  }

  private static String errorJson(String message) {
    return MessageJson.error(message);
  }
}
