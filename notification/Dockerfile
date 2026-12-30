FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY . .
RUN mvn -B -pl notification -am package -DskipTests
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN groupadd -r shop && useradd -r -g shop shop
COPY --from=build /build/notification/target/notification-1.0.0.jar app.jar
USER shop
EXPOSE 8080
ENTRYPOINT ["java","-XX:MaxRAMPercentage=75","-jar","app.jar"]
