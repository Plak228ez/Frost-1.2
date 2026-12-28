package frost.visuals;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class MenuScreen extends Screen {
	private static final String[] TABS = {"Visuals", "HUD", "Utilities", "Macros", "Configs"};
	private static final float[] ANIM = new float[Module.values().length];
	private static int tab;
	private int page, waiting = -1;
	private int x, y, scroll;
	private String query = "";
	private float open;

	MenuScreen() {
		super(Component.literal("Frost Visuals"));
	}

	@Override
	protected void init() {
		x = width / 2 - 200;
		y = height / 2 - 120;
		Config c = FrostVisuals.config;
		if (tab == 3) {
			int pages = Math.max(1, (c.macros.size() + 5) / 6);
			page = Math.min(page, pages - 1);
			for (int i = page * 6; i < Math.min(c.macros.size(), page * 6 + 6); i++) {
				Config.Macro m = c.macros.get(i);
				int row = y + 36 + (i - page * 6) * 26;
				button(m.on ? "ВКЛ" : "ВЫКЛ", x + 108, row, 34, () -> m.on = !m.on);
				int index = i;
				button(waiting == i ? "..." : keyName(m.key), x + 144, row, 62, () -> waiting = index);
				field(x + 209, row, 162, m.text, v -> m.text = v);
				button("✕", x + 374, row, 18, () -> {
					c.macros.remove(m);
					waiting = -1;
				});
			}
			button("+ Макрос", x + 108, y + 212, 90, () -> {
				c.macros.add(new Config.Macro());
				page = c.macros.size() / 6;
			});
			button("Стр. " + (page + 1) + "/" + pages, x + 302, y + 212, 90, () -> page = (page + 1) % pages);
		} else if (tab == 4) {
			field(x + 232, y + 36, 156, c.appId, v -> c.appId = v);
			field(x + 232, y + 58, 156, c.autoCommand, v -> c.autoCommand = v);
			field(x + 232, y + 80, 156, c.autoSeconds, v -> c.autoSeconds = v);
			field(x + 232, y + 102, 156, c.clicks, v -> c.clicks = v);
			String[][] parts = {{"name", "Название"}, {"nick", "Ник"}, {"fps", "FPS"}, {"ping", "Пинг"}, {"tps", "TPS"}, {"speed", "Скорость"}, {"time", "Время"}};
			for (int i = 0; i < parts.length; i++) {
				String id = parts[i][0];
				button(parts[i][1] + (c.part(id) ? " ✔" : " ✖"), x + 108 + i % 3 * 96, y + 150 + i / 3 * 22, 92,
						() -> c.on.put("wm_" + id, !c.part(id)));
			}
		} else {
			EditBox search = new EditBox(font, x + 230, y + 10, 150, 16, Component.literal("Поиск"));
			search.setHint(Component.literal("Поиск"));
			search.setValue(query);
			search.setResponder(v -> {
				query = v;
				scroll = 0;
			});
			addRenderableWidget(search);
		}
	}

	private void button(String name, int bx, int by, int w, Runnable action) {
		addRenderableWidget(Button.builder(Component.literal(name), b -> {
			action.run();
			rebuildWidgets();
		}).bounds(bx, by, w, 18).build());
	}

	private void field(int bx, int by, int w, String value, Consumer<String> save) {
		EditBox box = new EditBox(font, bx, by, w, 18, Component.literal("text"));
		box.setMaxLength(256);
		box.setValue(value);
		box.setResponder(save);
		addRenderableWidget(box);
	}

	static String keyName(int key) {
		if (key == -1) return "Клавиша";
		InputConstants.Type type = key >= 0 ? InputConstants.Type.KEYSYM : InputConstants.Type.MOUSE;
		return type.getOrCreate(key >= 0 ? key : -100 - key).getDisplayName().getString();
	}

	private void bind(int key) {
		if (waiting >= 0 && waiting < FrostVisuals.config.macros.size()) FrostVisuals.config.macros.get(waiting).key = key;
		waiting = -1;
		rebuildWidgets();
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (waiting >= 0) {
			bind(e.isEscape() ? -1 : e.key());
			return true;
		}
		return super.keyPressed(e);
	}

	private List<Module> cards() {
		List<Module> list = new ArrayList<>();
		for (Module m : Module.values()) {
			boolean found = (m.title + " " + m.info).toLowerCase().contains(query.toLowerCase());
			if (query.isEmpty() ? m.tab == tab : found) list.add(m);
		}
		return list;
	}

	private int cardX(int i) {
		return x + 108 + i % 2 * 144;
	}

	private int cardY(int i) {
		return y + 42 + i / 2 * 46 - scroll;
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		open += (1 - open) * 0.25f;
		int slide = (int) ((1 - open) * 20);
		Ui.round(g, x - 1, y - 1 + slide, 402, 242, 0x608FE3FF);
		Ui.round(g, x, y + slide, 400, 240, 0xF5141519);
		g.fill(x + 100, y + slide, x + 101, y + 240 + slide, 0xFF24262C);
		g.drawString(font, "❄ Frost Visuals", x + 10, y + 14 + slide, FrostVisuals.ICE);
		for (int i = 0; i < TABS.length; i++) {
			int ty = y + 40 + i * 26;
			if (i == tab) Ui.round(g, x + 8, ty, 84, 22, FrostVisuals.ICE);
			g.drawString(font, TABS[i], x + 18, ty + 7, i == tab ? 0xFF0E141A : 0xFFC8D0D8, false);
		}
		g.drawString(font, TABS[tab], x + 110, y + 14, 0xFFFFFFFF);
		if (tab != 1) g.drawString(font, "v" + FrostVisuals.version(), x + 10, y + 224, 0xFF6B707A);
		else {
			Ui.round(g, x + 8, y + 212, 84, 20, 0xFF24262C);
			g.drawCenteredString(font, "Двигать HUD", x + 50, y + 218, FrostVisuals.ICE);
		}

		if (tab == 3) {
			if (FrostVisuals.config.macros.isEmpty()) g.drawString(font, "Нажмите «+ Макрос»", x + 110, y + 40, 0xFF8A909C);
			if (!Module.MACROS.on()) g.drawString(font, "Включите Macros в Utilities", x + 180, y + 14, 0xFFFF6B6B);
		} else if (tab == 4) {
			String[] names = {"Discord App ID", "Авто-команда", "Интервал, сек", "Клики в сек."};
			for (int i = 0; i < names.length; i++) g.drawString(font, names[i], x + 112, y + 41 + i * 22, 0xFFC8D0D8);
			g.drawString(font, "Что показывать в ватермарке", x + 112, y + 136, FrostVisuals.ICE);
		} else {
			g.enableScissor(x + 101, y + 34, x + 400, y + 236);
			List<Module> list = cards();
			for (int i = 0; i < list.size(); i++) {
				Module m = list.get(i);
				int cx = cardX(i), cy = cardY(i);
				boolean hover = mx >= cx && mx < cx + 140 && my >= cy && my < cy + 42;
				Ui.round(g, cx, cy, 140, 42, hover ? 0xFF22262E : 0xFF1A1C21);
				g.drawString(font, m.title, cx + 6, cy + 6, 0xFFFFFFFF);
				float a = ANIM[m.ordinal()] += ((m.on() ? 1 : 0) - ANIM[m.ordinal()]) * 0.3f;
				Ui.round(g, cx + 114, cy + 4, 20, 11, m.on() ? FrostVisuals.ICE : 0xFF34363E);
				Ui.round(g, cx + 116 + Math.round(a * 9), cy + 6, 7, 7, 0xFFFFFFFF);
				g.pose().pushMatrix();
				g.pose().translate(cx + 6, cy + 22);
				g.pose().scale(0.65f, 0.65f);
				g.drawWordWrap(font, Component.literal(m.info), 0, 0, 196, 0xFF8A909C);
				g.pose().popMatrix();
			}
			g.disableScissor();
		}
		super.render(g, mx, my, delta);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
		if (waiting >= 0) {
			bind(-100 - e.button());
			return true;
		}
		double mx = e.x(), my = e.y();
		for (int i = 0; i < TABS.length; i++) {
			if (mx >= x + 8 && mx < x + 92 && my >= y + 40 + i * 26 && my < y + 62 + i * 26) {
				tab = i;
				scroll = 0;
				query = "";
				waiting = -1;
				rebuildWidgets();
				return true;
			}
		}
		if (tab == 1 && mx >= x + 8 && mx < x + 92 && my >= y + 212 && my < y + 232) {
			FrostVisuals.config.save();
			minecraft.setScreen(new HudEditor());
			return true;
		}
		if (tab < 3 && mx > x + 101 && my >= y + 34 && my < y + 236) {
			List<Module> list = cards();
			for (int i = 0; i < list.size(); i++) {
				if (mx >= cardX(i) && mx < cardX(i) + 140 && my >= cardY(i) && my < cardY(i) + 42) {
					list.get(i).flip();
					return true;
				}
			}
		}
		return super.mouseClicked(e, twice);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		int max = Math.max(0, (cards().size() + 1) / 2 * 46 - 194);
		scroll = (int) Math.max(0, Math.min(max, scroll - dy * 20));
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
