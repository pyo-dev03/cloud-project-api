CREATE TABLE buildings (
    id        uuid             PRIMARY KEY,
    name      text             COLLATE "ko-KR-x-icu" NOT NULL,
    lat       double precision NOT NULL,
    lng       double precision NOT NULL,
    floor_min integer          NOT NULL,
    floor_max integer          NOT NULL,
    CONSTRAINT buildings_name_not_empty CHECK (name <> ''),
    CONSTRAINT buildings_lat_range CHECK (lat BETWEEN -90 AND 90),
    CONSTRAINT buildings_lng_range CHECK (lng BETWEEN -180 AND 180),
    CONSTRAINT buildings_floor_min_not_zero CHECK (floor_min <> 0),
    CONSTRAINT buildings_floor_max_not_zero CHECK (floor_max <> 0),
    CONSTRAINT buildings_floor_range CHECK (floor_min <= floor_max)
);

COMMENT ON TABLE buildings IS '경희대학교 국제캠퍼스의 건물 마스터 데이터를 관리합니다. 별도의 관리 화면을 제공하지 않으므로 초기 데이터 마이그레이션으로 등록합니다.';
COMMENT ON COLUMN buildings.name IS '경희대학교 공식 캠퍼스맵의 건물명을 그대로 사용합니다. 기본 콜레이션에서는 가나다순 정렬이 올바르게 적용되지 않아 한국어 콜레이션을 지정합니다.';
COMMENT ON COLUMN buildings.lat IS '건물의 위치 좌표입니다. 직선거리 계산과 도보 경로 조회에 사용합니다.';
COMMENT ON COLUMN buildings.lng IS '건물의 위치 좌표입니다. 직선거리 계산과 도보 경로 조회에 사용합니다.';
COMMENT ON COLUMN buildings.floor_min IS '건물의 최하층을 나타냅니다. 현장 조사 결과를 확보하기 전까지 모든 건물에 지하 1층부터 지상 4층까지의 임시 범위를 적용합니다. 0층은 사용하지 않습니다.';
COMMENT ON COLUMN buildings.floor_max IS '건물의 최상층을 나타냅니다. 현장 조사 결과를 확보하기 전까지 모든 건물에 지하 1층부터 지상 4층까지의 임시 범위를 적용합니다. 0층은 사용하지 않습니다.';

CREATE TABLE spaces (
    id                  uuid         PRIMARY KEY,
    building_id         uuid         NOT NULL REFERENCES buildings (id),
    name                varchar(40)  NOT NULL,
    floor               integer      NOT NULL,
    location_detail     varchar(40)  NOT NULL,
    is_cafe             boolean      NOT NULL,
    talk_allowed        boolean      NOT NULL,
    open_minute_of_day  integer      NOT NULL,
    close_minute_of_day integer      NOT NULL,
    noise_level         text         NOT NULL,
    table_count         integer      NOT NULL,
    max_seats_per_table integer      NOT NULL,
    chargeable_tables   integer      NOT NULL,
    free_wifi           boolean      NOT NULL,
    pros                varchar(40)  NOT NULL,
    cons                varchar(40)  NOT NULL,
    note                varchar(100) NOT NULL,
    is_public           boolean      NOT NULL,
    CONSTRAINT spaces_name_not_empty CHECK (name <> ''),
    CONSTRAINT spaces_floor_not_zero CHECK (floor <> 0),
    CONSTRAINT spaces_location_detail_not_empty CHECK (location_detail <> ''),
    CONSTRAINT spaces_open_minute_range CHECK (open_minute_of_day BETWEEN 0 AND 1440),
    CONSTRAINT spaces_close_minute_range CHECK (close_minute_of_day BETWEEN 0 AND 1440),
    CONSTRAINT spaces_open_minute_step CHECK (open_minute_of_day % 30 = 0),
    CONSTRAINT spaces_close_minute_step CHECK (close_minute_of_day % 30 = 0),
    CONSTRAINT spaces_hours_order CHECK (open_minute_of_day < close_minute_of_day),
    CONSTRAINT spaces_noise_level_allowed CHECK (noise_level IN ('QUIET', 'NORMAL', 'LOUD')),
    CONSTRAINT spaces_table_count_positive CHECK (table_count >= 1),
    CONSTRAINT spaces_max_seats_per_table_positive CHECK (max_seats_per_table >= 1),
    CONSTRAINT spaces_chargeable_tables_range CHECK (chargeable_tables BETWEEN 0 AND table_count),
    CONSTRAINT spaces_pros_not_empty CHECK (pros <> ''),
    CONSTRAINT spaces_cons_not_empty CHECK (cons <> ''),
    CONSTRAINT spaces_note_not_empty CHECK (note <> '')
);

COMMENT ON TABLE spaces IS '개별 공간의 위치, 이용 규칙, 시설 정보, 조사 의견을 하나의 행에 저장합니다. 공간 수정 API는 다섯 개 섹션으로 구분되지만, 저장 구조는 분리하지 않습니다.';
COMMENT ON COLUMN spaces.floor IS '공간이 위치한 층입니다. 0층은 허용하지 않으며, 해당 건물의 층 범위에 포함되는지는 애플리케이션에서 검증합니다.';
COMMENT ON COLUMN spaces.open_minute_of_day IS '자정부터 경과한 시간을 분 단위 정수로 저장합니다. 오전 9시는 540, 자정은 1440으로 표현하며 30분 단위만 허용합니다.
시간 타입은 24:00을 저장하고 조회하는 과정에서 값이 달라질 수 있으므로 분 단위 정수를 사용합니다.';
COMMENT ON COLUMN spaces.close_minute_of_day IS '자정부터 경과한 시간을 분 단위 정수로 저장합니다. 오전 9시는 540, 자정은 1440으로 표현하며 30분 단위만 허용합니다.
시간 타입은 24:00을 저장하고 조회하는 과정에서 값이 달라질 수 있으므로 분 단위 정수를 사용합니다.';
COMMENT ON COLUMN spaces.noise_level IS '현장 조사 당시의 소음 수준을 나타냅니다. QUIET, NORMAL, LOUD 세 값만 허용합니다.';
COMMENT ON COLUMN spaces.max_seats_per_table IS '의자를 붙였을 때 한 테이블에 함께 앉을 수 있는 최대 인원입니다. 공간 검색의 인원 조건 판정과 큰 테이블 우선 정렬에 사용합니다.';
COMMENT ON COLUMN spaces.chargeable_tables IS '충전할 수 있는 테이블의 개수입니다. 전체 테이블 수를 초과할 수 없으며, 사용자 화면에는 개수 대신 비율로 표시합니다.';
COMMENT ON COLUMN spaces.note IS '사용자가 방문 전에 확인해야 할 정보를 저장합니다.';
COMMENT ON COLUMN spaces.is_public IS '사용자 API에서 공간을 노출할지 결정하는 기준입니다. 비공개 공간은 사용자 API의 조회 대상에서 제외하지만 관리자 목록에는 표시합니다.';

CREATE TABLE space_purposes (
    space_id uuid NOT NULL REFERENCES spaces (id),
    purpose  text NOT NULL,
    PRIMARY KEY (space_id, purpose),
    CONSTRAINT space_purposes_purpose_allowed CHECK (purpose IN ('TEAM', 'CHAT', 'SOLO'))
);

COMMENT ON TABLE space_purposes IS '공간에 적합한 이용 목적을 관리합니다. 공간당 최대 3개까지 등록할 수 있으며, 개수 제한은 애플리케이션에서 검증합니다.';

CREATE TABLE photos (
    id         uuid        PRIMARY KEY,
    space_id   uuid        REFERENCES spaces (id),
    role       text,
    sort_order integer,
    object_key text        NOT NULL,
    expires_at timestamptz,
    created_at timestamptz NOT NULL,
    CONSTRAINT photos_object_key_not_empty CHECK (object_key <> ''),
    CONSTRAINT photos_role_allowed CHECK (role IN ('ENTRANCE', 'APPROACH', 'INSIDE', 'EXTRA')),
    CONSTRAINT photos_unattached_has_expiry CHECK (space_id IS NOT NULL OR expires_at IS NOT NULL),
    CONSTRAINT photos_attached_has_role CHECK (space_id IS NULL OR role IS NOT NULL),
    CONSTRAINT photos_extra_order_required CHECK (role <> 'EXTRA' OR sort_order IS NOT NULL)
);

CREATE UNIQUE INDEX photos_required_role_unique ON photos (space_id, role) WHERE role <> 'EXTRA';
CREATE UNIQUE INDEX photos_extra_order_unique ON photos (space_id, sort_order) WHERE role = 'EXTRA';

COMMENT ON TABLE photos IS '업로드한 사진과 공간 연결 상태를 관리합니다. 사진은 공간보다 먼저 생성될 수 있으므로 공간에 연결되지 않은 상태도 허용합니다.';
COMMENT ON COLUMN photos.space_id IS '사진이 연결된 공간을 참조합니다. 사진 업로드 직후에는 공간에 연결되지 않으므로 NULL을 허용합니다.';
COMMENT ON COLUMN photos.role IS '사진을 ENTRANCE, APPROACH, INSIDE, EXTRA로 구분합니다. 필수 사진 세 종류는 공간당 역할별로 최대 1장만 등록할 수 있습니다. 공간에 연결되기 전에는 역할을 지정하지 않을 수 있습니다.';
COMMENT ON COLUMN photos.sort_order IS '추가 사진의 표시 순서를 지정합니다. 필수 사진에는 적용하지 않습니다.';
COMMENT ON COLUMN photos.object_key IS '저장소에 업로드한 객체의 키를 저장합니다. 사용자에게 반환할 공개 URL은 객체 키와 배포 도메인을 조합하여 생성합니다.';
COMMENT ON COLUMN photos.expires_at IS '공간에 연결되지 않은 사진의 삭제 기준 시각입니다. 사진을 공간에 연결하면 NULL로 변경합니다.';

CREATE TABLE reviews (
    id          uuid         PRIMARY KEY,
    space_id    uuid         NOT NULL REFERENCES spaces (id),
    device_id   uuid         NOT NULL,
    review_date date         NOT NULL,
    rating      integer      NOT NULL,
    comment     varchar(200),
    created_at  timestamptz  NOT NULL,
    updated_at  timestamptz  NOT NULL,
    CONSTRAINT reviews_rating_range CHECK (rating BETWEEN 1 AND 5),
    CONSTRAINT reviews_comment_not_empty CHECK (comment <> ''),
    CONSTRAINT reviews_daily_unique UNIQUE (space_id, device_id, review_date)
);

COMMENT ON TABLE reviews IS '사용자가 등록한 별점과 한마디를 저장합니다. 동일 기기에서 같은 공간에 하루 1건만 등록할 수 있습니다.';
COMMENT ON COLUMN reviews.device_id IS '세션 쿠키에 저장하는 기기 식별자입니다. 사용자 계정을 운영하지 않으므로 후기 중복 등록을 방지하는 용도로 사용합니다.';
COMMENT ON COLUMN reviews.review_date IS '한국 표준시(KST)를 기준으로 계산한 날짜입니다. 동일 기기의 하루 1건 등록 제한에 사용합니다.';
COMMENT ON COLUMN reviews.comment IS '사용자에게 공개하는 후기 내용입니다. 입력하지 않은 경우 NULL로 저장하며, 빈 문자열은 허용하지 않습니다.';
COMMENT ON COLUMN reviews.created_at IS '해당 날짜에 후기를 처음 등록한 시각입니다. 같은 날 후기 내용을 수정하더라도 변경하지 않습니다.';

CREATE TABLE reinspection_results (
    id          uuid         PRIMARY KEY,
    space_id    uuid         NOT NULL REFERENCES spaces (id),
    result      varchar(200) NOT NULL,
    resolved_at timestamptz  NOT NULL,
    CONSTRAINT reinspection_results_result_not_empty CHECK (result <> '')
);

COMMENT ON TABLE reinspection_results IS '관리자가 재조사를 처리하면서 사용자에게 공개한 확인 결과를 저장합니다.';
COMMENT ON COLUMN reinspection_results.result IS '관리자가 재조사를 처리한 후 사용자에게 공개하는 내용을 저장합니다.';
COMMENT ON COLUMN reinspection_results.resolved_at IS '관리자가 재조사를 처리한 시각입니다. 동일한 트랜잭션에서 생성하는 작업 이력에도 같은 시각을 기록하여 처리 내역과 작업자를 대조할 수 있도록 합니다.';

CREATE TABLE reinspection_requests (
    id         uuid         PRIMARY KEY,
    space_id   uuid         NOT NULL REFERENCES spaces (id),
    device_id  uuid         NOT NULL,
    detail     varchar(300),
    result_id  uuid         REFERENCES reinspection_results (id),
    created_at timestamptz  NOT NULL,
    updated_at timestamptz  NOT NULL,
    CONSTRAINT reinspection_requests_detail_not_empty CHECK (detail <> '')
);

CREATE UNIQUE INDEX reinspection_requests_pending_unique
    ON reinspection_requests (space_id, device_id) WHERE result_id IS NULL;

COMMENT ON TABLE reinspection_requests IS '사용자가 등록한 재조사 요청을 관리합니다. 동일 기기에서 같은 공간에 처리되지 않은 요청은 1건만 등록할 수 있습니다.';
COMMENT ON COLUMN reinspection_requests.device_id IS '후기 테이블과 동일한 세션 쿠키의 기기 식별자를 사용합니다.';
COMMENT ON COLUMN reinspection_requests.detail IS '사용자가 작성한 재조사 요청 설명입니다. 입력하지 않은 경우 NULL로 저장합니다.';
COMMENT ON COLUMN reinspection_requests.result_id IS '재조사 요청의 처리 결과를 참조합니다. NULL이면 아직 처리되지 않은 요청으로 판단합니다.';
COMMENT ON COLUMN reinspection_requests.created_at IS '재조사 요청을 처음 접수한 시각입니다. 동일 기기가 요청을 다시 제출하여 기존 내용을 교체하더라도 최초 접수 시각은 유지합니다.';

CREATE TABLE reinspection_request_categories (
    request_id uuid NOT NULL REFERENCES reinspection_requests (id),
    category   text NOT NULL,
    PRIMARY KEY (request_id, category),
    CONSTRAINT reinspection_request_categories_category_allowed CHECK (
        category IN ('TIME_MOOD', 'TABLE_FACILITY', 'LOCATION_PHOTO', 'ENTRY_FOOD', 'CLOSED_MOVED', 'ETC')
    )
);

COMMENT ON TABLE reinspection_request_categories IS '하나의 재조사 요청에 포함된 확인 대상 항목을 저장합니다.';
COMMENT ON COLUMN reinspection_request_categories.category IS '사용자가 선택한 재조사 대상입니다. TIME_MOOD, TABLE_FACILITY, LOCATION_PHOTO, ENTRY_FOOD, CLOSED_MOVED, ETC 중 하나만 허용합니다.';

CREATE TABLE space_activities (
    id          uuid        PRIMARY KEY,
    space_id    uuid        NOT NULL REFERENCES spaces (id),
    type        text        NOT NULL,
    section     text,
    admin_email text        NOT NULL,
    admin_name  text        NOT NULL,
    occurred_at timestamptz NOT NULL,
    CONSTRAINT space_activities_type_allowed CHECK (
        type IN ('FIRST_SURVEY', 'SECTION_UPDATE', 'REINSPECTION_RESOLVE', 'VISIBILITY_CHANGE')
    ),
    CONSTRAINT space_activities_section_allowed CHECK (
        section IN ('LOCATION', 'PHOTOS', 'RULES', 'FACILITIES', 'IMPRESSIONS')
    ),
    CONSTRAINT space_activities_section_shape CHECK (
        (type = 'SECTION_UPDATE' AND section IS NOT NULL)
        OR (type <> 'SECTION_UPDATE' AND section IS NULL)
    ),
    CONSTRAINT space_activities_admin_email_not_empty CHECK (admin_email <> ''),
    CONSTRAINT space_activities_admin_name_not_empty CHECK (admin_name <> '')
);

COMMENT ON TABLE space_activities IS '공간에 발생한 주요 작업을 기록합니다. 화면에 표시하는 최초 조사 시각과 최근 수정 시각은 별도 컬럼으로 저장하지 않고 작업 이력에서 조회합니다.';
COMMENT ON COLUMN space_activities.type IS '작업을 FIRST_SURVEY, SECTION_UPDATE, REINSPECTION_RESOLVE, VISIBILITY_CHANGE 네 가지로 구분합니다.';
COMMENT ON COLUMN space_activities.section IS 'SECTION_UPDATE 작업에서 변경한 섹션을 나타냅니다. LOCATION, PHOTOS, RULES, FACILITIES, IMPRESSIONS 다섯 값만 허용하며, 다른 작업 종류에서는 NULL로 저장합니다.';
COMMENT ON COLUMN space_activities.admin_email IS '작업을 수행한 관리자의 이메일을 기록합니다. 관리자가 허용 목록에서 제외되더라도 당시 작업자를 확인할 수 있도록 이름을 함께 저장합니다.';
COMMENT ON COLUMN space_activities.admin_name IS '작업을 수행한 관리자의 이름을 기록합니다. 관리자가 허용 목록에서 제외되더라도 당시 작업자를 확인할 수 있도록 이름을 함께 저장합니다.';
COMMENT ON COLUMN space_activities.occurred_at IS '작업이 발생한 시각입니다. 최초 조사 시각은 FIRST_SURVEY 작업에서 조회합니다. 최근 수정 시각은 VISIBILITY_CHANGE를 제외한 작업 중 가장 최근 기록을 기준으로 계산합니다.';
