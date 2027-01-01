FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --chmod=0444 target/healthcare-system-*.jar app.jar
USER 10001
ENTRYPOINT ["java","-jar","app.jar"]
