package dev.moto.motorcycle.client;

import dev.moto.motorcycle.MotorcycleEntity;
import dev.moto.motorcycle.MotorcycleMod;
import dev.moto.motorcycle.ShiftPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class MotorcycleClient implements ClientModInitializer {
	private static final String CATEGORY = "key.category.motorcycle";
	public static final KeyBinding SHIFT_UP = new KeyBinding("key.motorcycle.shift_up", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);
	public static final KeyBinding SHIFT_DOWN = new KeyBinding("key.motorcycle.shift_down", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F, CATEGORY);

	@Override
	public void onInitializeClient() {
		EntityModelLayerRegistry.registerModelLayer(MotorcycleModel.LAYER, MotorcycleModel::createLayer);
		EntityRendererRegistry.register(MotorcycleMod.MOTORCYCLE, MotorcycleRenderer::new);

		KeyBindingHelper.registerKeyBinding(SHIFT_UP);
		KeyBindingHelper.registerKeyBinding(SHIFT_DOWN);
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			boolean driving = client.player != null
				&& client.player.getVehicle() instanceof MotorcycleEntity bike
				&& bike.getControllingPassenger() == client.player;
			while (SHIFT_UP.wasPressed()) {
				if (driving) {
					ClientPlayNetworking.send(new ShiftPayload(1));
				}
			}
			while (SHIFT_DOWN.wasPressed()) {
				if (driving) {
					ClientPlayNetworking.send(new ShiftPayload(-1));
				}
			}
		});

		HudRenderCallback.EVENT.register(new MotorcycleHud());
	}
}
