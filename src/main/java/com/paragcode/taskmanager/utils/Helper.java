package com.paragcode.taskmanager.utils;


import org.hibernate.exception.ConstraintViolationException;

public class Helper {
	public static boolean isRegistrationNumberConflict(Throwable ex) {
		Throwable cause = ex;
		while (cause != null) {
			if (cause instanceof ConstraintViolationException violation) {
				return "uk_vehicles_registration_number".equalsIgnoreCase(violation.getConstraintName());
			}
			cause = cause.getCause();
		}

		return false;
	}
}
