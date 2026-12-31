# Estágio 1: compila com o JDK completo
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# Primeiro só o pom: se o código mudar e as dependências não, o Docker reaproveita esta camada
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY src src
RUN ./mvnw -B -q package -DskipTests

# Estágio 2: só o JRE e o jar, imagem bem menor
FROM eclipse-temurin:21-jre
WORKDIR /app

# Não roda como root
RUN useradd --system --uid 1001 app
COPY --from=build /app/target/*.jar app.jar
USER app

EXPOSE 8080
# Usa até 75% da memória do container, que no plano gratuito é pequena
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
