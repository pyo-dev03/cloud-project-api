-- 부하 테스트에 사용할 공개 공간 데이터를 주입합니다.
--
-- 운영 데이터베이스에 직접 데이터를 추가하므로 테스트 종료 후 반드시 사전에 생성한 덤프로 복원해야 합니다.
--
-- 사진 데이터는 실제 파일과 연결되지 않습니다. 부하 테스트에서는 응답 JSON만 확인하며 사진 URL로 별도의
-- 요청을 보내지 않기 때문입니다.

\set ON_ERROR_STOP on

-- 주입할 공간 데이터의 개수입니다.
--
-- 기본값인 100개는 서비스 공개 시점에 건물당 공간 수가 10개를 넘기 어려울 것이라는 예상에 따라
-- 설정했습니다.
--
-- 다른 규모로 테스트하려면 `psql` 실행 시 `space_count` 변수를 지정합니다.
\if :{?space_count}
\else
\set space_count 100
\endif

BEGIN;

CREATE TEMPORARY TABLE seeded_spaces ON COMMIT DROP AS
SELECT uuidv7() AS id, n
FROM generate_series(1, :space_count) AS n;

-- 공간 데이터를 11개 건물에 고르게 분배합니다.
--
-- 공간 10개 중 1개는 18시부터 22시까지만 운영하도록 설정하고, 나머지는 14시를 포함하도록 운영 시간을
-- 설정합니다. 검색 시각을 14시로 고정했을 때 운영 시간 조건에 따라 일부 공간이 실제로 제외되는지 확인하기
-- 위한 구성입니다.
--
-- 소음 수준, 탁자 수, 충전 가능한 탁자 수, 무료 와이파이 제공 여부도 번갈아 설정해 검색 조건에 따라
-- 결과가 달라지도록 합니다.
INSERT INTO spaces (id, building_id, name, floor, location_detail, is_cafe, talk_allowed, open_minute_of_day,
    close_minute_of_day, noise_level, table_count, max_seats_per_table, chargeable_tables, free_wifi, pros, cons,
    note, is_public)
SELECT s.id,
       b.id,
       'load-test-space-' || lpad(s.n::text, 3, '0'),
       1,
       'load-test',
       s.n % 5 = 0,
       s.n % 2 = 0,
       CASE WHEN s.n % 10 = 0 THEN 1080 ELSE 480 + (s.n % 3) * 60 END,
       CASE WHEN s.n % 10 = 0 THEN 1320 ELSE 1080 + (s.n % 3) * 180 END,
       (ARRAY['QUIET', 'NORMAL', 'LOUD'])[s.n % 3 + 1],
       2 + s.n % 9,
       2 + s.n % 5,
       (2 + s.n % 9) / 2,
       s.n % 4 <> 0,
       'load-test',
       'load-test',
       'load-test',
       true
FROM seeded_spaces s
JOIN (SELECT id, row_number() OVER (ORDER BY id) - 1 AS position, count(*) OVER () AS total
      FROM buildings) b ON b.position = s.n % b.total;

-- 이용 목적을 개인 학습, 팀 학습, 팀 학습과 대화, 세 가지 목적 전체의 네 가지 조합으로 번갈아
-- 설정합니다.
--
-- 각 이용 목적으로 검색했을 때 후보 공간이 조회되도록 하기 위한 구성입니다.
INSERT INTO space_purposes (space_id, purpose)
SELECT s.id, p.purpose
FROM seeded_spaces s
CROSS JOIN LATERAL unnest(CASE s.n % 4
    WHEN 0 THEN ARRAY['SOLO']
    WHEN 1 THEN ARRAY['TEAM']
    WHEN 2 THEN ARRAY['TEAM', 'CHAT']
    ELSE ARRAY['SOLO', 'TEAM', 'CHAT']
END) AS p(purpose);

-- 공간마다 필수 사진 역할 세 가지에 해당하는 사진을 각각 하나씩 연결합니다.
--
-- 객체 키는 운영 환경의 규칙과 동일하게 사진 식별자를 사용해 생성합니다.
INSERT INTO photos (id, space_id, role, object_key, created_at)
SELECT p.id, p.space_id, p.role, 'photos/' || p.id || '.webp', now()
FROM (SELECT uuidv7() AS id, s.id AS space_id, r.role
      FROM seeded_spaces s
      CROSS JOIN unnest(ARRAY['ENTRANCE', 'APPROACH', 'INSIDE']) AS r(role)) p;

-- 공간 등록 API에서 생성하는 최초 조사 이력을 하루 전 시각으로 추가합니다.
--
-- 공간 정보 조회 시 작업 이력을 기준으로 최근 수정 시각을 계산하기 때문입니다.
INSERT INTO space_activities (id, space_id, type, admin_email, admin_name, occurred_at)
SELECT uuidv7(), s.id, 'FIRST_SURVEY', 'load-test@example.com', 'Load Test', now() - interval '1 day'
FROM seeded_spaces s;

COMMIT;
