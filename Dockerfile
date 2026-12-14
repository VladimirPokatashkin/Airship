FROM eclipse-temurin:25-jdk AS build
WORKDIR /app

COPY gradlew build.gradle settings.gradle ./
COPY gradle ./gradle
COPY src ./src
RUN ./gradlew --no-daemon bootJar

FROM eclipse-temurin:25-jre
WORKDIR /app

COPY --from=build /app/build/libs/*.jar airship.jar
RUN mkdir -p /app/data/media && chown -R 10001:10001 /app/data
USER 10001:10001

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "airship.jar"]
