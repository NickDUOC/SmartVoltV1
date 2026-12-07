FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN mvn -B -ntp package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/target/smartvolt-backend-1.0.0.jar app.jar
COPY iniciar-contenedor.sh .
ENV SMARTVOLT_HOST=0.0.0.0
EXPOSE 8080
ENTRYPOINT ["/bin/sh", "/app/iniciar-contenedor.sh"]
