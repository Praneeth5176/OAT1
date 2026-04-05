# Use Java 26 base image
FROM eclipse-temurin:21-jdk

# Copy your compiled jar into the image
COPY target/demo-0.0.1-SNAPSHOT.jar /app/app.jar

# Set working directory
WORKDIR /app

# Expose the port your service runs on
EXPOSE 8080

# Run the jar
ENTRYPOINT ["java", "-jar", "app.jar"]