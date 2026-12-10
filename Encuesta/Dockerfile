# Etapa 1: compilar
FROM gradle:8-jdk17 AS build
WORKDIR /app
COPY . .
RUN gradle installDist --no-daemon -x test

# Etapa 2: correr (imagen liviana, solo JRE)
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/build/install/encuestas ./encuestas
ENV ENV=prod
CMD ["./encuestas/bin/encuestas"]
