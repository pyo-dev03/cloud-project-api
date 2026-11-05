package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.service.AdminDirectory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 관리자 허용 목록을 조회합니다.
 *
 * <p>서버는 관리자 목록의 가나다순 정렬만 보장합니다. 현재 로그인한 관리자를 목록 상단에 배치하는 처리는
 * 클라이언트에서 담당합니다.
 */
@RestController
public class AdminDirectoryController {

	private final AdminDirectory adminDirectory;

	AdminDirectoryController(AdminDirectory adminDirectory) {
		this.adminDirectory = adminDirectory;
	}

	@GetMapping("/api/admin/admins")
	AdminListResponse listAdmins() {
		return new AdminListResponse(this.adminDirectory.findAllOrderedByName()
				.stream()
				.map(AdminInfo::from)
				.toList());
	}

}
