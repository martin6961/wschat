package org.study.wschat.web.ws;

import jakarta.servlet.ServletContext;
import jakarta.websocket.DeploymentException;
import jakarta.websocket.server.ServerContainer;
import jakarta.websocket.server.ServerEndpointConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.study.wschat.service.ChatService;

public final class WebSocketRegistration {

  private static final Logger log = LoggerFactory.getLogger(WebSocketRegistration.class);

  private WebSocketRegistration() {}

  public static void register(
      ServletContext context, ChatService chatService, RoomSessions rooms) {
    Object value = context.getAttribute(ServerContainer.class.getName());
    if (!(value instanceof ServerContainer serverContainer)) {
      throw new IllegalStateException("WebSocket ServerContainer is not available");
    }

    ServerEndpointConfig config =
        ServerEndpointConfig.Builder.create(ChatSocket.class, "/ws/chat/{room}")
            .configurator(new ChatSocketConfigurator(chatService, rooms))
            .build();
    try {
      serverContainer.addEndpoint(config);
    } catch (DeploymentException e) {
      throw new IllegalStateException("Failed to register WebSocket endpoint", e);
    }
    log.info("WebSocket endpoint registered at /ws/chat");
  }
}
