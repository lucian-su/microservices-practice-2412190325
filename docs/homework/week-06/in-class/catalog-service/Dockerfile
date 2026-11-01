FROM maven:3.9.16-eclipse-temurin-25 AS build
WORKDIR /build
COPY pom.xml ./
COPY src ./src
COPY maven-settings.xml /build/maven-settings.xml
RUN --mount=type=cache,target=/root/.m2,sharing=locked mvn -s /build/maven-settings.xml -U -B -ntp clean package
FROM eclipse-temurin:25.0.4.1_1-jre
WORKDIR /app
COPY --from=build /build/target/*.jar app.jar
USER 10001:10001
EXPOSE 8192
ENTRYPOINT ["java","-jar","/app/app.jar"]
