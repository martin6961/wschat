package org.study.wschat.web.json;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.study.wschat.domain.model.ChatMessage;
import org.study.wschat.domain.model.NewChatMessage;
import org.study.wschat.web.dto.IncomingMessage;
import org.study.wschat.web.dto.MessageResponse;
import org.study.wschat.web.dto.NewMessageRequest;
import tools.jackson.core.JacksonException;

class MessageJsonTest {

  @Test
  void readsNewMessageRequest() {
    NewMessageRequest request =
        read(
            """
            {"room":"general","author":"alice","text":"hello"}
            """);

    assertThat(request.room()).isEqualTo("general");
    assertThat(request.author()).isEqualTo("alice");
    assertThat(request.text()).isEqualTo("hello");
  }

  @Test
  void rejectsUnknownProperties() {
    assertThatThrownBy(
            () ->
                read(
                    """
                    {"room":"general","author":"alice","text":"hello","extra":true}
                    """))
        .isInstanceOf(JacksonException.class);
  }

  @Test
  void rejectsMalformedJson() {
    assertThatThrownBy(() -> read("{")).isInstanceOf(JacksonException.class);
  }

  @Test
  void readsIncomingMessage() {
    IncomingMessage message =
        MessageJson.read(
            """
            {"author":"alice","text":"hello"}
            """,
            IncomingMessage.class);

    assertThat(message.author()).isEqualTo("alice");
    assertThat(message.text()).isEqualTo("hello");
  }

  @Test
  void rejectsUnknownIncomingProperties() {
    assertThatThrownBy(
            () ->
                MessageJson.read(
                    """
                    {"author":"alice","text":"hello","room":"general"}
                    """,
                    IncomingMessage.class))
        .isInstanceOf(JacksonException.class);
  }

  @Test
  void writesMessageResponse() {
    ByteArrayOutputStream out = new ByteArrayOutputStream();

    MessageJson.write(
        out,
        new MessageResponse(
            1, "general", "alice", "hello", Instant.parse("2026-01-01T12:00:00Z")));

    assertThat(out.toString(UTF_8))
        .contains("\"id\":1")
        .contains("\"room\":\"general\"")
        .contains("\"author\":\"alice\"")
        .contains("\"text\":\"hello\"")
        .contains("\"sentAt\":\"2026-01-01T12:00:00Z\"");
  }

  @Test
  void writesMessageList() {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    List<MessageResponse> messages =
        MessageResponse.from(
            List.of(
                new ChatMessage(
                    1,
                    new NewChatMessage(
                        "general", "alice", "hello", Instant.parse("2026-01-01T12:00:00Z")))));

    MessageJson.write(out, messages);

    assertThat(out.toString(UTF_8)).startsWith("[").contains("\"id\":1");
  }

  private static NewMessageRequest read(String json) {
    return MessageJson.read(new ByteArrayInputStream(json.getBytes(UTF_8)));
  }
}
