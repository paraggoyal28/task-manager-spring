package com.paragcode.taskmanager.error;

public class InvalidStatusException extends RuntimeException{
	public InvalidStatusException(String message) {
		super(message);
	}
}
