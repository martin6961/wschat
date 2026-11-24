package org.study.wschat.web.ws;

import jakarta.websocket.CloseReason;
import java.util.function.Consumer;

interface WsConnection {

  String id();

  boolean isOpen();

  void sendText(String json, Consumer<Throwable> onComplete);

  void close(CloseReason reason);
}
