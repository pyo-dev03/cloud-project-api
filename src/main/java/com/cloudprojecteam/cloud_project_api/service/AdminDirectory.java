package com.cloudprojecteam.cloud_project_api.service;

import com.cloudprojecteam.cloud_project_api.config.AdminProperties;
import com.cloudprojecteam.cloud_project_api.domain.Admin;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;

/**
 * 설정값으로 주입된 관리자 허용 목록을 관리하고, 이메일을 기준으로 관리자 정보를 조회합니다.
 *
 * <p>허용 목록은 관리자 이름과 이메일로 구성된 항목을 전달받습니다. 항목 형식이 올바르지 않으면 애플리케이션 기동에
 * 실패하도록 검증합니다. 잘못된 항목을 무시하면 허용 목록이 일부 누락된 상태로 운영될 수 있기 때문입니다.
 *
 * <p>이메일은 앞뒤 공백을 제거하고 소문자로 정규화하여 비교합니다. API 응답에 사용하는 관리자 이름은 Google
 * 프로필이 아닌 허용 목록에 등록된 값을 사용합니다. 작업 이력에 기록하는 관리자 이름을 조사자 명단과 일치시키기 위한
 * 규칙입니다.
 *
 * <p>관리자 허용 목록을 이름 기준 가나다순으로 정렬하여 보관합니다.
 *
 * <p>정렬은 애플리케이션 기동 시 한 번만 수행합니다. 한국어 정렬에 사용하는 비교기는 동시 사용 시 경쟁 상태가
 * 발생할 수 있으며, 허용 목록 설정은 실행 중 변경되지 않으므로 요청마다 다시 정렬할 필요가 없습니다.
 */
@Component
public class AdminDirectory {

	private static final String ENTRY_SEPARATOR = ":";

	private final Map<String, Admin> adminsByEmail;

	private final List<Admin> adminsOrderedByName;

	AdminDirectory(AdminProperties adminProperties) {
		this.adminsByEmail = parse(adminProperties.allowedAdmins());
		this.adminsOrderedByName = sortByName(this.adminsByEmail.values());
	}

	public List<Admin> findAllOrderedByName() {
		return this.adminsOrderedByName;
	}

	public Optional<Admin> findByEmail(String email) {
		if (email == null) {
			return Optional.empty();
		}
		return Optional.ofNullable(this.adminsByEmail.get(normalize(email)));
	}

	private Map<String, Admin> parse(List<String> allowedAdmins) {
		Assert.notEmpty(allowedAdmins, "admin.allowed-admins must be configured");
		Map<String, Admin> admins = new LinkedHashMap<>();
		for (String entry : allowedAdmins) {
			int separatorIndex = entry.lastIndexOf(ENTRY_SEPARATOR);
			Assert.isTrue(separatorIndex > 0 && separatorIndex < entry.length() - 1,
					"admin.allowed-admins entry must be in '<name>:<email>' format");
			String name = entry.substring(0, separatorIndex).strip();
			String email = entry.substring(separatorIndex + 1).strip();
			admins.put(normalize(email), new Admin(name, email));
		}
		return Map.copyOf(admins);
	}

	private List<Admin> sortByName(Collection<Admin> admins) {
		Collator collator = Collator.getInstance(Locale.KOREAN);
		List<Admin> sorted = new ArrayList<>(admins);
		sorted.sort((first, second) -> collator.compare(first.name(), second.name()));
		return List.copyOf(sorted);
	}

	private String normalize(String email) {
		return email.strip().toLowerCase(Locale.ROOT);
	}

}
