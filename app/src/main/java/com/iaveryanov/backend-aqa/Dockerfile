FROM gradle:8.7.0-jdk17 AS build
WORKDIR /app
COPY . .
RUN gradle installDist --no-daemon

FROM eclipse-temurin:17-jre
WORKDIR /app
ENV PORT=8080
COPY --from=build /app/build/install/backend-aqa-learning /app/backend-aqa-learning
EXPOSE 8080
CMD ["/app/backend-aqa-learning/bin/backend-aqa-learning"]
