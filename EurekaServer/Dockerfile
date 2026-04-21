FROM eclipse-temurin:17-jdk-alpine AS build
WORKDIR /app
RUN apk add --no-cache maven
COPY pom.xml .
RUN mvn dependency:go-offline -q
COPY src ./src
RUN mvn package -DskipTests -q

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8761 5005

# -agentlib:jdwp  : enables the Java Debug Wire Protocol agent
# transport=dt_socket : use a plain TCP socket (IntelliJ connects to this)
# server=y        : the JVM listens; IntelliJ is the client that connects to it
# suspend=n       : don't pause on startup — start the app immediately
# address=*:5005  : listen on ALL interfaces inside the container on port 5005
#                   (* is required in Java 9+ otherwise it only binds to loopback)
ENTRYPOINT ["java", \
  "-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005", \
  "-jar", "app.jar"]
