package org.study.wschat.web;

import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.study.wschat.domain.port.MessageRepository;
import org.study.wschat.persistence.DataSourceFactory;
import org.study.wschat.persistence.JdbcMessageRepository;
import org.study.wschat.persistence.SchemaInitializer;
import org.study.wschat.service.ChatService;
import org.study.wschat.web.config.AppConfig;
import org.study.wschat.web.ws.RoomSessions;

public final class ChatApplication implements AutoCloseable {

  private static final Logger log = LoggerFactory.getLogger(ChatApplication.class);

  private final HikariDataSource dataSource;
  private final ChatService chatService;
  private final RoomSessions rooms;

  private ChatApplication(
      HikariDataSource dataSource, ChatService chatService, RoomSessions rooms) {
    this.dataSource = dataSource;
    this.chatService = chatService;
    this.rooms = rooms;
  }

  public static ChatApplication start(AppConfig config) {
    log.info(
        "Starting wschat: db={} pool={} wsCap={} limits={}..{}",
        config.dbUrl(),
        config.poolSize(),
        config.maxPendingChars(),
        config.defaultLimit(),
        config.maxLimit());

    HikariDataSource dataSource =
        DataSourceFactory.create(
            config.dbUrl(), config.dbUser(), config.dbPassword(), config.poolSize());
    try {
      SchemaInitializer.initialize(dataSource);
      MessageRepository repository = new JdbcMessageRepository(dataSource);
      ChatService chatService =
          new ChatService(repository, config.defaultLimit(), config.maxLimit());
      RoomSessions rooms = new RoomSessions(config.maxPendingChars());
      return new ChatApplication(dataSource, chatService, rooms);
    } catch (RuntimeException e) {
      dataSource.close();
      throw e;
    }
  }

  public ChatService chatService() {
    return chatService;
  }

  public RoomSessions rooms() {
    return rooms;
  }

  @Override
  public void close() {
    dataSource.close();
    log.info("wschat stopped");
  }
}
