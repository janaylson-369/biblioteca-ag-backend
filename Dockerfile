FROM eclipse-temurin:25-jdk AS jre-builder

RUN $JAVA_HOME/bin/jlink \
    --add-modules java.base,java.compiler,java.logging,java.xml,java.sql,java.transaction.xa,java.naming,java.desktop,java.management,java.security.jgss,java.security.sasl,java.instrument,java.net.http,jdk.unsupported,jdk.crypto.ec,jdk.charsets,jdk.zipfs \
    --strip-debug \
    --no-man-pages \
    --no-header-files \
    --compress=zip-6 \
    --output /custom-jre

FROM debian:bookworm-slim

RUN apt-get update && \
    apt-get install -y --no-install-recommends ca-certificates fontconfig libfreetype6 && \
    rm -rf /var/lib/apt/lists/*

COPY --from=public.ecr.aws/awsguru/aws-lambda-adapter:0.8.4 /lambda-adapter /opt/extensions/lambda-adapter

ENV JAVA_HOME=/opt/java
ENV PATH="${JAVA_HOME}/bin:${PATH}"
COPY --from=jre-builder /custom-jre $JAVA_HOME

WORKDIR /app
COPY target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", \
    "-XX:TieredStopAtLevel=1", \
    "-XX:+UseSerialGC", \
    "-XX:MaxRAMPercentage=75.0", \
    "-Dspring.main.lazy-initialization=true", \
    "-jar", "app.jar"]