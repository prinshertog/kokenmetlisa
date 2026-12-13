FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
# Eerst alleen de pom, zodat dependencies gecached worden zolang pom.xml niet wijzigt.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:21-jre-alpine
# Niet als root draaien. Let op: de gemounte Files-map moet schrijfbaar zijn voor uid 10001.
RUN addgroup -S -g 10001 app && adduser -S -u 10001 -G app app
WORKDIR /app
COPY --from=build /build/target/*.jar app.jar
RUN mkdir -p /app/Files && chown -R app:app /app
USER app
EXPOSE 8080
CMD ["java", "-jar", "app.jar"]
