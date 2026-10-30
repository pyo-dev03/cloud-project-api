# API 실행용 이미지입니다. 이미지를 빌드하기 전에 JAR 파일을 생성해야 합니다.
FROM eclipse-temurin:21.0.13_9-jre-noble

RUN useradd --system --create-home --shell /usr/sbin/nologin app
WORKDIR /app
COPY --chown=app:app build/libs/*-SNAPSHOT.jar /app/app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
