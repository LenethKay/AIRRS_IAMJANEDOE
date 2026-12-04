FROM eclipse-temurin:17-jdk
WORKDIR /app
COPY . .
RUN find src/airrs -name "*.java" > sources.txt && mkdir -p out && javac -d out @sources.txt
CMD ["java", "-cp", "out", "airrs.Main"]