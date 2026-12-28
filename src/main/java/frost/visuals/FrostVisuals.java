package frost.visuals;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import frost.visuals.mixin.SlotAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

public class FrostVisuals implements ClientModInitializer {
	public static final int ICE = 0xFF8FE3FF;
	public static Config config;
	private KeyMapping menu, zoom;
	private final Set<Integer> held = new HashSet<>();
	private boolean walking, wasDead, wasGround = true;
	private LivingEntity victim;
	private int victimTime;
	private int ticks, savedFov = -1;
	private boolean bright;

	@Override
	public void onInitializeClient() {
		config = Config.load();
		KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("frostvisuals", "main"));
		menu = key("menu", GLFW.GLFW_KEY_RIGHT_SHIFT, cat);
		zoom = key("zoom", GLFW.GLFW_KEY_C, cat);

		ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("frostvisuals", "hud"), Hud::render);
		WorldRenderEvents.BEFORE_TRANSLUCENT.register(BlockHighlight::render);

		AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
			if (world.isClientSide() && !player.isSpectator()) hit(Minecraft.getInstance(), entity);
			return InteractionResult.PASS;
		});

		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (!(screen instanceof AbstractContainerScreen<?> inv)) return;
			ScreenMouseEvents.allowMouseScroll(screen).register((s, mx, my, dx, dy) -> {
				Slot slot = ((SlotAccessor) inv).frost$slot();
				if (!Module.SCROLLER.on() || slot == null || !slot.hasItem() || mc.player == null || mc.gameMode == null) return true;
				mc.gameMode.handleInventoryMouseClick(inv.getMenu().containerId, slot.index, 0, ClickType.QUICK_MOVE, mc.player);
				return false;
			});
		});
		Discord.start();
	}

	private static KeyMapping key(String name, int code, KeyMapping.Category cat) {
		return KeyBindingHelper.registerKeyBinding(new KeyMapping("key.frostvisuals." + name, InputConstants.Type.KEYSYM, code, cat));
	}

	private void tick(Minecraft mc) {
		while (menu.consumeClick()) mc.setScreen(new MenuScreen());

		boolean zooming = Module.ZOOM.on() && zoom.isDown() && mc.screen == null;
		if (zooming && savedFov < 0) {
			savedFov = mc.options.fov().get();
			mc.options.fov().set(30);
		} else if (!zooming && savedFov >= 0) {
			mc.options.fov().set(savedFov);
			savedFov = -1;
		}

		macros(mc);
		Hud.sample(mc);

		if (Module.WALK.on() && mc.screen == null) {
			mc.options.keyUp.setDown(true);
			walking = true;
		} else if (walking) {
			mc.options.keyUp.setDown(false);
			walking = false;
		}
		if (Module.MENU.on() && mc.screen != null && mc.screen.getClass() == TitleScreen.class && !FrostTitle.vanilla) {
			mc.setScreen(new FrostTitle());
		}
		if (mc.player == null || mc.level == null || mc.isPaused()) {
			ticks = 0;
			return;
		}
		ticks++;
		effects(mc);
		if (Module.RESPAWN.on() && mc.screen instanceof DeathScreen && ticks % 20 == 0) mc.player.respawn();
		if (Module.SPRINT.on() && mc.screen == null && mc.options.keyUp.isDown() && !mc.player.isShiftKeyDown()) mc.player.setSprinting(true);
		if (Module.CLICKER.on() && mc.screen == null && mc.options.keyAttack.isDown()
				&& ticks % Math.max(1, 20 / Config.number(config.clicks, 8, 1, 20)) == 0) {
			KeyMapping.click(KeyBindingHelper.getBoundKeyOf(mc.options.keyAttack));
		}
		if (Module.AUTOCMD.on() && ticks % (20 * Config.number(config.autoSeconds, 60, 5, 3600)) == 0) say(mc, config.autoCommand);

		if (Module.FULLBRIGHT.on()) {
			if (bright || !mc.player.hasEffect(MobEffects.NIGHT_VISION)) {
				mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false));
				bright = true;
			}
		} else if (bright) {
			mc.player.removeEffect(MobEffects.NIGHT_VISION);
			bright = false;
		}

		if (Module.SNOW.on()) {
			RandomSource r = mc.player.getRandom();
			for (int i = 0; i < 3; i++) {
				mc.level.addParticle(ParticleTypes.SNOWFLAKE, mc.player.getX() + (r.nextDouble() - 0.5) * 20,
						mc.player.getY() + 2 + r.nextDouble() * 6, mc.player.getZ() + (r.nextDouble() - 0.5) * 20, 0, -0.05, 0);
			}
		}
	}

	static String version() {
		return FabricLoader.getInstance().getModContainer("frostvisuals")
				.map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("1.2.0");
	}

	private void hit(Minecraft mc, Entity e) {
		if (mc.level == null || mc.player == null) return;
		if (e instanceof LivingEntity living) {
			victim = living;
			victimTime = 100;
		}
		if (Module.SHARDS.on()) burst(mc, new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.BLUE_ICE)), e, 25, 0.4);
		if (Module.HIT_SNOW.on()) burst(mc, ParticleTypes.SNOWFLAKE, e, 20, 0.3);
		if (Module.SPARKS.on()) burst(mc, ParticleTypes.END_ROD, e, 10, 0.25);
		if (Module.HITSOUND.on()) mc.player.playSound(SoundEvents.GLASS_BREAK, 0.4f, 1.6f);
	}

	private static void burst(Minecraft mc, ParticleOptions type, Entity e, int count, double speed) {
		RandomSource r = mc.player.getRandom();
		for (int i = 0; i < count; i++) {
			mc.level.addParticle(type, e.getX(), e.getY(0.6), e.getZ(),
					(r.nextDouble() - 0.5) * speed, (r.nextDouble() - 0.3) * speed, (r.nextDouble() - 0.5) * speed);
		}
	}

	private static void ring(Minecraft mc, ParticleOptions type, double x, double y, double z, double radius, int count) {
		for (int i = 0; i < count; i++) {
			double a = Math.PI * 2 * i / count;
			mc.level.addParticle(type, x + Math.cos(a) * radius, y, z + Math.sin(a) * radius, 0, 0, 0);
		}
	}

	private void effects(Minecraft mc) {
		var p = mc.player;
		if (victim != null && (--victimTime <= 0 || victim.level() != mc.level)) victim = null;
		if (victim != null && victim.isDeadOrDying()) {
			if (Module.KILL.on()) burst(mc, ParticleTypes.END_ROD, victim, 60, 0.5);
			victim = null;
		}
		if (victim != null && Module.RING.on() && ticks % 4 == 0) {
			ring(mc, ParticleTypes.END_ROD, victim.getX(), victim.getY(0.5), victim.getZ(), victim.getBbWidth(), 10);
		}
		boolean moved = p.getX() != p.xOld || p.getZ() != p.zOld;
		if (Module.TRAIL.on() && moved) mc.level.addParticle(ParticleTypes.SNOWFLAKE, p.getX(), p.getY() + 0.1, p.getZ(), 0, 0, 0);
		if (Module.JUMP.on() && wasGround && !p.onGround() && p.getDeltaMovement().y > 0) {
			ring(mc, ParticleTypes.SNOWFLAKE, p.getX(), p.yOld + 0.05, p.getZ(), 0.8, 20);
		}
		wasGround = p.onGround();
		if (Module.HALO.on() && !mc.options.getCameraType().isFirstPerson() && ticks % 5 == 0) {
			ring(mc, ParticleTypes.END_ROD, p.getX(), p.getY() + p.getBbHeight() + 0.25, p.getZ(), 0.35, 8);
		}
		if (p.isDeadOrDying() && !wasDead && Module.DEATH.on()) {
			p.displayClientMessage(Component.literal(String.format("❄ Вы погибли: %.0f %.0f %.0f", p.getX(), p.getY(), p.getZ())), false);
		}
		wasDead = p.isDeadOrDying();
	}

	static boolean pressed(Minecraft mc, int key) {
		long window = mc.getWindow().handle();
		if (key >= 0) return GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
		return key <= -100 && GLFW.glfwGetMouseButton(window, -100 - key) == GLFW.GLFW_PRESS;
	}

	private void macros(Minecraft mc) {
		for (int i = 0; i < config.macros.size(); i++) {
			Config.Macro m = config.macros.get(i);
			if (!pressed(mc, m.key)) held.remove(i);
			else if (held.add(i) && mc.screen == null && m.on && Module.MACROS.on()) say(mc, m.text);
		}
	}

	private static void say(Minecraft mc, String text) {
		if (mc.player == null || text.isBlank()) return;
		if (text.startsWith("/")) mc.player.connection.sendCommand(text.substring(1));
		else mc.player.connection.sendChat(text);
	}
}
