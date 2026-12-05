ALTER TABLE analytics.events DROP CONSTRAINT events_name_allowed;

COMMENT ON COLUMN analytics.events.name IS '이벤트 종류입니다. 허용하는 값은 이벤트 수집기(cloud-project-event-collector)의 cmd/server/events.go 목록 한 곳에서 관리하며, 수집기가 저장 전에 검증합니다. 이 테이블에는 수집기만 기록하므로 DB 제약으로 같은 목록을 다시 두지 않습니다.';
