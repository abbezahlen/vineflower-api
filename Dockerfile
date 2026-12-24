FROM eclipse-temurin:21-jdk-alpine

WORKDIR /app

RUN apk add --no-cache curl \
  && curl -fsSL -o /app/vineflower.jar \
     "https://github.com/Vineflower/vineflower/releases/download/1.12.0/vineflower-1.12.0.jar"

COPY Server.java /app/Server.java
RUN javac --release 21 /app/Server.java

ENV PORT=8080
EXPOSE 8080

CMD ["java", "-Xmx384m", "-cp", "/app:/app/vineflower.jar", "Server"]
