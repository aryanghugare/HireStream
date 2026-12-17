# One Dockerfile for every Java module. The build stage compiles ALL modules once (BuildKit reuses
# it for every service); the runtime stage copies one jar, chosen with the MODULE build argument:
#   docker build --build-arg MODULE=services/job-service -t hirestream/job-service .

# ---------- build ----------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY . .
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp -q package -DskipTests

# ---------- runtime ----------
FROM eclipse-temurin:21-jre
ARG MODULE
WORKDIR /app
RUN useradd --system --uid 10001 app
COPY --from=build /src/${MODULE}/target/*-SNAPSHOT.jar app.jar
# config-server reads its files from here (CONFIG_REPO_LOCATION); harmless for the others
COPY --from=build /src/config-repo /app/config-repo
USER app
# Heap as a share of the container's memory limit instead of a fixed -Xmx.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+ExitOnOutOfMemoryError"
ENTRYPOINT ["java", "-jar", "app.jar"]
