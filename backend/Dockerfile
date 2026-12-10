# One image for every environment, configured with environment variables (D-010).
# Build from backend/: docker build -t anden-backend .

FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
# Dependencies first, so a code change does not download them again.
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN ./mvnw -B -ntp dependency:go-offline
COPY src src
RUN ./mvnw -B -ntp package -DskipTests \
 && java -Djarmode=tools -jar target/anden-*.jar extract --layers --launcher --destination /app

FROM eclipse-temurin:21-jre
RUN useradd --system --uid 10001 anden \
 && mkdir -p /app/data && chown anden /app/data
WORKDIR /app
COPY --from=build /app/dependencies/ ./
COPY --from=build /app/spring-boot-loader/ ./
COPY --from=build /app/snapshot-dependencies/ ./
COPY --from=build /app/application/ ./
USER anden
EXPOSE 8080
# The GTFS zip is cached in /app/data/gtfs (anden.gtfs.cache-dir is relative to the working dir).
# The serial collector is the lightest one for a heap this small. The heap starts at 64 MB and
# grows when it needs to (by default it would start at 1/64 of the machine's memory, and fill it),
# and glibc, which keeps a malloc arena per core, is fine with two (D-034).
ENV JAVA_TOOL_OPTIONS="-Xms64m -XX:MaxRAMPercentage=75 -XX:+UseSerialGC" MALLOC_ARENA_MAX=2
# Checked every 2 s while it starts, so whoever waits for it is not held up, and every minute after.
HEALTHCHECK --interval=60s --timeout=3s --start-period=60s --start-interval=2s \
  CMD curl -fsS http://localhost:8080/actuator/health/readiness || exit 1
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
