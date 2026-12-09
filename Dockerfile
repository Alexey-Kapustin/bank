FROM eclipse-temurin:21-jdk AS source
WORKDIR /src
COPY . .

FROM source AS build-services
RUN set -eu; \
    set --; while read -r service; do set -- "$@" ":$service:installDist"; done < services.txt; \
    ./gradlew --no-daemon "$@"; \
    mkdir -p /app/lib; \
    while read -r service; do \
      cp -r "$service/build/install/$service" "/app/$service"; \
      for jar in "/app/$service/lib/"*.jar; do \
        shared="/app/lib/${jar##*/}"; \
        if [ ! -e "$shared" ]; then mv "$jar" "$shared"; \
        elif cmp -s "$jar" "$shared"; then rm "$jar"; \
        else continue; fi; \
        ln -s "../../lib/${jar##*/}" "$jar"; \
      done; \
    done < services.txt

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
