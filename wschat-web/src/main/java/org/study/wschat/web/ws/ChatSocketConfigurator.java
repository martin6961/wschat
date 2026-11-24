package org.study.wschat.web.ws;

import jakarta.websocket.server.ServerEndpointConfig;
import java.util.Objects;
import org.study.wschat.service.ChatService;

public final class ChatSocketConfigurator extends ServerEndpointConfig.Configurator {

  private final ChatService chatService;
  private final RoomSessions rooms;

  public ChatSocketConfigurator(ChatService chatService, RoomSessions rooms) {
    this.chatService = Objects.requireNonNull(chatService, "chatService");
    this.rooms = Objects.requireNonNull(rooms, "rooms");
  }

  @Override
  public <T> T getEndpointInstance(Class<T> endpointClass) {
    if (endpointClass != ChatSocket.class) {
      throw new IllegalArgumentException("Unsupported endpoint: " + endpointClass.getName());
    }
    return endpointClass.cast(new ChatSocket(chatService, rooms));
  }
}
