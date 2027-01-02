FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B clean package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
ENV SPRING_DATASOURCE_URL=jdbc:mysql://devops-db:3306/user_service
ENV PATIENT_SERVICE_URL=http://devops-patient:8082
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]

