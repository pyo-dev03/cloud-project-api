package com.cloudprojecteam.cloud_project_api.domain;

/**
 * 공간 검색 결과의 정렬 기준입니다. 기준마다 0점부터 100점까지의 점수를 계산합니다.
 *
 * <p>여러 기준을 선택하면 각 기준 점수의 산술 평균으로 순위를 정합니다.
 */
public enum SortKey {

	NEAR {
		@Override
		public double score(Space space, int distanceMeters) {
			return Math.max(0, 100 - distanceMeters / 10.0);
		}
	},
	BIG_TABLE {
		@Override
		public double score(Space space, int distanceMeters) {
			return Math.min(100, space.facilities().maxSeatsPerTable() / 8.0 * 100);
		}
	},
	CHARGE {
		@Override
		public double score(Space space, int distanceMeters) {
			return (double) space.facilities().chargeableTables() / space.facilities().tableCount() * 100;
		}
	};

	public abstract double score(Space space, int distanceMeters);

}
