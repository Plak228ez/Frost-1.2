package frost.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class BlockHighlight {
	static void render(WorldRenderContext context) {
		Minecraft mc = Minecraft.getInstance();
		if (!Module.BLOCK.on() || mc.level == null || mc.options.hideGui) return;
		if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) return;

		BlockPos pos = hit.getBlockPos();
		Vec3 camera = context.worldState().cameraRenderState.pos;
		PoseStack matrices = context.matrices();
		matrices.pushPose();
		matrices.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
		box(matrices.last().pose(), context.consumers().getBuffer(RenderTypes.debugFilledBox()), 0x508FE3FF);
		matrices.popPose();
	}

	private static void box(Matrix4f p, VertexConsumer v, int color) {
		float x0 = -0.003f, y0 = -0.003f, z0 = -0.003f, x1 = 1.003f, y1 = 1.003f, z1 = 1.003f;
		v.addVertex(p, x0, y0, z0).setColor(color);
		v.addVertex(p, x1, y0, z0).setColor(color);
		v.addVertex(p, x1, y1, z0).setColor(color);
		v.addVertex(p, x0, y1, z0).setColor(color);
		v.addVertex(p, x1, y0, z1).setColor(color);
		v.addVertex(p, x0, y0, z1).setColor(color);
		v.addVertex(p, x0, y1, z1).setColor(color);
		v.addVertex(p, x1, y1, z1).setColor(color);
		v.addVertex(p, x0, y0, z1).setColor(color);
		v.addVertex(p, x0, y0, z0).setColor(color);
		v.addVertex(p, x0, y1, z0).setColor(color);
		v.addVertex(p, x0, y1, z1).setColor(color);
		v.addVertex(p, x1, y0, z0).setColor(color);
		v.addVertex(p, x1, y0, z1).setColor(color);
		v.addVertex(p, x1, y1, z1).setColor(color);
		v.addVertex(p, x1, y1, z0).setColor(color);
		v.addVertex(p, x0, y1, z0).setColor(color);
		v.addVertex(p, x1, y1, z0).setColor(color);
		v.addVertex(p, x1, y1, z1).setColor(color);
		v.addVertex(p, x0, y1, z1).setColor(color);
		v.addVertex(p, x0, y0, z1).setColor(color);
		v.addVertex(p, x1, y0, z1).setColor(color);
		v.addVertex(p, x1, y0, z0).setColor(color);
		v.addVertex(p, x0, y0, z0).setColor(color);
	}
}
