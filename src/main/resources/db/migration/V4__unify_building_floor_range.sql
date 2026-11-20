UPDATE buildings SET floor_min = -3, floor_max = 15;

COMMENT ON COLUMN buildings.floor_min IS '건물의 최하층을 나타냅니다. 건물별 실제 층 범위 대신 모든 건물에 지하 3층부터 지상 15층까지의 공통 범위를 적용하며, 0층은 사용하지 않습니다.';
COMMENT ON COLUMN buildings.floor_max IS '건물의 최상층을 나타냅니다. 건물별 실제 층 범위 대신 모든 건물에 지하 3층부터 지상 15층까지의 공통 범위를 적용하며, 0층은 사용하지 않습니다.';
