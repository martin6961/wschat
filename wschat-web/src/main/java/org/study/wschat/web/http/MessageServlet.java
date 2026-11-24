package org.study.wschat.web.http;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.study.wschat.domain.model.ChatMessage;
import org.study.wschat.domain.validation.InvalidMessageException;
import org.study.wschat.service.ChatService;
import org.study.wschat.web.dto.ErrorResponse;
import org.study.wschat.web.dto.MessageResponse;
import org.study.wschat.web.dto.NewMessageRequest;
import org.study.wschat.web.json.MessageJson;
import tools.jackson.core.JacksonException;

@WebServlet(name = "messageServlet", urlPatterns = "/api/messages")
public final class MessageServlet extends HttpServlet {

  private static final Logger log = LoggerFactory.getLogger(MessageServlet.class);

  private ChatService chatService;

  @Override
  public void init() throws ServletException {
    Object value = getServletContext().getAttribute(ChatService.class.getName());
    if (value instanceof ChatService service) {
      chatService = service;
      return;
    }
    throw new ServletException("ChatService is not initialized");
  }

  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
    resp.setHeader("Cache-Control", "no-store");
    try {
      String room = req.getParameter("room");
      int limit = parseLimit(req.getParameter("limit"));
      List<ChatMessage> messages = chatService.recent(room, limit);
      write(resp, HttpServletResponse.SC_OK, MessageResponse.from(messages));
    } catch (InvalidMessageException e) {
      writeError(resp, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
    } catch (RuntimeException e) {
      log.error("Failed to load messages", e);
      writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Internal server error");
    }
  }

  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
    if (!isJson(req.getContentType())) {
      writeError(
          resp,
          HttpServletResponse.SC_UNSUPPORTED_MEDIA_TYPE,
          "Content-Type must be application/json");
      return;
    }

    NewMessageRequest body;
    try (InputStream in = req.getInputStream()) {
      body = MessageJson.read(in);
    } catch (JacksonException e) {
      log.debug("Rejected malformed JSON body", e);
      writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "Malformed JSON body");
      return;
    } catch (IOException e) {
      log.warn("Failed to read request body", e);
      writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "Could not read request body");
      return;
    }

    try {
      ChatMessage saved = chatService.post(body.room(), body.author(), body.text());
      write(resp, HttpServletResponse.SC_CREATED, MessageResponse.from(saved));
    } catch (InvalidMessageException e) {
      writeError(resp, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
    } catch (RuntimeException e) {
      log.error("Failed to save message", e);
      writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Internal server error");
    }
  }

  private int parseLimit(String raw) {
    if (raw == null || raw.isBlank()) {
      return chatService.defaultLimit();
    }
    try {
      return Integer.parseInt(raw.strip());
    } catch (NumberFormatException e) {
      throw new InvalidMessageException("limit must be an integer");
    }
  }

  private static boolean isJson(String contentType) {
    return contentType != null
        && contentType.toLowerCase(Locale.ROOT).startsWith("application/json");
  }

  private static void write(HttpServletResponse resp, int status, Object value) throws IOException {
    resp.setStatus(status);
    resp.setContentType("application/json");
    resp.setCharacterEncoding("UTF-8");
    MessageJson.write(resp.getOutputStream(), value);
  }

  private static void writeError(HttpServletResponse resp, int status, String message)
      throws IOException {
    write(resp, status, new ErrorResponse(message));
  }
}
