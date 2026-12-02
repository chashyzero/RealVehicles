package dev.moto.motorcycle.client;

import dev.moto.motorcycle.MotorcycleEntity;
import dev.moto.motorcycle.MotorcycleMod;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

public class MotorcycleRenderer extends EntityRenderer<MotorcycleEntity> {
	private static final Identifier TEXTURE = Identifier.of(MotorcycleMod.MOD_ID, "textures/entity/motorcycle.png");
	private final MotorcycleModel model;

	public MotorcycleRenderer(EntityRendererFactory.Context context) {
		super(context);
		this.model = new MotorcycleModel(context.getPart(MotorcycleModel.LAYER));
		this.shadowRadius = 0.6F;
	}

	@Override
	public Identifier getTexture(MotorcycleEntity entity) {
		return TEXTURE;
	}

	@Override
	public void render(MotorcycleEntity entity, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
		super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
		matrices.push();
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - yaw));
		matrices.scale(-1.0F, -1.0F, 1.0F);
		matrices.translate(0.0F, -1.501F, 0.0F);
		this.model.pose(
			MathHelper.lerp(tickDelta, entity.wheelRotO, entity.wheelRot),
			entity.getSteer(),
			MathHelper.lerp(tickDelta, entity.leanO, entity.lean),
			entity.isEngineOn() && entity.getControllingPassenger() != null,
			entity.age + tickDelta);
		VertexConsumer consumer = vertexConsumers.getBuffer(this.model.getLayer(TEXTURE));
		this.model.render(matrices, consumer, light, OverlayTexture.DEFAULT_UV, -1);
		matrices.pop();
	}
}
