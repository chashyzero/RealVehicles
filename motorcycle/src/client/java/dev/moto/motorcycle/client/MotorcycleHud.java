package dev.moto.motorcycle.client;

import dev.moto.motorcycle.MotorcycleEntity;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

/** Driver-only panel on the right edge, vertically centered. */
public class MotorcycleHud implements HudRenderCallback {
	private static final int W = 80;
	private static final int H = 102;

	@Override
	public void onHudRender(DrawContext g, RenderTickCounter tickCounter) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.options.hudHidden || !(mc.player.getVehicle() instanceof MotorcycleEntity bike) || bike.getControllingPassenger() != mc.player) {
			return;
		}
		TextRenderer font = mc.textRenderer;
		int x0 = g.getScaledWindowWidth() - W - 4;
		int y0 = (g.getScaledWindowHeight() - H) / 2;
		int cx = x0 + W / 2;
		g.fill(x0, y0, x0 + W, y0 + H, 0x90000000);

		float speed = bike.getSpeed();
		int kmh = Math.round(Math.abs(speed) * 20.0F * 3.6F);
		String s = Integer.toString(kmh);
		g.getMatrices().push();
		g.getMatrices().translate(cx - font.getWidth(s), y0 + 5, 0);
		g.getMatrices().scale(2.0F, 2.0F, 1.0F);
		g.drawText(font, s, 0, 0, 0xFFFFFFFF, true);
		g.getMatrices().pop();
		g.drawCenteredTextWithShadow(font, "km/h", cx, y0 + 23, 0xFFAAAAAA);

		g.drawCenteredTextWithShadow(font, String.format("RPS %.1f", bike.getRpm() / 60.0F), cx, y0 + 35, 0xFFFFD060);
		int gear = bike.getGear();
		String gearLabel = gear == 0 ? "N" : gear < 0 || speed < -0.01F ? "R" : Integer.toString(gear);
		g.drawCenteredTextWithShadow(font, "Gear " + gearLabel, cx, y0 + 47, 0xFFFFFFFF);

		float fuel = bike.getFuel() / MotorcycleEntity.MAX_FUEL;
		g.drawCenteredTextWithShadow(font, "Fuel", cx, y0 + 59, 0xFFAAAAAA);
		bar(g, x0 + 6, y0 + 69, W - 12, fuel, fuel < 0.15F ? 0xFFE03030 : 0xFFE0A020);

		float health = bike.getHealth() / MotorcycleEntity.MAX_HEALTH;
		g.drawCenteredTextWithShadow(font, "Health", cx, y0 + 82, 0xFFAAAAAA);
		bar(g, x0 + 6, y0 + 92, W - 12, health, health < 0.25F ? 0xFFE03030 : 0xFF40C040);
	}

	private static void bar(DrawContext g, int x, int y, int w, float frac, int color) {
		g.fill(x - 1, y - 1, x + w + 1, y + 7, 0xFF000000);
		g.fill(x, y, x + w, y + 6, 0xFF303030);
		g.fill(x, y, x + Math.round(w * Math.max(0.0F, Math.min(1.0F, frac))), y + 6, color);
	}
}
