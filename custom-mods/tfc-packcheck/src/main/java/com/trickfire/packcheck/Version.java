package com.trickfire.packcheck;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.annotation.Nullable;

record Version(int major, int minor, int patch) implements Comparable<Version> {

	private static final Pattern PATTERN = Pattern.compile("v?(\\d+)\\.(\\d+)(?:\\.(\\d+))?");

	/** Reads the leading X.Y[.Z] out of a pack version or a release tag, null if there is not one. */
	@Nullable
	static Version parse(@Nullable String raw) {
		if (raw == null) {
			return null;
		}

		Matcher matcher = PATTERN.matcher(raw.trim());
		if (!matcher.lookingAt()) {
			return null;
		}

		String patch = matcher.group(3);
		return new Version(
				Integer.parseInt(matcher.group(1)),
				Integer.parseInt(matcher.group(2)),
				patch == null ? 0 : Integer.parseInt(patch));
	}

	/** Same X.Y, whatever the patch. Two packs on the same line are expected to work together. */
	boolean sameLine(Version other) {
		return major == other.major && minor == other.minor;
	}

	@Override
	public int compareTo(Version other) {
		if (major != other.major) {
			return Integer.compare(major, other.major);
		}
		if (minor != other.minor) {
			return Integer.compare(minor, other.minor);
		}
		return Integer.compare(patch, other.patch);
	}

	@Override
	public String toString() {
		return major + "." + minor + "." + patch;
	}
}
