package com.cloudprojecteam.cloud_project_api;

import static org.assertj.core.api.Assertions.assertThatNoException;

import com.cloudprojecteam.cloud_project_api.infrastructure.PhotoRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 다른 인스턴스가 먼저 삭제한 사진 기록이 포함되어 있어도 일괄 삭제가 실패하지 않는지 검증합니다.
 *
 * <p>정리 작업에서 사진 기록을 조회한 뒤 삭제하기 전에 다른 인스턴스가 동일한 기록을 삭제하는 상황을 하나의
 * 트랜잭션에서 재현합니다. 조회한 엔티티를 개별 삭제하는 방식은 삭제된 행 수를 확인하므로 이 상황에서 예외가
 * 발생합니다.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class PhotoBatchDeleteTest {

	@Autowired
	private PhotoRepository photoRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private TransactionTemplate transactionTemplate;

	@Test
	void recordsDeletedAfterLoadingAreSkipped() {
		UUID id = UUID.randomUUID();
		this.jdbcTemplate.update("""
				insert into photos (id, object_key, expires_at, created_at)
				values (?, ?, now() - interval '1 minute', now())
				""", id, "photos/" + id + ".webp");

		assertThatNoException().isThrownBy(() -> this.transactionTemplate.executeWithoutResult(status -> {
			this.photoRepository.findById(id);
			this.jdbcTemplate.update("delete from photos where id = ?", id);
			this.photoRepository.deleteAllByIdInBatch(List.of(id));
		}));
	}

}
