FROM eclipse-temurin:21-jdk AS source
WORKDIR /src
COPY . .

FROM source AS build-services
RUN ./gradlew --no-daemon :accounts:installDist jar
RUN mkdir -p /app/lib && cp accounts/build/install/accounts/lib/*.jar /app/lib/ \
    && rm /app/lib/accounts-*.jar \
    && for service in users accounts payments cards loans deposits notifications analytics auth; do \
         mkdir -p "/app/$service"; cp "$service"/build/libs/*.jar "/app/$service/"; \
       done

FROM source AS build-gateway
RUN ./gradlew --no-daemon :api-gateway:installDist

FROM eclipse-temurin:21-jre AS gateway
WORKDIR /app
COPY --from=build-gateway /src/api-gateway/build/install/api-gateway/ ./
USER 10001
ENTRYPOINT ["/app/bin/api-gateway"]

FROM eclipse-temurin:21-jre AS services
WORKDIR /app
COPY --from=build-services /app/ /app/
COPY infra/start.sh /app/start.sh
USER 10001
ENTRYPOINT ["sh","/app/start.sh"]
