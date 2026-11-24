package org.study.wschat.web;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.study.wschat.service.ChatService;
import org.study.wschat.web.config.AppConfig;
import org.study.wschat.web.ws.WebSocketRegistration;

@WebListener
public final class AppContextListener implements ServletContextListener {

  private static final Logger log = LoggerFactory.getLogger(AppContextListener.class);

  private ChatApplication app;

  @Override
  public void contextInitialized(ServletContextEvent event) {
    try {
      app = ChatApplication.start(AppConfig.load());
      event.getServletContext().setAttribute(ChatService.class.getName(), app.chatService());
      WebSocketRegistration.register(event.getServletContext(), app.chatService(), app.rooms());
    } catch (RuntimeException e) {
      if (app != null) {
        app.close();
      }
      log.error("Failed to start wschat", e);
      throw e;
    }
  }

  @Override
  public void contextDestroyed(ServletContextEvent event) {
    if (app != null) {
      app.close();
    }
  }
}
