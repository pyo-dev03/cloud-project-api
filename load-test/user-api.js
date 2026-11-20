// 사용자 영역 API의 성능을 검증하는 k6 부하 테스트 스크립트입니다. 피크 30 RPS에서 응답 시간 p99를
// 500ms 이하로 유지하는지 확인합니다. 실행 방법과 테스트 조건은 같은 디렉터리의 `PROCEDURE.md`에
// 정리했습니다.
import http from 'k6/http';
import { check, group } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'https://cloud-project.kro.kr';
const LOAD_PROFILE = __ENV.LOAD_PROFILE || 'target';
const TARGET_RPS = Number(__ENV.TARGET_RPS || 30);

// 읽기 API별 요청 비율입니다. 화면설계서의 API 호출 횟수를 기준으로 설정한 가정값입니다.
//
// 사용자 1회 이용을 기준으로 건물 목록(U1)은 1회, 공간 검색(U2)은 조건 변경을 포함해 약 1.5회, 도보
// 경로(U7)는 1회 호출한다고 가정했습니다. 공간 조회(U3)는 새로고침 후 화면을 복구할 때만 호출하는
// 것으로 가정했습니다.
const READ_SHARES = {
  u1_buildings: 0.27,
  u2_space_search: 0.41,
  u3_space: 0.05,
  u7_walk_route: 0.27,
};

// 후기 조회(U4)와 후기 저장(U5)을 각각 1회 실행하는 반복의 분당 횟수입니다.
//
// 인증되지 않은 쓰기 요청은 IP 주소당 분당 60회로 제한되므로, 단일 부하 발생기에서 보내는 후기 저장
// 요청이 제한에 걸리지 않도록 분당 48회로 설정했습니다.
const WRITE_ITERATIONS_PER_MINUTE = 48;
const REQUESTS_PER_WRITE_ITERATION = 2;

const PURPOSES = ['SOLO', 'TEAM', 'CHAT'];
const SEARCH_HOUR = '14:00:00';
const KST_OFFSET_MS = 9 * 60 * 60 * 1000;

const PARAMS = { headers: { 'API-Version': '1' } };

// 성능 판정에 포함할 요청을 구분하는 태그입니다.
//
// 준비 단계에서 공간 식별자를 수집하는 요청은 실제 부하 측정과 무관하므로 태그를 추가하지 않고 판정
// 대상에서 제외합니다.
const MEASURED_TAG = { traffic: 'user-api' };

const PROFILES = {
  warmup: { duration: '3m', thresholds: {} },
  target: {
    duration: '10m',
    // 다음 세 조건을 모두 충족해야 테스트를 통과합니다.
    //
    // - 판정 대상 요청의 p99가 500ms 미만이어야 합니다.
    // - 실패한 요청이 한 건도 없어야 합니다.
    // - 가상 사용자 부족으로 시작하지 못한 반복이 없어야 합니다.
    //
    // 실패율 임계값에 0을 직접 지정하지 않은 이유는 k6 문서에서 같음 비교 연산자를 안내하지 않기
    // 때문입니다. 전체 요청 수가 100만 건 미만이면 실패가 한 건만 발생해도 임계값을 초과합니다.
    thresholds: {
      'http_req_duration{traffic:user-api}': ['p(99)<500'],
      'http_req_failed{traffic:user-api}': ['rate<0.000001'],
      dropped_iterations: ['count<1'],
    },
  },
};

// 일정한 도착률로 요청을 보내는 시나리오를 생성합니다.
//
// 서버 응답이 느려져도 요청 간격이 늘어나지 않는 열린 모델(Open Model)을 사용하므로 설정한 목표
// RPS를 유지할 수 있습니다.
//
// 가상 사용자 수의 상한은 응답 시간이 최대 5초까지 지연되는 상황을 기준으로 설정했습니다.
function constantRate(exec, ratePerMinute, duration) {
  const ratePerSecond = ratePerMinute / 60;
  return {
    executor: 'constant-arrival-rate',
    exec,
    rate: ratePerMinute,
    timeUnit: '1m',
    duration,
    preAllocatedVUs: Math.ceil(ratePerSecond) + 2,
    maxVUs: Math.ceil(ratePerSecond * 5) + 10,
    tags: MEASURED_TAG,
  };
}

function userApiScenarios(duration) {
  const writeRps = (WRITE_ITERATIONS_PER_MINUTE * REQUESTS_PER_WRITE_ITERATION) / 60;
  const readRpm = (TARGET_RPS - writeRps) * 60;
  return {
    u1_buildings: constantRate('buildings', Math.round(readRpm * READ_SHARES.u1_buildings), duration),
    u2_space_search: constantRate('spaceSearch', Math.round(readRpm * READ_SHARES.u2_space_search), duration),
    u3_space: constantRate('space', Math.round(readRpm * READ_SHARES.u3_space), duration),
    u7_walk_route: constantRate('walkRoute', Math.round(readRpm * READ_SHARES.u7_walk_route), duration),
    u4_u5_my_review: constantRate('myReview', WRITE_ITERATIONS_PER_MINUTE, duration),
  };
}

function buildOptions() {
  const profile = PROFILES[LOAD_PROFILE];
  if (!profile) {
    throw new Error(`Unknown LOAD_PROFILE: ${LOAD_PROFILE}`);
  }
  return { scenarios: userApiScenarios(profile.duration), thresholds: profile.thresholds };
}

export const options = {
  ...buildOptions(),
  summaryTrendStats: ['avg', 'min', 'med', 'max', 'p(90)', 'p(95)', 'p(99)'],
};

// 공간 검색에 사용할 시각을 실행 당일 14시(KST)로 고정합니다.
//
// 검색 시각을 지정하지 않으면 서버의 현재 시각을 기준으로 검색합니다. 야간에 테스트를 실행하면 운영
// 시간 조건으로 인해 검색 결과가 0건이 될 수 있어 실제 검색 처리 비용을 측정하기 어렵습니다.
function todayAtSearchHour() {
  const kstDate = new Date(Date.now() + KST_OFFSET_MS).toISOString().slice(0, 10);
  return `${kstDate}T${SEARCH_HOUR}+09:00`;
}

function pick(items) {
  return items[Math.floor(Math.random() * items.length)];
}

function geo(building) {
  return `geo:${building.lat},${building.lng}`;
}

function expectStatus(response, ...statuses) {
  check(response, { [`status is ${statuses.join(' or ')}`]: (r) => statuses.includes(r.status) });
}

// 부하 테스트 시작 전에 건물 목록과 공간 식별자를 한 번 조회합니다.
//
// 각 건물에 대해 세 가지 이용 목적으로 검색해 후보 공간을 수집합니다. 테스트용 공간 데이터가 주입되지
// 않은 경우에는 실행을 중단합니다.
export function setup() {
  const buildings = http.get(`${BASE_URL}/api/buildings`, PARAMS).json('buildings');
  if (!buildings || buildings.length < 2) {
    throw new Error('At least two buildings with public spaces are required. Run seed-spaces.sql first.');
  }
  const searchedAt = todayAtSearchHour();
  const spaceIds = new Set();
  for (const building of buildings) {
    for (const purpose of PURPOSES) {
      const query = `origin=building:${building.id}&purpose=${purpose}&headcount=1`
        + `&searchedAt=${encodeURIComponent(searchedAt)}`;
      const candidates = http.get(`${BASE_URL}/api/spaces/search?${query}`, PARAMS).json('candidates') || [];
      candidates.forEach((candidate) => spaceIds.add(candidate.id));
    }
  }
  if (spaceIds.size === 0) {
    throw new Error('No space candidates found. Run seed-spaces.sql first.');
  }
  return { buildings, searchedAt, spaceIds: [...spaceIds] };
}

export function buildings() {
  expectStatus(http.get(`${BASE_URL}/api/buildings`, PARAMS), 200);
}

export function spaceSearch(data) {
  const query = `origin=building:${pick(data.buildings).id}&purpose=${pick(PURPOSES)}`
    + `&headcount=${1 + Math.floor(Math.random() * 4)}&searchedAt=${encodeURIComponent(data.searchedAt)}`;
  expectStatus(http.get(`${BASE_URL}/api/spaces/search?${query}`, PARAMS), 200);
}

export function space(data) {
  expectStatus(http.get(`${BASE_URL}/api/spaces/${pick(data.spaceIds)}`, PARAMS), 200);
}

export function walkRoute(data) {
  const origin = pick(data.buildings);
  const destination = pick(data.buildings.filter((building) => building.id !== origin.id));
  const query = `origin=${geo(origin)}&destination=${geo(destination)}`;
  expectStatus(http.get(`${BASE_URL}/api/routes/walk?${query}`, PARAMS), 200);
}

// 후기 화면(US-07)의 API 호출 순서에 따라 후기를 조회한 뒤 저장합니다.
//
// 반복마다 쿠키 저장소가 초기화되므로 매번 새로운 세션으로 저장 요청을 보내며, 세션당 요청 제한에
// 걸리지 않습니다.
//
// 두 요청의 결과를 요약에서 개별적으로 확인할 수 있도록 그룹을 분리합니다.
export function myReview(data) {
  const url = `${BASE_URL}/api/spaces/${pick(data.spaceIds)}/my-review`;
  group('u4_my_review', () => {
    expectStatus(http.get(url, PARAMS), 200);
  });
  group('u5_my_review_save', () => {
    const body = JSON.stringify({ rating: 1 + Math.floor(Math.random() * 5) });
    const headers = { ...PARAMS.headers, 'Content-Type': 'application/json' };
    expectStatus(http.put(url, body, { headers }), 200, 201);
  });
}
