# ---- build -------------------------------------------------------------------
FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /src

# Resolve dependencies first so they are cached independently of source changes.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN ./mvnw -B -q dependency:go-offline

COPY src/ src/
RUN ./mvnw -B -q package -DskipTests \
    && cp target/reports-*.jar /src/app.jar \
    && java -Djarmode=tools -jar /src/app.jar extract --layers --launcher --destination /src/extracted

# ---- runtime -----------------------------------------------------------------
FROM eclipse-temurin:25-jre-alpine
# Pull OS security fixes released after the base image was built (Trivy gate in CI).
RUN apk upgrade --no-cache
WORKDIR /app

RUN addgroup -S -g 10001 reports && adduser -S -u 10001 -G reports -H reports

COPY --from=build --chown=reports:reports /src/extracted/dependencies/ ./
COPY --from=build --chown=reports:reports /src/extracted/spring-boot-loader/ ./
COPY --from=build --chown=reports:reports /src/extracted/snapshot-dependencies/ ./
COPY --from=build --chown=reports:reports /src/extracted/application/ ./

COPY docker-entrypoint.sh /usr/local/bin/docker-entrypoint.sh
RUN chmod 0755 /usr/local/bin/docker-entrypoint.sh

USER 10001:10001
EXPOSE 8080

ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"

# busybox wget ships with the alpine base image.
HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
    CMD wget -q -O /dev/null http://127.0.0.1:8080/actuator/health || exit 1

ENTRYPOINT ["docker-entrypoint.sh"]
CMD ["java", "org.springframework.boot.loader.launch.JarLauncher"]
