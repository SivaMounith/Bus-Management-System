# Use lightweight OpenJDK 21 base image
FROM eclipse-temurin:21-jdk-alpine

# Set working directory
WORKDIR /app

# Copy JAR and Java source files
COPY mysql-connector-j-9.2.0.jar .
COPY BusWebServer.java .
COPY public/ public/
COPY schema.sql .

# Compile Java source code
RUN javac -cp ".:mysql-connector-j-9.2.0.jar" BusWebServer.java

# Expose default port
EXPOSE 8080

# Run the web server
CMD ["java", "-cp", ".:mysql-connector-j-9.2.0.jar", "BusWebServer"]
