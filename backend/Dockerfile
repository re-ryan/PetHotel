# syntax=docker/dockerfile:1

FROM eclipse-temurin:21-jdk-alpine AS build

WORKDIR /workspace

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw \
    && ./mvnw -B -ntp dependency:go-offline

COPY src/ src/
RUN ./mvnw -B -ntp clean package \
    && cp target/pethotel-*.jar target/aplicacao.jar

FROM eclipse-temurin:21-jre-alpine AS runtime

RUN addgroup -S pethotel \
    && adduser -S pethotel -G pethotel

WORKDIR /app

COPY --from=build --chown=pethotel:pethotel /workspace/target/aplicacao.jar aplicacao.jar

USER pethotel

EXPOSE 8080

ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0"

ENTRYPOINT ["java", "-jar", "/app/aplicacao.jar"]
