# syntax=docker/dockerfile:1

# Build stage: assemble the server distribution with all dependencies.
FROM gradle:jdk25 AS build
WORKDIR /app
COPY settings.gradle.kts build.gradle.kts gradle.properties ./
COPY common ./common
COPY server ./server
COPY client ./client
RUN gradle :server:installDist --no-daemon

# Runtime stage: slim JRE plus the generated distribution.
FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /app/server/build/install/server ./
EXPOSE 8080
ENTRYPOINT ["bin/server"]
