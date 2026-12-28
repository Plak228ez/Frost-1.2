package frost.visuals;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Перетаскивание элементов HUD за метки. */
public class HudEditor extends Screen {
	private Module drag;

	HudEditor() {
		super(Component.literal("HUD"));
	}

	private int[] pos(Module m) {
		int[] def = switch (m) {
			case WATERMARK -> new int[] {8, 8};
			case COORDS -> new int[] {8, 32};
			case ARMOR -> new int[] {8, 56};
			case POTIONS -> new int[] {8, 136};
			case INVENTORY -> new int[] {width - 170, 8};
			case TARGET -> new int[] {width / 2 + 16, height / 2 + 16};
			case STATS -> new int[] {width / 2 - 80, 32};
			case TOTEMS -> new int[] {width / 2 + 100, height - 40};
			case BINDS -> new int[] {width - 130, 72};
			default -> new int[] {8, height - 88};
		};
		return FrostVisuals.config.pos.getOrDefault(m.name(), def);
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		for (int gx = 0; gx < width; gx += 8) g.fill(gx, 0, gx + 1, height, gx == width / 2 / 8 * 8 ? 0x808FE3FF : 0x18FFFFFF);
		for (int gy = 0; gy < height; gy += 8) g.fill(0, gy, width, gy + 1, gy == height / 2 / 8 * 8 ? 0x808FE3FF : 0x18FFFFFF);
		g.drawCenteredString(font, "Тяните метки мышью. ESC: сохранить", width / 2, height / 2 - 30, 0xFFFFFFFF);
		for (Module m : Module.values()) {
			if (m.tab != 1) continue;
			int[] p = pos(m);
			Ui.round(g, p[0], p[1], 84, 14, 0xE08FE3FF);
			g.drawString(font, m.title, p[0] + 4, p[1] + 3, 0xFF0E141A, false);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
		for (Module m : Module.values()) {
			if (m.tab != 1) continue;
			int[] p = pos(m);
			if (e.x() >= p[0] && e.x() < p[0] + 84 && e.y() >= p[1] && e.y() < p[1] + 14) drag = m;
		}
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (drag != null) {
			int nx = (int) Math.max(0, Math.min(width - 84, e.x() - 42)) / 8 * 8;
			int ny = (int) Math.max(0, Math.min(height - 14, e.y() - 7)) / 8 * 8;
			FrostVisuals.config.pos.put(drag.name(), new int[] {nx, ny});
		}
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		drag = null;
		return true;
	}

	@Override
	public void removed() {
		FrostVisuals.config.save();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
