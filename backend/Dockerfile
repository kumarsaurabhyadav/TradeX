FROM maven:3.9.9-eclipse-temurin-21 AS dependencies

WORKDIR /app

ENV MAVEN_OPTS="-Xms128m -Xmx768m -XX:MaxMetaspaceSize=256m"

COPY pom.xml .

RUN mvn -B -DskipTests dependency:go-offline


FROM dependencies AS build

COPY src ./src

RUN mvn -B -Dmaven.test.skip=true package


FROM eclipse-temurin:21-jre-alpine AS runtime

RUN apk add --no-cache curl \
    && addgroup -S tradex \
    && adduser -S -G tradex tradex

WORKDIR /app

COPY --from=build \
    /app/target/exchange-0.0.1-SNAPSHOT.jar \
    app.jar

RUN chown tradex:tradex app.jar

USER tradex

ENV SPRING_PROFILES_ACTIVE=prod

ENV JAVA_TOOL_OPTIONS="-XX:+UseContainerSupport -XX:+ExitOnOutOfMemoryError"

EXPOSE 8080

STOPSIGNAL SIGTERM

HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
    CMD curl --fail --silent --show-error --connect-timeout 2 --max-time 5 http://localhost:8080/api/v1/health || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
