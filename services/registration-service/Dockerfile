FROM maven:3.9.16-eclipse-temurin-25 AS build
WORKDIR /build
COPY pom.xml ./
COPY src ./src
COPY maven-settings.xml /build/maven-settings.xml
ARG MAVEN_USE_PROXY=false
RUN --mount=type=cache,id=week10-maven,target=/root/.m2,sharing=locked if [ "$MAVEN_USE_PROXY" = "true" ]; then sed -i 's/<active>false<\/active>/<active>true<\/active>/' /build/maven-settings.xml; fi && mvn -Dhttps.protocols=TLSv1.2 -Djdk.tls.client.protocols=TLSv1.2 -s /build/maven-settings.xml -B -ntp clean package
FROM eclipse-temurin:25.0.4.1_1-jre
WORKDIR /app
COPY --from=build /build/target/registration-service-0.0.1-SNAPSHOT.jar app.jar
USER 10001:10001
EXPOSE 8093
ENTRYPOINT ["java","-jar","/app/app.jar"]
