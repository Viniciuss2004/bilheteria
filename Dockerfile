# Build a partir da raiz do repositório: o front-end e a API viram uma imagem só

# Estágio 1: gera os arquivos estáticos do front-end (React + Vite)
FROM node:22-alpine AS front
WORKDIR /front

# Primeiro só os arquivos de dependência: o npm ci fica em cache enquanto eles não mudarem
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci

COPY frontend/ ./
RUN npm run build

# Estágio 2: compila a API com o JDK completo
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# Primeiro só o pom: se o código mudar e as dependências não, o Docker reaproveita esta camada
COPY backend/.mvn .mvn
COPY backend/mvnw backend/pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY backend/src src
# O front-end entra no jar como arquivo estático: a API serve as telas na mesma origem
COPY --from=front /front/dist src/main/resources/static
RUN ./mvnw -B -q package -DskipTests

# Estágio 3: só o JRE e o jar, imagem bem menor
FROM eclipse-temurin:21-jre
WORKDIR /app

# Não roda como root
RUN useradd --system --uid 1001 app
COPY --from=build /app/target/*.jar app.jar
USER app

EXPOSE 8080
# Usa até 75% da memória do container, que no plano gratuito é pequena
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
