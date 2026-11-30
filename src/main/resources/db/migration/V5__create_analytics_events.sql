CREATE SCHEMA analytics;

CREATE TABLE analytics.events (
    id           uuid        PRIMARY KEY,
    session_id   uuid        NOT NULL,
    page_load_id uuid        NOT NULL,
    seq          integer     NOT NULL,
    name         text        NOT NULL,
    route        text        NOT NULL,
    properties   jsonb       NOT NULL,
    occurred_at  timestamptz NOT NULL,
    received_at  timestamptz NOT NULL,
    CONSTRAINT events_seq_not_negative CHECK (seq >= 0),
    CONSTRAINT events_name_allowed CHECK (name IN (
        'page_view',
        'search_started',
        'search_step_viewed',
        'location_requested',
        'search_completed',
        'no_result_alternative_adopted',
        'candidate_viewed',
        'directions_started',
        'directions_stage_changed',
        'directions_heartbeat',
        'review_submitted',
        'reinspection_submitted'
    )),
    CONSTRAINT events_route_not_empty CHECK (route <> ''),
    CONSTRAINT events_properties_object CHECK (jsonb_typeof(properties) = 'object')
);

COMMENT ON TABLE analytics.events IS '사용자 화면에서 발생한 이벤트를 한 행씩 저장합니다. 화면 전환과 화면 안의 동작을 같은 테이블에 기록하고, 퍼널과 화면 간 전환은 조회 시점에 계산합니다. 이벤트 수집기만 기록하며 API 서버는 이 테이블을 사용하지 않습니다.';
COMMENT ON COLUMN analytics.events.id IS '프론트엔드가 이벤트마다 생성하는 UUID v7입니다. 전송에 실패한 묶음을 다시 보낼 때 같은 이벤트가 중복 저장되지 않도록 기본키로 사용합니다.';
COMMENT ON COLUMN analytics.events.session_id IS '이벤트 수집기가 발급하는 khu_aid 쿠키 값입니다. 마지막 이벤트로부터 30분 동안 유지되는 이용 흐름 단위의 식별자이며, 개인이나 기기를 식별하지 않습니다. API 서버의 khu_sid와 연결하지 않습니다.';
COMMENT ON COLUMN analytics.events.page_load_id IS '프론트엔드가 페이지를 불러올 때마다 새로 생성하는 식별자입니다. 새로고침하거나 탭을 여러 개 열면 같은 세션 안에서도 값이 달라집니다.';
COMMENT ON COLUMN analytics.events.seq IS '같은 page_load_id 안에서 0부터 1씩 증가하는 순번입니다. 클라이언트 시각이 같거나 어긋나도 이벤트 순서를 판정할 수 있도록 저장합니다.';
COMMENT ON COLUMN analytics.events.name IS '이벤트 종류입니다. page_view, search_started, search_step_viewed, location_requested, search_completed, no_result_alternative_adopted, candidate_viewed, directions_started, directions_stage_changed, directions_heartbeat, review_submitted, reinspection_submitted 값만 허용합니다.';
COMMENT ON COLUMN analytics.events.route IS '이벤트가 발생한 화면의 경로 템플릿입니다. /spaces/:spaceId처럼 경로 변수를 채우지 않은 값을 저장하며, 경로 변수와 쿼리 값이 필요하면 properties에 기록합니다.';
COMMENT ON COLUMN analytics.events.properties IS '이벤트 종류별 속성을 담은 JSON 객체입니다. 후기 본문이나 정보 수정 요청 상세처럼 사용자가 직접 입력한 문장은 저장하지 않고 입력 여부만 기록합니다.';
COMMENT ON COLUMN analytics.events.occurred_at IS '프론트엔드에서 이벤트가 발생한 시각입니다. 사용자 기기의 시계를 따르므로 단계 사이의 소요 시간 계산에 사용하고, 이벤트 순서는 seq로 판정합니다.';
