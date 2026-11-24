package org.study.wschat.web.ws;

import jakarta.websocket.CloseReason;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class SessionHandle {

  private static final Logger log = LoggerFactory.getLogger(SessionHandle.class);
  private static final CloseReason SLOW_CLIENT =
      new CloseReason(CloseReason.CloseCodes.TRY_AGAIN_LATER, "slow client");
  private static final CloseReason SEND_FAILED =
      new CloseReason(CloseReason.CloseCodes.UNEXPECTED_CONDITION, "send failed");

  private final WsConnection connection;
  private final long maxPendingChars;
  private final ReentrantLock lock = new ReentrantLock();
  private final AtomicLong pendingChars = new AtomicLong();

  SessionHandle(WsConnection connection, long maxPendingChars) {
    this.connection = connection;
    this.maxPendingChars = maxPendingChars;
  }

  void send(String json) {
    dispatch(json, () -> {});
  }

  void sendThenClose(String json, CloseReason reason) {
    dispatch(json, () -> close(reason));
  }

  private void dispatch(String json, Runnable onSuccess) {
    boolean slow = false;
    lock.lock();
    try {
      if (!connection.isOpen()) {
        return;
      }
      long pending = pendingChars.get();
      if (pending > maxPendingChars) {
        slow = true;
      } else {
        long chars = json.length();
        pendingChars.addAndGet(chars);
        try {
          connection.sendText(json, error -> onSendComplete(chars, error, onSuccess));
        } catch (RuntimeException e) {
          pendingChars.addAndGet(-chars);
          throw e;
        }
      }
    } catch (IllegalStateException e) {
      log.debug("WebSocket session {} is not available for sending", connection.id(), e);
    } finally {
      lock.unlock();
    }
    if (slow) {
      log.warn(
          "Closing slow WebSocket client {} ({} chars pending)",
          connection.id(),
          pendingChars.get());
      close(SLOW_CLIENT);
    }
  }

  private void onSendComplete(long chars, Throwable error, Runnable onSuccess) {
    pendingChars.addAndGet(-chars);
    if (error != null) {
      log.debug("Failed to send to WebSocket session {}", connection.id(), error);
      close(SEND_FAILED);
      return;
    }
    try {
      onSuccess.run();
    } catch (RuntimeException e) {
      log.warn("Send completion callback failed for WebSocket session {}", connection.id(), e);
    }
  }

  void close(CloseReason reason) {
    connection.close(reason);
  }
}
