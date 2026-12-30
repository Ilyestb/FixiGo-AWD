FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
# Cache Maven partage entre les services + 5 tentatives si un telechargement est coupe
RUN --mount=type=cache,target=/root/.m2,sharing=locked for i in 1 2 3 4 5; do mvn -B -Dmaven.test.skip=true -Daether.connector.http.retryHandler.count=5 clean package && exit 0; echo "Tentative $i echouee, nouvel essai..."; sleep 10; done; exit 1

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8089
ENTRYPOINT ["java", "-jar", "app.jar"]
