package com.paragcode.taskmanager.utils;

import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HelperTest {
	@Test
	void findsRegistrationConflictWrappedBySpringException() {
		var hibernateException = new ConstraintViolationException(
				"Duplicate registration",
				new SQLException("Duplicate key"),
				"uk_vehicles_registration_number"
		);
		var springException = new DataIntegrityViolationException(
				"Database constraint violation", hibernateException
		);

		assertTrue(Helper.isRegistrationNumberConflict(springException));
	}

	@Test
	void rejectsDifferentConstraintName() {
		var hibernateException = new ConstraintViolationException(
				"Different constraint",
				new SQLException("Constraint violation"),
				"some_other_constraint"
		);

		assertFalse(Helper.isRegistrationNumberConflict(hibernateException));
	}

	@Test
	void returnsFalseWhenNoHibernateConstraintIsInCauseChain() {
		assertFalse(Helper.isRegistrationNumberConflict(
				new IllegalStateException("Unrelated failure")
		));
		assertFalse(Helper.isRegistrationNumberConflict(null));
	}
}
