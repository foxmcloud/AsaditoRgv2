FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY gradle gradle
COPY gradlew build.gradle settings.gradle ./
COPY src src
RUN sh gradlew --no-daemon --max-workers=2 bootJar

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/build/libs/*.jar app.jar
USER 10001
ENTRYPOINT ["java","-Xmx256m","-XX:ActiveProcessorCount=2","-Duser.timezone=America/Argentina/Ushuaia","-jar","app.jar"]
