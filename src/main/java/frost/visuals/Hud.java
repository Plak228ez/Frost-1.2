package frost.visuals;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

public class Hud {
	private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final ArrayDeque<Long> CLICKS = new ArrayDeque<>();
	private static boolean wasDown;
	private static LivingEntity target;
	private static long targetTime;

	static void render(GuiGraphics g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.options.hideGui || mc.screen instanceof MenuScreen) return;
		int w = g.guiWidth(), h = g.guiHeight();

		long now = System.currentTimeMillis();
		boolean down = mc.screen == null && GLFW.glfwGetMouseButton(mc.getWindow().handle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
		if (down && !wasDown) CLICKS.add(now);
		wasDown = down;
		while (!CLICKS.isEmpty() && now - CLICKS.peek() > 1000) CLICKS.poll();

		if (Module.TINT.on()) {
			g.fillGradient(0, 0, w, h / 5, 0x308FE3FF, 0x008FE3FF);
			g.fillGradient(0, h - h / 5, w, h, 0x008FE3FF, 0x308FE3FF);
		}
		if (Module.CROSSHAIR.on() && mc.options.getCameraType().isFirstPerson()) {
			int x = w / 2, y = h / 2;
			g.fill(x - 7, y, x - 2, y + 1, FrostVisuals.ICE);
			g.fill(x + 3, y, x + 8, y + 1, FrostVisuals.ICE);
			g.fill(x, y - 7, x + 1, y - 2, FrostVisuals.ICE);
			g.fill(x, y + 3, x + 1, y + 8, FrostVisuals.ICE);
		}

		if (Module.WATERMARK.on()) {
			PlayerInfo info = mc.player.connection.getPlayerInfo(mc.player.getUUID());
			Config c = FrostVisuals.config;
			StringBuilder s = new StringBuilder("❄");
			if (c.part("name")) s.append(" Frost Visuals ").append(FrostVisuals.version());
			if (c.part("nick")) s.append("  |  ").append(mc.player.getName().getString());
			if (c.part("fps")) s.append("  |  ").append(mc.getFps()).append(" FPS");
			if (c.part("ping")) s.append("  |  ").append(info == null ? 0 : info.getLatency()).append(" ms");
			if (c.part("tps")) s.append(String.format("  |  %.1f TPS", tps));
			if (c.part("speed")) s.append(String.format("  |  %.1f б/с", speed(mc)));
			if (c.part("time")) s.append("  |  ").append(LocalTime.now().format(CLOCK));
			int[] p = place(Module.WATERMARK, 6, 6);
			box(g, p, mc.font.width(s.toString()) + 12, 16);
			g.drawString(mc.font, s.toString(), p[0] + 6, p[1] + 4, FrostVisuals.ICE);
		}
		if (Module.COORDS.on()) {
			String server = mc.getCurrentServer() == null ? "одиночная игра" : mc.getCurrentServer().ip;
			String s = String.format("XYZ %.0f %.0f %.0f  |  %s", mc.player.getX(), mc.player.getY(), mc.player.getZ(), server);
			int[] p = place(Module.COORDS, 6, 26);
			box(g, p, mc.font.width(s) + 12, 16);
			g.drawString(mc.font, s, p[0] + 6, p[1] + 4, 0xFFE8F6FF);
		}
		if (Module.ARMOR.on()) {
			int[] p = place(Module.ARMOR, 6, 48);
			box(g, p, 48, 76);
			int y = p[1] + 2;
			for (EquipmentSlot slot : ARMOR) {
				ItemStack stack = mc.player.getItemBySlot(slot);
				if (!stack.isEmpty()) {
					g.renderItem(stack, p[0] + 3, y);
					if (stack.isDamageableItem()) {
						int left = stack.getMaxDamage() - stack.getDamageValue();
						int color = left * 5 < stack.getMaxDamage() ? 0xFFFF6B6B : FrostVisuals.ICE;
						g.drawString(mc.font, String.valueOf(left), p[0] + 22, y + 4, color);
					}
				}
				y += 18;
			}
		}
		if (Module.POTIONS.on()) {
			int[] p = place(Module.POTIONS, 6, 130);
			int y = p[1];
			for (MobEffectInstance e : mc.player.getActiveEffects()) {
				int sec = e.getDuration() / 20;
				String time = e.isInfiniteDuration() ? "∞" : String.format("%d:%02d", sec / 60, sec % 60);
				String s = e.getEffect().value().getDisplayName().getString() + " " + (e.getAmplifier() + 1) + "  " + time;
				box(g, new int[] {p[0], y}, mc.font.width(s) + 12, 14);
				g.fill(p[0], y + 2, p[0] + 2, y + 12, 0xFF000000 | e.getEffect().value().getColor());
				g.drawString(mc.font, s, p[0] + 6, y + 3, 0xFFE8F6FF);
				y += 16;
			}
		}
		if (Module.INVENTORY.on()) {
			int[] p = place(Module.INVENTORY, w - 170, 6);
			box(g, p, 164, 56);
			for (int i = 0; i < 27; i++) {
				ItemStack stack = mc.player.getInventory().getItem(i + 9);
				int x = p[0] + 2 + i % 9 * 18, y = p[1] + 2 + i / 9 * 18;
				g.renderItem(stack, x, y);
				g.renderItemDecorations(mc.font, stack, x, y);
			}
		}
		if (Module.STATS.on()) {
			String text = String.format("TPS ~%.1f  |  %.1f б/с  |  %s", tps, speed(mc), mc.player.getDirection().getName());
			int[] p = place(Module.STATS, w / 2 - 80, 26);
			box(g, p, mc.font.width(text) + 12, 16);
			g.drawString(mc.font, text, p[0] + 6, p[1] + 4, 0xFFE8F6FF);
		}
		if (Module.TOTEMS.on()) {
			int count = 0;
			for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
				ItemStack stack = mc.player.getInventory().getItem(i);
				if (stack.is(Items.TOTEM_OF_UNDYING)) count += stack.getCount();
			}
			int[] p = place(Module.TOTEMS, w / 2 + 100, h - 40);
			box(g, p, 40, 20);
			g.renderItem(new ItemStack(Items.TOTEM_OF_UNDYING), p[0] + 2, p[1] + 2);
			g.drawString(mc.font, String.valueOf(count), p[0] + 24, p[1] + 6, FrostVisuals.ICE);
		}
		if (Module.BINDS.on()) {
			int[] p = place(Module.BINDS, w - 130, 70);
			int y = p[1];
			for (Config.Macro m : FrostVisuals.config.macros) {
				if (!m.on || m.key == -1) continue;
				String text = MenuScreen.keyName(m.key) + ": " + m.text;
				box(g, new int[] {p[0], y}, mc.font.width(text) + 12, 14);
				g.drawString(mc.font, text, p[0] + 6, y + 3, FrostVisuals.ICE);
				y += 16;
			}
		}
		if (mc.crosshairPickEntity instanceof LivingEntity living) {
			target = living;
			targetTime = now;
		}
		if (Module.TARGET.on() && target != null && target.isAlive() && target.level() == mc.level && now - targetTime < 2000) {
			int[] p = place(Module.TARGET, w / 2 + 16, h / 2 + 12);
			box(g, p, 130, 38);
			g.drawString(mc.font, target.getName(), p[0] + 6, p[1] + 5, 0xFFFFFFFF);
			g.drawString(mc.font, String.format("HP %.1f  Броня %d", target.getHealth(), target.getArmorValue()), p[0] + 6, p[1] + 17, 0xFFB8CCD8);
			g.renderItem(target.getMainHandItem(), p[0] + 110, p[1] + 3);
			float hp = Math.min(1f, target.getHealth() / target.getMaxHealth());
			g.fill(p[0] + 6, p[1] + 30, p[0] + 124, p[1] + 33, 0xFF26343E);
			g.fill(p[0] + 6, p[1] + 30, p[0] + 6 + (int) (118 * hp), p[1] + 33, FrostVisuals.ICE);
		}
		if (Module.KEYS.on()) {
			int[] p = place(Module.KEYS, 6, h - 84);
			key(g, mc, mc.options.keyUp, "W", p[0] + 21, p[1], 19);
			key(g, mc, mc.options.keyLeft, "A", p[0], p[1] + 21, 19);
			key(g, mc, mc.options.keyDown, "S", p[0] + 21, p[1] + 21, 19);
			key(g, mc, mc.options.keyRight, "D", p[0] + 42, p[1] + 21, 19);
			key(g, mc, mc.options.keyJump, "SPACE", p[0], p[1] + 42, 61);
			g.drawString(mc.font, CLICKS.size() + " CPS", p[0] + 2, p[1] + 66, FrostVisuals.ICE);
		}
	}

	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
	private static final ArrayDeque<long[]> SAMPLES = new ArrayDeque<>();
	private static Object world;
	private static double tps = 20;

	/** Оценка TPS по игровому времени мира за последние 10 секунд. */
	static void sample(Minecraft mc) {
		if (mc.level != world || mc.isPaused()) {
			world = mc.level;
			SAMPLES.clear();
			tps = 20;
		}
		if (mc.level == null || mc.isPaused()) return;
		long now = System.currentTimeMillis();
		SAMPLES.add(new long[] {now, mc.level.getGameTime()});
		while (now - SAMPLES.peek()[0] > 10000) SAMPLES.poll();
		long[] first = SAMPLES.peek();
		if (now - first[0] > 3000) tps = Math.max(0, Math.min(20, (mc.level.getGameTime() - first[1]) * 1000.0 / (now - first[0])));
	}

	private static double speed(Minecraft mc) {
		return Math.hypot(mc.player.getX() - mc.player.xOld, mc.player.getZ() - mc.player.zOld) * 20;
	}

	private static int[] place(Module m, int x, int y) {
		return FrostVisuals.config.pos.getOrDefault(m.name(), new int[] {x, y});
	}

	private static void box(GuiGraphics g, int[] p, int w, int h) {
		Ui.round(g, p[0], p[1], w, h, 0xB00E141A);
	}

	private static void key(GuiGraphics g, Minecraft mc, KeyMapping key, String name, int x, int y, int w) {
		boolean down = key.isDown();
		Ui.round(g, x, y, w, 19, down ? FrostVisuals.ICE : 0xB00E141A);
		g.drawCenteredString(mc.font, name, x + w / 2, y + 6, down ? 0xFF0E141A : 0xFFE8F6FF);
	}
}
