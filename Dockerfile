# Java 17 runtime
FROM eclipse-temurin:17-jre

# Application directory
WORKDIR /app

# Copy the generated JAR
COPY target/platform-0.0.1-SNAPSHOT.war app.war

# Application port
EXPOSE 8080

# Run Spring Boot
ENTRYPOINT ["java", "-jar", "app.war"]