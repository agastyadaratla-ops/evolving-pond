FROM eclipse-temurin:21-jdk
WORKDIR /app
COPY src src
COPY web web
RUN javac -d out src/pond/*.java
ENV HOST=0.0.0.0
CMD ["java", "-cp", "out", "pond.PondServer"]