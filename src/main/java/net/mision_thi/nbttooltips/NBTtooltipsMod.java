package net.mision_thi.nbttooltips;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.mision_thi.nbttooltips.config.ModConfigs;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NBTtooltipsMod implements ModInitializer {
	public static final Minecraft client = Minecraft.getInstance();
	public static final String MOD_ID = "NBTtooltips";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	public static final KeyMapping KEYBIND = KeyMappingHelper.registerKeyMapping(
		new KeyMapping("nbttooltips.keybind",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_LEFT_ALT,
			KeyMapping.Category.INVENTORY
		));

	@Override
	public void onInitialize() {
		ModConfigs.registerConfigs();
	}
}