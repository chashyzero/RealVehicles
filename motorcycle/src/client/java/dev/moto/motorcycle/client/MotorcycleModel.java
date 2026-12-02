package dev.moto.motorcycle.client;

import dev.moto.motorcycle.MotorcycleMod;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/** Front is -Z, entity right is -X, ground is y=24. Body children use y = -height above ground. */
public class MotorcycleModel extends Model {
	public static final EntityModelLayer LAYER = new EntityModelLayer(Identifier.of(MotorcycleMod.MOD_ID, "motorcycle"), "main");

	private static final int BLACK = 0, CHROME = 24, TIRE = 48, FRAME = 72, RED = 96, LAMP = 104, GLASS = 112;

	private final ModelPart root;
	private final ModelPart body;
	private final ModelPart steer;
	private final ModelPart frontWheel;
	private final ModelPart rearWheel;

	public MotorcycleModel(ModelPart root) {
		super(RenderLayer::getEntityCutout);
		this.root = root;
		this.body = root.getChild("body");
		this.steer = this.body.getChild("steer");
		this.frontWheel = this.steer.getChild("front_wheel");
		this.rearWheel = this.body.getChild("rear_wheel");
	}

	private static void box(ModelPartData p, String name, int v, float x, float y, float z, float w, float h, float d) {
		p.addChild(name, ModelPartBuilder.create().uv(0, v).cuboid(x, y, z, w, h, d), ModelTransform.NONE);
	}

	private static void rotBox(ModelPartData p, String name, int v, float x, float y, float z, float w, float h, float d, float xRot) {
		p.addChild(name, ModelPartBuilder.create().uv(0, v).cuboid(x, y, z, w, h, d), ModelTransform.rotation(xRot, 0.0F, 0.0F));
	}

	private static void wheel(ModelPartData parent, String name, float x, float y, float z) {
		ModelPartData w = parent.addChild(name, ModelPartBuilder.create(), ModelTransform.pivot(x, y, z));
		for (int k = 0; k < 8; k++) {
			rotBox(w, "tire" + k, TIRE, -1.5F, -6.0F, -2.5F, 3, 2, 5, k * (float) (Math.PI / 4));
		}
		for (int k = 0; k < 4; k++) {
			rotBox(w, "spoke" + k, CHROME, -0.5F, -4.0F, -0.5F, 1, 8, 1, k * (float) (Math.PI / 4));
		}
		box(w, "hub", CHROME, -1.5F, -1.5F, -1.5F, 3, 3, 3);
	}

	public static TexturedModelData createLayer() {
		ModelData mesh = new ModelData();
		ModelPartData body = mesh.getRoot().addChild("body", ModelPartBuilder.create(), ModelTransform.pivot(0, 24, 0));

		box(body, "crankcase", CHROME, -3, -11, -1, 6, 6, 8);
		box(body, "cylinder", CHROME, -2.5F, -15, -6, 5, 10, 5);
		box(body, "fin1", CHROME, -3.5F, -14, -6.5F, 7, 1, 6);
		box(body, "fin2", CHROME, -3.5F, -12, -6.5F, 7, 1, 6);
		box(body, "fin3", CHROME, -3.5F, -10, -6.5F, 7, 1, 6);
		box(body, "tank", BLACK, -3.5F, -18, -8, 7, 5, 10);
		box(body, "cover_l", BLACK, 3, -12, 1, 1.5F, 5, 7);
		box(body, "cover_r", BLACK, -4.5F, -12, 1, 1.5F, 5, 7);
		box(body, "seat", BLACK, -3, -14, 1, 6, 2, 7);
		box(body, "seat_step", BLACK, -2.5F, -15.5F, 8, 5, 2, 6);
		box(body, "rear_fender", BLACK, -2.5F, -13, 9, 5, 1, 9);

		box(body, "downtube", FRAME, -1, -15, -9, 2, 11, 2);
		box(body, "lower_rail", FRAME, -1, -4, -9, 2, 1, 18);
		box(body, "swing_l", FRAME, 1.5F, -7, 6, 1, 1.5F, 6.5F);
		box(body, "swing_r", FRAME, -2.5F, -7, 6, 1, 1.5F, 6.5F);

		box(body, "exh_stub", CHROME, -4.5F, -12, -6, 2, 1.5F, 1.5F);
		box(body, "exh_down", CHROME, -4.5F, -12, -6, 1.5F, 5, 1.5F);
		box(body, "exh_pipe", CHROME, -4.5F, -8, -6, 1.5F, 1.5F, 8);
		box(body, "muffler", CHROME, -5, -8.5F, 2, 2.5F, 2.5F, 16);

		box(body, "rack", CHROME, -3, -16.5F, 14, 6, 1, 5);
		box(body, "rack_bar", CHROME, -3, -17.5F, 18.5F, 6, 1, 0.5F);
		box(body, "rack_l", CHROME, 2.7F, -17.5F, 14, 0.5F, 1, 5);
		box(body, "rack_r", CHROME, -3.2F, -17.5F, 14, 0.5F, 1, 5);
		box(body, "rack_post", CHROME, -0.5F, -16, 16, 1, 3, 1);
		box(body, "tail_light", RED, -1.5F, -15, 19, 3, 1.5F, 1);

		wheel(body, "rear_wheel", 0, -6, 12);

		ModelPartData steer = body.addChild("steer", ModelPartBuilder.create(), ModelTransform.pivot(0, -17, -10));
		float rake = -0.35F;
		steer.addChild("fork_l", ModelPartBuilder.create().uv(0, CHROME).cuboid(-0.5F, 0, -0.5F, 1, 12, 1), ModelTransform.of(2.5F, 0, 0, rake, 0, 0));
		steer.addChild("fork_r", ModelPartBuilder.create().uv(0, CHROME).cuboid(-0.5F, 0, -0.5F, 1, 12, 1), ModelTransform.of(-2.5F, 0, 0, rake, 0, 0));
		box(steer, "clamp", FRAME, -3, -1, -1.5F, 6, 1.5F, 3);
		box(steer, "stem", CHROME, -0.5F, -5, -0.5F, 1, 5, 1);
		box(steer, "bar", CHROME, -7, -6, -0.5F, 14, 1, 1);
		box(steer, "riser_l", CHROME, 6, -9, -0.5F, 1, 3, 1);
		box(steer, "riser_r", CHROME, -7, -9, -0.5F, 1, 3, 1);
		box(steer, "grip_l", BLACK, 6, -9.5F, -0.5F, 2.5F, 1, 1);
		box(steer, "grip_r", BLACK, -8.5F, -9.5F, -0.5F, 2.5F, 1, 1);
		box(steer, "stalk_l", CHROME, 7.25F, -14, -0.25F, 0.5F, 4.5F, 0.5F);
		box(steer, "stalk_r", CHROME, -7.75F, -14, -0.25F, 0.5F, 4.5F, 0.5F);
		box(steer, "mirror_l", GLASS, 6.5F, -16, -0.5F, 3, 2, 1);
		box(steer, "mirror_r", GLASS, -9.5F, -16, -0.5F, 3, 2, 1);
		box(steer, "lamp_a", CHROME, -2, -0.5F, -5, 4, 5, 4);
		box(steer, "lamp_b", CHROME, -2.5F, 0, -5, 5, 4, 4);
		box(steer, "lens", LAMP, -1.5F, 0.5F, -5.5F, 3, 3, 0.5F);
		box(steer, "front_fender", BLACK, -2, 3.5F, -10, 4, 1, 10);
		wheel(steer, "front_wheel", 0, 11, -4);

		return TexturedModelData.of(mesh, 128, 128);
	}

	private float wheelRot;
	private float steerIn;
	private float leanIn;
	private boolean vibrate;
	private float age;

	public void pose(float wheelRot, float steer, float lean, boolean vibrate, float age) {
		this.wheelRot = wheelRot;
		this.steerIn = steer;
		this.leanIn = lean;
		this.vibrate = vibrate;
		this.age = age;
	}

	@Override
	public void render(MatrixStack matrices, VertexConsumer vertices, int light, int overlay, int color) {
		this.body.roll = -this.leanIn;
		this.body.pivotX = 0.0F;
		this.body.pivotY = 24.0F;
		if (this.vibrate) {
			this.body.pivotY += (float) Math.sin(this.age * 2.9F) * 0.12F;
			this.body.pivotX += (float) Math.sin(this.age * 3.7F + 1.0F) * 0.1F;
		}
		this.steer.yaw = this.steerIn * 0.5F;
		this.frontWheel.pitch = this.wheelRot;
		this.rearWheel.pitch = this.wheelRot;
		this.root.render(matrices, vertices, light, overlay, color);
	}
}
