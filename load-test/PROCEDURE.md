# 부하 테스트 절차

이 문서는 2026년 11월 15일 단일 서버 환경에서 진행한 부하 테스트 절차를 기록한 문서입니다. 당시 사용한 서버와 `compose.yaml`은 삭제되었으므로(#90) 서버에서 실행하는 명령을 그대로 사용할 수 없습니다. `RESULTS.md`에 기록된 부하 테스트 결과의 측정 조건을 확인할 수 있도록 문서를 유지합니다.

부하 테스트를 다시 진행할 경우 대상 환경에 맞게 절차를 수정하고, `BASE_URL` 환경 변수에 대상 서버의 주소를 지정합니다. 별도로 지정하지 않으면 로컬 서버로 요청을 전송합니다.

이 문서는 응답 시간 목표를 검증하기 위한 부하 테스트 절차를 설명합니다.

목표는 피크 30 RPS에서 응답 시간 p99를 500ms 이하로 유지하는 것입니다.

성능 설정값을 변경한 경우에도 동일한 조건에서 비교할 수 있도록 이 절차에 따라 다시 측정하고, 실행 결과는 `RESULTS.md`에 기록합니다.

---

## 판정 기준

목표 RPS로 10분간 측정한 결과가 다음 세 조건을 모두 충족하면 통과로 판정합니다.

- **응답 시간:** 판정 대상 요청 전체의 p99가 500ms 미만이어야 합니다. 서버 로그가 아닌 k6에서 측정한 응답 시간을 기준으로 합니다. 서버 접근 로그에는 요청 처리 스레드를 기다리는 시간이 포함되지 않아 서버가 포화된 상황에서도 응답 시간이 실제보다 짧게 기록될 수 있기 때문입니다.
- **요청 실패:** 요청 제한 응답(429)을 포함해 실패한 요청이 한 건도 없어야 합니다. 커넥션 획득에 실패한 요청은 빠르게 503 응답을 반환하므로 응답 시간만으로는 서버 포화 여부를 판단하기 어렵습니다.
- **부하 발생:** 가상 사용자 부족으로 시작하지 못한 반복이 없어야 합니다. 이 조건을 충족해야 설정한 목표 RPS만큼 실제로 부하가 발생했다고 판단할 수 있습니다.

API별 p99는 k6 요약의 시나리오별 결과와 그룹별 결과에서 확인하며, 통과 여부가 아닌 원인 분석에만 사용합니다.

## 시험 조건

다음 조건이 변경되면 이전 측정 결과와 직접 비교하기 어려우므로 `RESULTS.md`에 함께 기록합니다.

- 서비스 공개 전 운영 서버에서 측정합니다. 서버는 CPU 크레딧 Unlimited 모드로 실행하며, 측정 결과도 해당 모드를 전제로 합니다.
- 부하 발생기는 개인 PC에서 k6 Docker 이미지로 실행합니다.
- 공개 공간 데이터 100개를 주입한 상태에서 측정합니다.
- 공간 검색 시각은 실행 당일 14시로 고정합니다.
- 카카오 API 키를 비운 상태에서 측정하며, 도보 경로는 직선 경로로 계산합니다.
- API별 요청 비율은 `user-api.js`에 정의한 가정값을 사용합니다.

## 시작 전 확인

관리자에게 테스트가 진행되는 동안 공간 등록과 수정을 중단하도록 안내합니다.

테스트 종료 후 사전에 생성한 덤프로 데이터베이스를 복원하므로 테스트 중 입력한 데이터는 모두 삭제됩니다.

데이터베이스 백업이 실행되는 한국 시각 03시 전후에는 테스트를 진행하지 않습니다. 테스트 데이터가 포함된 상태로 백업되면 해당 덤프가 7일 동안 보관되기 때문입니다.

서버 명령은 Session Manager로 접속한 뒤 `/srv/app` 디렉터리에서 실행합니다.

---

## 1단계: 시험 전 덤프

데이터베이스 컨테이너에서 덤프를 생성하고 서버 디스크에 저장합니다.

테스트 종료 후 데이터베이스 복원에 사용할 파일이므로 복원이 완료될 때까지 삭제하지 않습니다.

```sh
sudo docker compose exec -T db pg_dump --username=cloudproject --dbname=cloudproject \
	--format=custom > /srv/app/before-load-test.dump
```

## 2단계: 복원 리허설

생성한 덤프를 별도 데이터베이스에 복원해 정상적으로 복원되는지 확인합니다.

리허설과 실제 복원은 대상 데이터베이스 이름만 다르고 동일한 명령을 사용하므로, 리허설을 통해 실제 복원에 사용할 명령도 검증할 수 있습니다.

두 데이터베이스의 테이블별 행 수가 일치하는지 확인한 뒤 리허설 데이터베이스를 삭제합니다.

이때 확인한 운영 데이터베이스의 행 수는 7단계에서 복원 결과를 검증할 수 있도록 기록해 둡니다.

```sh
sudo docker compose exec -T db psql --username=cloudproject --dbname=postgres \
	--command="CREATE DATABASE restore_rehearsal TEMPLATE template0"
sudo docker compose exec -T db pg_restore --username=cloudproject --dbname=restore_rehearsal \
	--no-owner --no-privileges --single-transaction < /srv/app/before-load-test.dump
sudo docker compose exec -T db psql --username=cloudproject --dbname=cloudproject < count-rows.sql
sudo docker compose exec -T db psql --username=cloudproject --dbname=restore_rehearsal < count-rows.sql
sudo docker compose exec -T db psql --username=cloudproject --dbname=postgres \
	--command="DROP DATABASE restore_rehearsal"
```

## 3단계: 시험 설정 적용

`compose.load-test.yaml`을 서버의 `/srv/app` 디렉터리에 복사한 뒤 기본 컴포즈 파일과 함께 적용해 애플리케이션을 재실행합니다.

성능 설정값을 변경해 다시 측정할 때는 해당 파일만 수정하고 이 단계를 반복합니다.

```sh
sudo docker compose -f compose.yaml -f compose.load-test.yaml up -d app
```

## 4단계: 공간 데이터 주입

`seed-spaces.sql`을 서버에 복사한 뒤 운영 데이터베이스에서 실행합니다.

주입할 공간 수를 변경하려면 `space_count` 변수를 지정합니다.

```sh
sudo docker compose exec -T db psql --username=cloudproject --dbname=cloudproject \
	--set=space_count=100 < seed-spaces.sql
```

## 5단계: 측정

부하 발생기에서 예열을 먼저 실행한 뒤 목표 RPS로 측정합니다.

예열은 JIT 컴파일과 커넥션 생성을 미리 완료하기 위한 단계이므로 결과를 기록하지 않습니다.

목표 RPS 측정 결과는 `results/` 디렉터리에 저장하고 `RESULTS.md`에 결과를 한 행 추가합니다.

처리 한계를 확인할 때는 `TARGET_RPS`를 높여 동일한 조건으로 반복 측정합니다. 판정 기준을 처음 충족하지 못한 RPS를 현재 설정의 처리 한계로 판단합니다.

```sh
docker run --rm -v "$PWD/load-test:/scripts:ro" -e LOAD_PROFILE=warmup \
	grafana/k6:2.3.0 run --quiet --no-color /scripts/user-api.js
docker run --rm -v "$PWD/load-test:/scripts:ro" -e LOAD_PROFILE=target -e TARGET_RPS=30 \
	grafana/k6:2.3.0 run --quiet --no-color --summary-mode=full /scripts/user-api.js \
	| tee "load-test/results/$(TZ=Asia/Seoul date +%Y%m%d-%H%M)-target.txt"
```

원인 분석이 필요한 경우에는 측정 직후 애플리케이션 접근 로그를 추출합니다. 컨테이너 로그는 파일 크기와 보관 개수가 제한되어 있어 시간이 지나면 삭제될 수 있기 때문입니다.

```sh
sudo docker compose logs --no-log-prefix --since 15m app | grep durationMs > /srv/app/access.log
```

## 6단계: 복원

애플리케이션을 중지한 뒤 운영 데이터베이스를 삭제하고 테스트 전에 생성한 덤프로 복원합니다.

데이터베이스 삭제 명령은 `postgres` 데이터베이스에 접속해 실행합니다. 삭제 대상 데이터베이스에 접속한 상태에서는 해당 데이터베이스를 삭제할 수 없기 때문입니다.

강제 종료 옵션은 사용하지 않습니다. 다른 연결이 남아 있으면 삭제가 실패하므로 애플리케이션이 완전히 중지되지 않은 상황을 확인할 수 있습니다.

```sh
sudo docker compose stop app
sudo docker compose exec -T db psql --username=cloudproject --dbname=postgres \
	--command="DROP DATABASE cloudproject"
sudo docker compose exec -T db psql --username=cloudproject --dbname=postgres \
	--command="CREATE DATABASE cloudproject TEMPLATE template0"
sudo docker compose exec -T db pg_restore --username=cloudproject --dbname=cloudproject \
	--no-owner --no-privileges --single-transaction < /srv/app/before-load-test.dump
```

## 7단계: 원래 설정으로 재배포

현재 이미지 태그를 지정해 배포 워크플로를 다시 실행합니다.

배포 과정에서 환경 파일과 기본 컴포즈 파일을 다시 생성하고 부하 테스트 설정 없이 컨테이너를 실행하므로 기존 운영 설정으로 복원됩니다.

배포가 완료되면 상태 확인 API의 응답을 확인하고, 데이터베이스의 테이블별 행 수를 2단계에서 기록한 값과 비교합니다.

```sh
gh workflow run deploy.yml --ref main -f image_tag=<현재 이미지 태그>
```

```sh
sudo docker compose exec -T db psql --username=cloudproject --dbname=cloudproject < count-rows.sql
```

## 8단계: 정리

서버에 복사한 부하 테스트 설정 파일, 공간 데이터 주입 파일, 데이터베이스 덤프 파일을 삭제합니다.

```sh
sudo rm -f /srv/app/compose.load-test.yaml /srv/app/seed-spaces.sql /srv/app/count-rows.sql \
	/srv/app/before-load-test.dump /srv/app/access.log
```
