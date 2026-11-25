# API 실행용 이미지입니다. 이미지를 빌드하기 전에 JAR 파일을 생성해야 합니다.
FROM eclipse-temurin:21.0.13_9-jre-noble

RUN useradd --system --create-home --shell /usr/sbin/nologin app
WORKDIR /app
# RDS 연결 시 서버 인증서를 검증하는 데 사용하는 서울 리전(`ap-northeast-2`)의 CA 인증서 번들입니다.
# 운영 DB 연결 URL의 `sslrootcert`에서 이 파일의 경로를 참조하므로 파일명을 변경하지 않습니다.
#
# 인증서 번들은 `https://truststore.pki.rds.amazonaws.com/ap-northeast-2/ap-northeast-2-bundle.pem`에서
# 다운로드한 파일을 수정하지 않고 그대로 사용합니다. 인증서 번들을 갱신할 때도 동일한 URL에서 다운로드한
# 파일로 교체합니다.
#
# 애플리케이션을 실행하는 사용자가 인증서 번들을 임의로 변경할 수 없도록 파일 소유자를 `root`로 유지합니다.
COPY docker/app/rds-ca-bundle.pem /app/rds-ca-bundle.pem
COPY --chown=app:app build/libs/*-SNAPSHOT.jar /app/app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
