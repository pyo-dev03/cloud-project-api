package com.cloudprojecteam.cloud_project_api;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 사용자 API 테스트에 필요한 공간 데이터를 데이터베이스에 직접 등록합니다.
 *
 * <p>공간 등록 API를 거치면 사진 업로드와 관리자 세션까지 준비해야 하므로, 조회 조건을 검증하는 테스트에서는 필요한
 * 행만 직접 저장합니다. 각 테스트는 시작 전에 공간 관련 데이터를 비워 다른 테스트의 데이터에 영향을 받지 않도록
 * 합니다.
 */
final class SpaceTestData {

	static final UUID ENGINEERING = UUID.fromString("01930000-0000-7000-8000-000000000001");

	static final UUID SPORTS = UUID.fromString("01930000-0000-7000-8000-000000000002");

	static final UUID FOREIGN_LANGUAGE = UUID.fromString("01930000-0000-7000-8000-000000000003");

	private final JdbcTemplate jdbcTemplate;

	SpaceTestData(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	void clear() {
		this.jdbcTemplate.execute("""
				truncate space_activities, reinspection_request_categories, reinspection_requests,
					reinspection_results, reviews, photos, space_purposes, spaces
				""");
	}

	UUID insert(NewSpace space) {
		UUID id = UUID.randomUUID();
		this.jdbcTemplate.update("""
				insert into spaces (id, building_id, name, floor, location_detail, is_cafe, talk_allowed,
					open_minute_of_day, close_minute_of_day, noise_level, table_count, max_seats_per_table,
					chargeable_tables, free_wifi, pros, cons, note, is_public)
				values (?, ?, ?, 1, '입구 옆', ?, ?, ?, ?, ?, ?, ?, ?, ?, '장점', '단점', '비고', ?)
				""", id, space.buildingId, space.name, space.cafe, space.talkAllowed, space.openMinute,
				space.closeMinute, space.noiseLevel, space.tableCount, space.maxSeatsPerTable,
				space.chargeableTables, space.freeWifi, space.isPublic);
		for (String purpose : space.purposes) {
			this.jdbcTemplate.update("insert into space_purposes (space_id, purpose) values (?, ?)", id, purpose);
		}
		for (String role : List.of("ENTRANCE", "APPROACH", "INSIDE")) {
			this.jdbcTemplate.update("""
					insert into photos (id, space_id, role, object_key, created_at)
					values (?, ?, ?, ?, now())
					""", UUID.randomUUID(), id, role, "photos/" + UUID.randomUUID() + ".webp");
		}
		this.jdbcTemplate.update("""
				insert into space_activities (id, space_id, type, admin_email, admin_name, occurred_at)
				values (?, ?, 'FIRST_SURVEY', 'test-admin@example.com', 'Test Admin', ?)
				""", UUID.randomUUID(), id, OffsetDateTime.now().minusDays(1));
		return id;
	}

	UUID photoId(UUID spaceId, String role) {
		return this.jdbcTemplate.queryForObject("select id from photos where space_id = ? and role = ?", UUID.class,
				spaceId, role);
	}

	UUID insertUnattachedPhoto() {
		UUID id = UUID.randomUUID();
		this.jdbcTemplate.update("""
				insert into photos (id, object_key, expires_at, created_at)
				values (?, ?, now() + interval '1 day', now())
				""", id, "photos/" + id + ".webp");
		return id;
	}

	void insertReview(UUID spaceId, int rating, String comment, OffsetDateTime createdAt) {
		this.jdbcTemplate.update("""
				insert into reviews (id, space_id, device_id, review_date, rating, comment, created_at, updated_at)
				values (?, ?, ?, ?, ?, ?, ?, ?)
				""", UUID.randomUUID(), spaceId, UUID.randomUUID(), createdAt.toLocalDate(), rating, comment,
				createdAt, createdAt);
	}

	/**
	 * 처리 완료된 재조사 결과를 등록합니다. 전달한 항목 목록마다 결과에 연결된 재조사 요청을 하나씩 등록합니다.
	 */
	void insertResolvedReinspection(UUID spaceId, String result, OffsetDateTime resolvedAt,
			List<List<String>> requestCategories) {
		UUID resultId = UUID.randomUUID();
		this.jdbcTemplate.update("insert into reinspection_results (id, space_id, result, resolved_at) values (?, ?, ?, ?)",
				resultId, spaceId, result, resolvedAt);
		for (List<String> categories : requestCategories) {
			UUID requestId = insertReinspectionRequest(spaceId, UUID.randomUUID(), categories, resolvedAt);
			this.jdbcTemplate.update("update reinspection_requests set result_id = ? where id = ?", resultId,
					requestId);
		}
	}

	UUID insertReinspectionRequest(UUID spaceId, UUID deviceId, List<String> categories, OffsetDateTime createdAt) {
		UUID requestId = UUID.randomUUID();
		this.jdbcTemplate.update("""
				insert into reinspection_requests (id, space_id, device_id, created_at, updated_at)
				values (?, ?, ?, ?, ?)
				""", requestId, spaceId, deviceId, createdAt, createdAt);
		for (String category : categories) {
			this.jdbcTemplate.update("insert into reinspection_request_categories (request_id, category) values (?, ?)",
					requestId, category);
		}
		return requestId;
	}

	/**
	 * 테스트에서 변경할 필드만 지정할 수 있도록 기본값을 가진 공간 정보입니다. 기본값은 공학관에 있고 24시간 이용할 수
	 * 있는 조용한 공개 공간입니다.
	 */
	static final class NewSpace {

		private UUID buildingId = ENGINEERING;

		private String name = "테스트 공간";

		private boolean isPublic = true;

		private Set<String> purposes = Set.of("SOLO", "TEAM", "CHAT");

		private boolean cafe;

		private boolean talkAllowed;

		private int openMinute;

		private int closeMinute = 1440;

		private String noiseLevel = "QUIET";

		private int tableCount = 10;

		private int maxSeatsPerTable = 4;

		private int chargeableTables = 5;

		private boolean freeWifi = true;

		NewSpace building(UUID buildingId) {
			this.buildingId = buildingId;
			return this;
		}

		NewSpace name(String name) {
			this.name = name;
			return this;
		}

		NewSpace privateSpace() {
			this.isPublic = false;
			return this;
		}

		NewSpace purposes(String... purposes) {
			this.purposes = Set.of(purposes);
			return this;
		}

		NewSpace cafe(boolean cafe) {
			this.cafe = cafe;
			return this;
		}

		NewSpace talkAllowed(boolean talkAllowed) {
			this.talkAllowed = talkAllowed;
			return this;
		}

		NewSpace hours(int openMinute, int closeMinute) {
			this.openMinute = openMinute;
			this.closeMinute = closeMinute;
			return this;
		}

		NewSpace noiseLevel(String noiseLevel) {
			this.noiseLevel = noiseLevel;
			return this;
		}

		NewSpace tables(int tableCount, int maxSeatsPerTable, int chargeableTables) {
			this.tableCount = tableCount;
			this.maxSeatsPerTable = maxSeatsPerTable;
			this.chargeableTables = chargeableTables;
			return this;
		}

		NewSpace freeWifi(boolean freeWifi) {
			this.freeWifi = freeWifi;
			return this;
		}

	}

}
