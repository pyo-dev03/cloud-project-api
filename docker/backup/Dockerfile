# DB 덤프 생성과 S3 업로드를 처리하는 이미지입니다. `pg_dump` 버전을 서버와 일치시키기 위해
# `db` 서비스와 동일한 베이스 이미지를 사용합니다.
FROM postgres:18.6

# AWS CLI는 공식 이미지에서 복사합니다.
COPY --from=amazon/aws-cli:2.39.2 /usr/local/aws-cli /usr/local/aws-cli
RUN ln -s /usr/local/aws-cli/v2/current/bin/aws /usr/local/bin/aws

COPY backup.sh /usr/local/bin/backup.sh
RUN chmod +x /usr/local/bin/backup.sh

ENTRYPOINT ["/usr/local/bin/backup.sh"]
