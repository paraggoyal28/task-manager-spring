package com.paragcode.taskmanager.service;

public final class GeoDistanceCalculator {
	private static final double EARTH_RADIUS_KM = 6371.0088;
	private GeoDistanceCalculator() {

	}
	public static double distanceKm(double lat1, double long1, double lat2, double long2) {
		double dLat = Math.toRadians(lat2 - lat1);
		double dLon = Math.toRadians(long2 - long1);

		double rLat1 = Math.toRadians(lat1);
		double rLat2 = Math.toRadians(lat2);

		double a = Math.sin(dLat/2) * Math.sin(dLat/2) + Math.cos(rLat1) *
				Math.cos(rLat2) * Math.sin(dLon/2) * Math.sin(dLon/2);

		double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
		return EARTH_RADIUS_KM * c;
	}
}
