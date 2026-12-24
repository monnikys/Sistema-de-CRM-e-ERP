# Backend: compila com o JDK e executa só com o JRE, em um usuário sem privilégios.
FROM eclipse-temurin:25-jdk-noble AS compilacao
WORKDIR /codigo
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw -B -q dependency:go-offline
COPY src src
# Os testes são executados pela esteira de integração, antes desta etapa.
RUN ./mvnw -B -q package -DskipTests \
    && java -Djarmode=tools -jar target/backend-*.jar extract --layers --launcher --destination extraido

FROM eclipse-temurin:25-jre-noble
WORKDIR /aplicacao
# Aplica as correções de segurança publicadas depois da imagem-base.
RUN apt-get update && apt-get upgrade -y && rm -rf /var/lib/apt/lists/*
RUN useradd --system --uid 10001 --no-create-home aplicacao
# Da camada que menos muda para a que mais muda, para reaproveitar o cache.
COPY --from=compilacao /codigo/extraido/dependencies/ ./
COPY --from=compilacao /codigo/extraido/spring-boot-loader/ ./
COPY --from=compilacao /codigo/extraido/snapshot-dependencies/ ./
COPY --from=compilacao /codigo/extraido/application/ ./
USER 10001
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-XX:+ExitOnOutOfMemoryError", "org.springframework.boot.loader.launch.JarLauncher"]
