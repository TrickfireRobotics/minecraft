package com.trickfire.foliage;

/** Something the player can fix, phrased for them rather than for a log. */
final class FoliageException extends Exception {

	private static final long serialVersionUID = 1L;

	FoliageException(String message) {
		super(message);
	}
}
