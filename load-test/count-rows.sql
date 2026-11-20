-- 데이터베이스 복원 결과를 검증하기 위해 테이블별 행 수를 조회합니다.
--
-- 테스트 전 운영 데이터베이스, 복원 리허설 데이터베이스, 복원 후 운영 데이터베이스에서 동일한 쿼리를 실행해
-- 결과를 비교합니다.
SELECT 'buildings' AS table_name, count(*) AS row_count FROM buildings
UNION ALL SELECT 'spaces', count(*) FROM spaces
UNION ALL SELECT 'space_purposes', count(*) FROM space_purposes
UNION ALL SELECT 'photos', count(*) FROM photos
UNION ALL SELECT 'reviews', count(*) FROM reviews
UNION ALL SELECT 'reinspection_results', count(*) FROM reinspection_results
UNION ALL SELECT 'reinspection_requests', count(*) FROM reinspection_requests
UNION ALL SELECT 'reinspection_request_categories', count(*) FROM reinspection_request_categories
UNION ALL SELECT 'space_activities', count(*) FROM space_activities
UNION ALL SELECT 'flyway_schema_history', count(*) FROM flyway_schema_history;
