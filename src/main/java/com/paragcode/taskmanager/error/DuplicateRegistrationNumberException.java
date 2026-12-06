package com.paragcode.taskmanager.error;

public class DuplicateRegistrationNumberException extends RuntimeException{
	public DuplicateRegistrationNumberException(String message) {
		super(message);
	}
}
