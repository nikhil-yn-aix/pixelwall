# One Dockerfile for every Java service. Build from the repository root:
#   docker build -f services/Dockerfile --build-arg SERVICE=canvas-service -t pixelwall/canvas-service .
FROM maven:3.9-eclipse-temurin-21 AS build
ARG SERVICE
WORKDIR /src
COPY pom.xml .
COPY services services
RUN --mount=type=cache,target=/root/.m2 mvn -q -B -pl services/${SERVICE} -am package -DskipTests

FROM eclipse-temurin:21-jre
ARG SERVICE
RUN useradd --system --uid 1001 app
USER app
COPY --from=build /src/services/${SERVICE}/target/app.jar /app.jar
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70"
ENTRYPOINT ["java", "-jar", "/app.jar"]
