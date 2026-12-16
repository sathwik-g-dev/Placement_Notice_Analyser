# Stage 1: Build the application with Maven
FROM maven:3.9.16-eclipse-temurin-17 AS builder
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests

# Stage 2: Run the application with JRE
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=builder /app/target/placement-notice-analyzer-1.0.0.jar app.jar
EXPOSE 10000
ENTRYPOINT ["sh", "-c", "java -jar app.jar --server.port=${PORT:-10000}"]
