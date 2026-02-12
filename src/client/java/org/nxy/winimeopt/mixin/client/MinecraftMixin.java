package org.nxy.winimeopt.mixin.client;

import net.minecraft.client.Minecraft;
import org.nxy.winimeopt.client.ImeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
	@Inject(method = "tick", at = @At("TAIL"))
	private void imeopt$onClientTick(CallbackInfo ci) {
		Minecraft client = Minecraft.getInstance();
		ImeManager.tick(client);
	}
}
