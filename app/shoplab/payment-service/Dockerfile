FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml ./
RUN mvn -q -DskipTests dependency:go-offline
COPY src ./src
RUN mvn -q -DskipTests package && mvn -q org.apache.maven.plugins:maven-dependency-plugin:3.8.1:copy \
  -Dartifact=io.opentelemetry.javaagent:opentelemetry-javaagent:2.21.0 \
  -DoutputDirectory=/workspace

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/target/payment-service-0.0.1-SNAPSHOT.jar app.jar
COPY --from=build /workspace/opentelemetry-javaagent-2.21.0.jar opentelemetry-javaagent.jar
ENV JAVA_TOOL_OPTIONS="-javaagent:/app/opentelemetry-javaagent.jar"
ENTRYPOINT ["java", "-jar", "app.jar"]
