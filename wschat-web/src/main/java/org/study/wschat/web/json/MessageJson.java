package org.study.wschat.web.json;

import java.io.InputStream;
import java.io.OutputStream;
import org.study.wschat.web.dto.ErrorResponse;
import org.study.wschat.web.dto.NewMessageRequest;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

public final class MessageJson {

  private static final JsonMapper MAPPER =
      JsonMapper.builder()
          .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
          .build();

  private MessageJson() {}

  public static NewMessageRequest read(InputStream in) {
    return MAPPER.readValue(in, NewMessageRequest.class);
  }

  public static <T> T read(String json, Class<T> type) {
    return MAPPER.readValue(json, type);
  }

  public static void write(OutputStream out, Object value) {
    MAPPER.writeValue(out, value);
  }

  public static String writeAsString(Object value) {
    return MAPPER.writeValueAsString(value);
  }

  public static String error(String message) {
    return writeAsString(new ErrorResponse(message));
  }
}
