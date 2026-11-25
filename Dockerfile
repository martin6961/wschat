# syntax=docker/dockerfile:1

FROM maven:3.10.0-eclipse-temurin-25 AS build
WORKDIR /src
COPY pom.xml ./
COPY wschat-domain/pom.xml wschat-domain/
COPY wschat-persistence/pom.xml wschat-persistence/
COPY wschat-service/pom.xml wschat-service/
COPY wschat-web/pom.xml wschat-web/
COPY wschat-domain/src wschat-domain/src
COPY wschat-persistence/src wschat-persistence/src
COPY wschat-service/src wschat-service/src
COPY wschat-web/src wschat-web/src
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -DskipTests package

FROM tomcat:11.0-jdk25-temurin-noble
RUN rm -rf /usr/local/tomcat/webapps/* \
 && useradd --system --uid 10001 --home-dir /usr/local/tomcat --shell /usr/sbin/nologin wschat \
 && mkdir -p /data \
 && chown -R wschat:wschat /data /usr/local/tomcat/logs /usr/local/tomcat/temp /usr/local/tomcat/work /usr/local/tomcat/webapps /usr/local/tomcat/conf \
 && apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/*
COPY --from=build --chown=wschat:wschat /src/wschat-web/target/wschat.war /usr/local/tomcat/webapps/wschat.war
USER wschat
EXPOSE 8080
HEALTHCHECK --interval=30m --timeout=3s --start-period=25s --retries=5 \
  CMD curl -fsS http://localhost:8080/wschat/health || exit 1
