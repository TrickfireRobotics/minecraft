package com.trickfire.armorhide.client.mixin;

import java.util.List;
import java.util.Set;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.LoadingModList;

/**
 * Adds the Estrogen mixin only when there is an Estrogen to add it to.
 *
 * <p>It is listed here rather than in the config's own mixin list so that Mixin
 * is never asked to resolve a target class that is not there. Mixin reports a
 * missing target while preparing the config, which is before
 * {@code shouldApplyMixin} gets a say, so skipping it at that point would be
 * too late.
 */
public final class AhMixinPlugin implements IMixinConfigPlugin {

	private static final String ESTROGEN = "estrogen";

	@Override
	public void onLoad(String mixinPackage) {
	}

	@Override
	public String getRefMapperConfig() {
		return null;
	}

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		return true;
	}

	@Override
	public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
	}

	@Override
	public List<String> getMixins() {
		if (!FMLEnvironment.dist.isClient()) {
			return List.of();
		}
		if (LoadingModList.get() == null || LoadingModList.get().getModFileById(ESTROGEN) == null) {
			return List.of();
		}
		return List.of("BoobMixin");
	}

	@Override
	public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
	}

	@Override
	public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
	}
}
