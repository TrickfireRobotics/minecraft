package com.trickfire.foliage;

/**
 * A 2D noise field, so the density logic can be tested without standing up
 * Minecraft. {@link BiomeNoise} is the one that matters in game.
 */
@FunctionalInterface
interface NoiseField {

	double at(double x, double z);
}
