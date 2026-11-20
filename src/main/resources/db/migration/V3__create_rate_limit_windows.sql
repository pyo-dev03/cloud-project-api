CREATE TABLE rate_limit_windows (
    id         uuid        PRIMARY KEY,
    limit_key  text        NOT NULL,
    attempts   integer     NOT NULL,
    expires_at timestamptz NOT NULL,
    CONSTRAINT rate_limit_windows_limit_key_unique UNIQUE (limit_key),
    CONSTRAINT rate_limit_windows_limit_key_not_empty CHECK (limit_key <> ''),
    CONSTRAINT rate_limit_windows_attempts_positive CHECK (attempts >= 1)
);

COMMENT ON TABLE rate_limit_windows IS '요청 횟수 제한 키별로 현재 시간 창의 요청 횟수와 만료 시각을 저장합니다. 여러 애플리케이션 인스턴스가 동일한 기록을 공유하므로 인스턴스 수와 관계없이 같은 요청 제한값이 적용됩니다.';
COMMENT ON COLUMN rate_limit_windows.limit_key IS '제한 대상과 기준을 구분하는 키입니다. 관리자 로그인은 IP 주소를 사용하고, 인증 없이 호출하는 쓰기 요청은 세션과 IP 주소를 각각 키에 포함합니다.';
COMMENT ON COLUMN rate_limit_windows.attempts IS '현재 시간 창에 기록된 요청 횟수입니다. 허용 횟수를 초과한 요청도 포함합니다.';
COMMENT ON COLUMN rate_limit_windows.expires_at IS '현재 시간 창의 만료 시각입니다. 시간 창은 키의 첫 요청 시각부터 시작하며, 만료 이후 들어온 요청은 새 시간 창에서 집계합니다. 만료된 기록은 정리 작업에서 삭제합니다.';
