package com.defermentsystem.exceptions;

/**
 * Thrown when a record cannot be deleted because deferral records (and their decision history)
 * still reference it.
 */
public class RecordInUseException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public RecordInUseException(String message) {
		super(message);
	}
}
