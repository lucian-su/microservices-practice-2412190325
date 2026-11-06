FROM maven:3.9.16-eclipse-temurin-25 AS builder
WORKDIR /app
COPY pom.xml .
COPY src ./src
COPY maven-settings.xml /build/maven-settings.xml
ARG MAVEN_USE_PROXY=false
RUN --mount=type=cache,target=/root/.m2,sharing=locked \
    if [ "$MAVEN_USE_PROXY" = "true" ]; then \
      sed -i 's#<active>false</active>#<active>true</active>#' /build/maven-settings.xml; \
    fi && mvn -s /build/maven-settings.xml -B -ntp clean package

FROM eclipse-temurin:25.0.4.1_1-jre
WORKDIR /app
COPY --from=builder /app/target/*.jar app.jar
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "app.jar"]
