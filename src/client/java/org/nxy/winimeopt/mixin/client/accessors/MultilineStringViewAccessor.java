package org.nxy.winimeopt.mixin.client.accessors;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.client.gui.components.MultilineTextField$StringView")
public interface MultilineStringViewAccessor {
	@Accessor("beginIndex")
	int beginIndex();

	@Accessor("endIndex")
	int endIndex();
}