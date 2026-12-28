package frost.visuals;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;

public class FrostTitle extends Screen {
	static boolean vanilla;

	FrostTitle() {
		super(Component.literal("Frost Visuals"));
	}

	@Override
	protected void init() {
		add("Одиночная игра", 0, () -> minecraft.setScreen(new SelectWorldScreen(this)));
		add("Сетевая игра", 1, () -> minecraft.setScreen(new JoinMultiplayerScreen(this)));
		add("Настройки", 2, () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)));
		add("Frost меню", 3, () -> minecraft.setScreen(new MenuScreen()));
		add("Обычное меню", 4, () -> {
			vanilla = true;
			minecraft.setScreen(new TitleScreen());
		});
		add("Выход", 5, () -> minecraft.stop());
	}

	private void add(String name, int row, Runnable action) {
		addRenderableWidget(Button.builder(Component.literal(name), b -> action.run())
				.bounds(width / 2 - 100, height / 2 - 40 + row * 23, 200, 20).build());
	}

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
		g.fillGradient(0, 0, width, height, 0xFF0B0F16, 0xFF17344A);
		long time = System.currentTimeMillis();
		for (int i = 0; i < 120; i++) {
			int size = 1 + i % 3 / 2;
			int sx = Math.floorMod(i * 97 + (int) (Math.sin(time / 900.0 + i) * 8), width);
			int sy = (int) ((i * 53L + time * (2 + i % 4) / 120) % height);
			g.fill(sx, sy, sx + size, sy + size, 0xB0DDF5FF);
		}
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		super.render(g, mx, my, delta);
		g.pose().pushMatrix();
		g.pose().translate(width / 2f, height / 2f - 85);
		g.pose().scale(3, 3);
		g.drawCenteredString(font, "❄ FROST VISUALS", 0, 0, FrostVisuals.ICE);
		g.pose().popMatrix();
		g.drawString(font, "Frost Visuals " + FrostVisuals.version() + " | Minecraft 1.21.11", 4, height - 12, 0xFF8FB6CC);
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}
}
