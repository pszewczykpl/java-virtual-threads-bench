FROM eclipse-temurin:21-jdk-alpine AS build

WORKDIR /src
COPY src ./src
RUN mkdir -p /out && javac --release 21 -d /out $(find src/main/java -name '*.java')

FROM eclipse-temurin:21-jre-alpine

WORKDIR /app
COPY --from=build /out /app/classes

ENTRYPOINT ["java", "-cp", "/app/classes", "dev.pszewczyk.vthreads.Main"]
CMD ["--mode", "io", "--tasks", "200", "--delay-ms", "25", "--pool-size", "16", "--format", "markdown"]
