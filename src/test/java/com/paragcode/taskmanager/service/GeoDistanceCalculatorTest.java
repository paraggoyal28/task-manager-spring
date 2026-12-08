package com.paragcode.taskmanager.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class GeoDistanceCalculatorTest {
	@Test
	void sameCoordinateHaveZeroDistance() {
		assertEquals(0.0, GeoDistanceCalculator.distanceKm(37.0, -122.0, 37.0, -122.0),
				0.001);
	}

	@Test
	void oneDegreeAlongEquatorIsAbout111Kilometers() {
		assertEquals(111.195, GeoDistanceCalculator.distanceKm(0.0, 0.0, 0.0, 1.0), 0.001);
	}

	@Test
	void distanceIsSymmetric() {
		double forward = GeoDistanceCalculator.distanceKm(37.0, -122.0, 40.0, -73.0);
		double backward = GeoDistanceCalculator.distanceKm(40.0, -73.0, 37.0, -122.0);
		assertEquals(forward, backward, 0.001);
	}

	@Test
	void crossesDataLineByShortestSurfaceDistance() {
		assertEquals(111.195,
				GeoDistanceCalculator.distanceKm(0.0, 179.5, 0.0, -179.5),
				0.001);
	}
}
