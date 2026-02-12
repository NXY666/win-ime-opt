package org.nxy.winimeopt.mixin.client.accessors;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(EditBox.class)
public interface EditBoxAccessor {
	@Accessor("displayPos")
	int getDisplayPos();

	@Accessor("textX")
	int getTextX();

	@Accessor("textY")
	int getTextY();

	@Accessor("font")
	Font getFont();
}