# syntax=docker/dockerfile:1.7
# Un seul Dockerfile pour tous les services Java : docker build --build-arg SERVICE=order-service
FROM maven:3.10.2-eclipse-temurin-27 AS build
ARG SERVICE
WORKDIR /workspace
COPY . .
# Depot Maven garde entre les builds. "locked" : deux builds simultanes ne l'abiment pas.
RUN --mount=type=cache,target=/root/.m2,sharing=locked \
    mvn -B -q -pl services/${SERVICE} -am package -DskipTests
RUN java -Djarmode=tools -jar services/${SERVICE}/target/${SERVICE}.jar \
    extract --layers --launcher --destination /extracted

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /extracted/dependencies/ ./
COPY --from=build /extracted/spring-boot-loader/ ./
COPY --from=build /extracted/snapshot-dependencies/ ./
COPY --from=build /extracted/application/ ./
# Jamais root
USER 10001
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70"
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
