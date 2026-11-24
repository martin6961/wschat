package org.study.wschat.web.http;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.Serial;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@WebServlet("/health")
public final class HealthServlet extends HttpServlet {

  @Serial private static final long serialVersionUID = 1L;

  private static final Logger log = LoggerFactory.getLogger(HealthServlet.class);

  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
    log.debug("Health check from {}", req.getRemoteAddr());
    resp.setContentType("application/json");
    resp.setCharacterEncoding("UTF-8");
    resp.getWriter()
        .write(
            """
            {"status":"UP","time":"%s"}
            """
                .formatted(Instant.now()));
  }
}
