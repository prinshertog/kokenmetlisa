FROM maven:amazoncorretto
WORKDIR /build
COPY . .
RUN mvn clean package -DskipTests

FROM eclipse-temurin:21-jdk-alpine
# Niet als root draaien. Let op: de gemounte Files-map moet schrijfbaar zijn voor uid 10001.
RUN addgroup -S -g 10001 app && adduser -S -u 10001 -G app app
WORKDIR /app
COPY --from=0 /build/target/*.jar app.jar
RUN mkdir -p /app/Files && chown -R app:app /app
USER app
EXPOSE 8080
CMD ["java", "-jar", "app.jar"]