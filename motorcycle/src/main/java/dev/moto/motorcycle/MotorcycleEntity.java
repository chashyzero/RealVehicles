package dev.moto.motorcycle;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.GameRules;

public class MotorcycleEntity extends Entity {
	public static final float MAX_HEALTH = 40.0F;
	public static final float MAX_FUEL = 100.0F;
	public static final int MAX_GEAR = 5;
	public static final int IDLE_RPM = 1200;
	public static final int MAX_RPM = 8000;
	public static final float KMH_TO_BLOCKS_PER_TICK = 1.0F / 72.0F;
	public static final float WHEEL_RADIUS_BLOCKS = 0.375F;
	private static final float REVERSE_MAX = 8.0F * KMH_TO_BLOCKS_PER_TICK;
	// index = gear + 1: R, N, 1..5
	private static final float[] TOP_KMH = {8.0F, 0.0F, 20.0F, 35.0F, 55.0F, 78.0F, 105.0F};
	private static final float[] ACCEL = {0.02F, 0.0F, 0.035F, 0.024F, 0.016F, 0.011F, 0.008F};

	private static final TrackedData<Float> DATA_SPEED = DataTracker.registerData(MotorcycleEntity.class, TrackedDataHandlerRegistry.FLOAT);
	private static final TrackedData<Float> DATA_STEER = DataTracker.registerData(MotorcycleEntity.class, TrackedDataHandlerRegistry.FLOAT);
	private static final TrackedData<Integer> DATA_GEAR = DataTracker.registerData(MotorcycleEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> DATA_RPM = DataTracker.registerData(MotorcycleEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Float> DATA_FUEL = DataTracker.registerData(MotorcycleEntity.class, TrackedDataHandlerRegistry.FLOAT);
	private static final TrackedData<Float> DATA_HEALTH = DataTracker.registerData(MotorcycleEntity.class, TrackedDataHandlerRegistry.FLOAT);

	private float steerSmooth;
	private float rpmSmooth = IDLE_RPM;
	private float fuelExact = 20.0F;
	private float turnDelta;
	private final int[] turnAppliedTick = {-1, -1};

	private int lerpSteps;
	private double lerpX;
	private double lerpY;
	private double lerpZ;
	private float lerpYaw;
	private float lerpPitch;

	public float wheelRot;
	public float wheelRotO;
	public float lean;
	public float leanO;

	public MotorcycleEntity(EntityType<? extends MotorcycleEntity> type, World world) {
		super(type, world);
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
		builder.add(DATA_SPEED, 0.0F);
		builder.add(DATA_STEER, 0.0F);
		builder.add(DATA_GEAR, 0);
		builder.add(DATA_RPM, 0);
		builder.add(DATA_FUEL, 20.0F);
		builder.add(DATA_HEALTH, MAX_HEALTH);
	}

	public float getSpeed() {
		return this.dataTracker.get(DATA_SPEED);
	}

	public float getSteer() {
		return this.dataTracker.get(DATA_STEER);
	}

	public int getGear() {
		return this.dataTracker.get(DATA_GEAR);
	}

	public int getRpm() {
		return this.dataTracker.get(DATA_RPM);
	}

	public float getFuel() {
		return this.dataTracker.get(DATA_FUEL);
	}

	public float getHealth() {
		return this.dataTracker.get(DATA_HEALTH);
	}

	public boolean isEngineOn() {
		return this.getRpm() > 0;
	}

	public boolean isDamaged() {
		return this.getHealth() <= MAX_HEALTH * 0.25F;
	}

	private void setHealth(float health) {
		this.dataTracker.set(DATA_HEALTH, MathHelper.clamp(health, 0.0F, MAX_HEALTH));
	}

	private void setFuel(float fuel) {
		this.fuelExact = MathHelper.clamp(fuel, 0.0F, MAX_FUEL);
		float rounded = Math.round(this.fuelExact * 10.0F) / 10.0F;
		if (rounded != this.getFuel()) {
			this.dataTracker.set(DATA_FUEL, rounded);
		}
	}

	public void shift(int delta) {
		int gear = MathHelper.clamp(this.getGear() + Integer.signum(delta), -1, MAX_GEAR);
		if (gear != this.getGear()) {
			this.dataTracker.set(DATA_GEAR, gear);
			this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.NEUTRAL, 0.3F, 1.4F);
		}
	}

	public static float topSpeed(int gear) {
		return TOP_KMH[gear + 1] * KMH_TO_BLOCKS_PER_TICK;
	}

	@Override
	public boolean isLogicalSideForUpdatingMovement() {
		return !this.getWorld().isClient;
	}

	@Override
	public void updateTrackedPositionAndAngles(double x, double y, double z, float yaw, float pitch, int interpolationSteps) {
		this.lerpX = x;
		this.lerpY = y;
		this.lerpZ = z;
		this.lerpYaw = yaw;
		this.lerpPitch = pitch;
		this.lerpSteps = Math.max(interpolationSteps, 3);
	}

	private void tickLerp() {
		if (this.lerpSteps <= 0) {
			return;
		}
		double s = this.lerpSteps;
		double nx = this.getX() + (this.lerpX - this.getX()) / s;
		double ny = this.getY() + (this.lerpY - this.getY()) / s;
		double nz = this.getZ() + (this.lerpZ - this.getZ()) / s;
		float yaw = this.getYaw() + (float) MathHelper.wrapDegrees(this.lerpYaw - this.getYaw()) / (float) s;
		float pitch = this.getPitch() + (this.lerpPitch - this.getPitch()) / (float) s;
		this.lerpSteps--;
		this.setPosition(nx, ny, nz);
		this.setRotation(yaw, pitch);
	}

	@Override
	public float getStepHeight() {
		return 1.0F;
	}

	@Override
	public boolean canHit() {
		return !this.isRemoved();
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected Entity.MoveEffect getMoveEffect() {
		return Entity.MoveEffect.NONE;
	}

	@Override
	public ItemStack getPickBlockStack() {
		return new ItemStack(MotorcycleMod.MOTORCYCLE_ITEM);
	}

	@Override
	protected boolean canAddPassenger(Entity passenger) {
		return this.getPassengerList().size() < 2;
	}

	@Override
	public LivingEntity getControllingPassenger() {
		return this.getFirstPassenger() instanceof PlayerEntity player ? player : null;
	}

	@Override
	protected Vec3d getPassengerAttachmentPos(Entity passenger, EntityDimensions dimensions, float scaleFactor) {
		boolean driver = this.getPassengerList().indexOf(passenger) <= 0;
		double back = driver ? -0.28 : -0.69;
		double height = driver ? 0.88 : 0.97;
		return new Vec3d(0.0, height, back).rotateY(-this.getYaw() * (float) (Math.PI / 180.0));
	}

	@Override
	public Vec3d updatePassengerForDismount(LivingEntity passenger) {
		float yaw = this.getYaw() * (float) (Math.PI / 180.0);
		return this.getPos().add(MathHelper.cos(yaw) * 0.9, 0.0, MathHelper.sin(yaw) * 0.9);
	}

	@Override
	protected void updatePassengerPosition(Entity passenger, Entity.PositionUpdater positionUpdater) {
		super.updatePassengerPosition(passenger, positionUpdater);
		int index = Math.max(0, Math.min(this.getPassengerList().indexOf(passenger), 1));
		if (passenger.isLogicalSideForUpdatingMovement() && this.turnAppliedTick[index] != this.age) {
			this.turnAppliedTick[index] = this.age;
			passenger.setYaw(passenger.getYaw() + this.turnDelta);
			passenger.setHeadYaw(passenger.getHeadYaw() + this.turnDelta);
		}
		this.clampRotation(passenger);
	}

	@Override
	public void onPassengerLookAround(Entity passenger) {
		passenger.prevYaw += this.clampRotation(passenger);
	}

	private float clampRotation(Entity passenger) {
		passenger.setBodyYaw(this.getYaw());
		float delta = MathHelper.wrapDegrees(passenger.getYaw() - this.getYaw());
		float clamped = MathHelper.clamp(delta, -105.0F, 105.0F);
		passenger.setYaw(passenger.getYaw() + clamped - delta);
		passenger.setHeadYaw(passenger.getYaw());
		return clamped - delta;
	}

	@Override
	public boolean damage(DamageSource source, float amount) {
		if (this.getWorld().isClient || this.isRemoved() || this.isInvulnerableTo(source)) {
			return false;
		}
		if (source.getAttacker() != null && this.getPassengerList().contains(source.getAttacker())) {
			return false;
		}
		if (source.getAttacker() instanceof PlayerEntity player && player.getAbilities().creativeMode) {
			this.discard();
			return true;
		}
		this.scheduleVelocityUpdate();
		this.damageBike(amount);
		return true;
	}

	private void damageBike(float amount) {
		if (amount <= 0.0F || this.isRemoved() || !(this.getWorld() instanceof ServerWorld world)) {
			return;
		}
		this.setHealth(this.getHealth() - amount);
		world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENTITY_IRON_GOLEM_DAMAGE, SoundCategory.NEUTRAL, 0.6F, 1.2F);
		if (this.getHealth() <= 0.0F) {
			this.kill();
			if (world.getGameRules().getBoolean(GameRules.DO_ENTITY_DROPS)) {
				this.dropStack(new ItemStack(MotorcycleMod.MOTORCYCLE_ITEM));
			}
		}
	}

	@Override
	public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource source) {
		if (fallDistance > 3.0F) {
			this.damageBike((fallDistance - 3.0F) * damageMultiplier);
		}
		return super.handleFallDamage(fallDistance, damageMultiplier, source);
	}

	@Override
	public ActionResult interact(PlayerEntity player, Hand hand) {
		ItemStack stack = player.getStackInHand(hand);
		float fuelAdd = fuelValue(stack);
		if (fuelAdd > 0.0F && this.getFuel() < MAX_FUEL) {
			if (!this.getWorld().isClient) {
				this.setFuel(this.fuelExact + fuelAdd);
				this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ITEM_BUCKET_EMPTY, SoundCategory.NEUTRAL, 0.8F, 1.0F);
				if (!player.getAbilities().creativeMode) {
					if (stack.isOf(Items.LAVA_BUCKET)) {
						player.setStackInHand(hand, new ItemStack(Items.BUCKET));
					} else {
						stack.decrement(1);
					}
				}
			}
			return ActionResult.SUCCESS;
		}
		if (stack.isOf(Items.IRON_INGOT) && this.getHealth() < MAX_HEALTH) {
			if (!this.getWorld().isClient) {
				this.setHealth(this.getHealth() + 10.0F);
				this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BLOCK_ANVIL_USE, SoundCategory.NEUTRAL, 0.5F, 1.5F);
				stack.decrementUnlessCreative(1, player);
			}
			return ActionResult.SUCCESS;
		}
		if (player.shouldCancelInteraction() || this.getPassengerList().size() >= 2) {
			return ActionResult.PASS;
		}
		if (this.getWorld().isClient) {
			return ActionResult.SUCCESS;
		}
		return player.startRiding(this) ? ActionResult.SUCCESS : ActionResult.PASS;
	}

	private static float fuelValue(ItemStack stack) {
		if (stack.isOf(MotorcycleMod.FUEL_CAN)) {
			return 50.0F;
		}
		if (stack.isOf(Items.COAL) || stack.isOf(Items.CHARCOAL)) {
			return 15.0F;
		}
		if (stack.isOf(Items.LAVA_BUCKET)) {
			return 100.0F;
		}
		return 0.0F;
	}

	@Override
	public void tick() {
		if (this.getWorld().isClient) {
			this.tickLerp();
		}
		super.tick();
		if (this.getWorld().isClient) {
			this.clientTick();
		} else {
			this.serverTick();
		}
		this.turnDelta = MathHelper.wrapDegrees(this.getYaw() - this.prevYaw);
	}

	private void serverTick() {
		LivingEntity controller = this.getControllingPassenger();
		boolean hasDriver = controller != null;
		float forwardIn = hasDriver ? controller.forwardSpeed : 0.0F;
		float sideIn = hasDriver ? controller.sidewaysSpeed : 0.0F;
		int gear = this.getGear();
		float speed = this.getSpeed();
		boolean engineOn = hasDriver && this.fuelExact > 0.0F;
		boolean throttle = engineOn && forwardIn > 0.1F;
		boolean brake = engineOn && forwardIn < -0.1F;
		float top = topSpeed(gear) * (this.isDamaged() ? 0.6F : 1.0F);

		if (!engineOn) {
			speed *= hasDriver ? 0.985F : 0.9F;
		} else if (brake) {
			if (speed > 0.02F) {
				speed -= 0.07F;
			} else {
				speed = Math.max(-REVERSE_MAX, speed - 0.02F);
			}
		} else if (throttle && gear >= 1) {
			if (speed < top) {
				speed = Math.min(top, speed + ACCEL[gear + 1] * Math.max(0.1F, 1.1F - speed / top));
			} else {
				speed -= 0.03F;
			}
		} else if (throttle && gear == -1) {
			speed = speed > 0.02F ? speed - 0.07F : Math.max(-REVERSE_MAX, speed - 0.03F);
		} else {
			speed *= gear >= 1 ? 0.975F : 0.985F;
			if (speed < 0.0F) {
				speed *= 0.9F;
			}
			if (gear >= 1 && speed > top) {
				speed -= 0.03F;
			}
		}
		if (Math.abs(speed) < 0.003F) {
			speed = 0.0F;
		}

		float steerTarget = sideIn < -0.1F ? 1.0F : sideIn > 0.1F ? -1.0F : 0.0F;
		this.steerSmooth += (steerTarget - this.steerSmooth) * 0.25F;
		if (Math.abs(this.steerSmooth) < 0.01F) {
			this.steerSmooth = 0.0F;
		}
		if (Math.abs(this.steerSmooth - this.getSteer()) > 0.02F || (this.steerSmooth == 0.0F && this.getSteer() != 0.0F)) {
			this.dataTracker.set(DATA_STEER, this.steerSmooth);
		}

		float abs = Math.abs(speed);
		if (abs > 0.01F) {
			float turn = this.steerSmooth * 4.5F * Math.min(1.0F, abs / 0.3F) / (1.0F + abs * 1.5F);
			this.setYaw(this.getYaw() + Math.signum(speed) * turn);
		}

		float yaw = this.getYaw() * (float) (Math.PI / 180.0);
		Vec3d motion = this.getVelocity();
		double dy = this.isOnGround() ? -0.08 : (motion.y - 0.08) * 0.98;
		if (this.isTouchingWater()) {
			speed *= 0.9F;
			dy = dy * 0.8 + 0.02;
		}
		this.setVelocity(-MathHelper.sin(yaw) * speed, dy, MathHelper.cos(yaw) * speed);
		this.move(MovementType.SELF, this.getVelocity());
		if (this.horizontalCollision && abs > 0.35F) {
			this.damageBike((abs - 0.35F) * 30.0F);
			speed = 0.0F;
		} else if (this.horizontalCollision && abs > 0.05F) {
			speed *= 0.5F;
		}
		if (this.verticalCollision) {
			this.setVelocity(this.getVelocity().multiply(1.0, 0.0, 1.0));
		}
		if (this.isRemoved()) {
			return;
		}

		if (speed != this.getSpeed()) {
			this.dataTracker.set(DATA_SPEED, speed);
		}

		if (engineOn) {
			float use = 0.0008F;
			if (throttle) {
				use += 0.0025F * (1.0F + 0.5F * Math.max(gear, 0));
			}
			this.setFuel(this.fuelExact - use);
		}

		float rpmTarget;
		if (!engineOn) {
			rpmTarget = 0.0F;
		} else if (gear == 0) {
			rpmTarget = throttle ? 6000.0F : IDLE_RPM;
		} else {
			float t = Math.abs(topSpeed(gear));
			rpmTarget = IDLE_RPM + Math.min(1.0F, abs / t) * (MAX_RPM - IDLE_RPM - 1000);
			if (throttle) {
				rpmTarget = Math.min(MAX_RPM, rpmTarget + 600.0F);
			}
		}
		this.rpmSmooth += (rpmTarget - this.rpmSmooth) * (rpmTarget == 0.0F ? 0.5F : 0.3F);
		int rpm = rpmTarget == 0.0F && this.rpmSmooth < 100.0F ? 0 : Math.round(this.rpmSmooth / 50.0F) * 50;
		if (rpm != this.getRpm()) {
			this.dataTracker.set(DATA_RPM, rpm);
		}
	}

	private void clientTick() {
		float speed = this.getSpeed();
		this.wheelRotO = this.wheelRot;
		this.wheelRot += speed / WHEEL_RADIUS_BLOCKS;
		this.leanO = this.lean;
		float target = this.getSteer() * MathHelper.clamp(Math.abs(speed) / 0.6F, 0.0F, 1.0F) * 0.4F;
		this.lean += (target - this.lean) * 0.2F;

		if (!this.isEngineOn()) {
			return;
		}
		float yaw = this.getYaw() * (float) (Math.PI / 180.0);
		double fx = -MathHelper.sin(yaw);
		double fz = MathHelper.cos(yaw);
		double rx = -MathHelper.cos(yaw);
		double rz = -MathHelper.sin(yaw);
		World world = this.getWorld();
		if (this.age % 4 == 0) {
			float pitch = 0.5F + this.getRpm() / (float) MAX_RPM;
			world.playSound(this.getX(), this.getY(), this.getZ(), SoundEvents.BLOCK_PISTON_CONTRACT, SoundCategory.NEUTRAL, 0.25F, pitch, false);
		}
		if (this.age % 2 == 0 && (Math.abs(speed) > 0.02F || this.random.nextInt(3) == 0)) {
			double ex = this.getX() - fx * 1.06 + rx * 0.28;
			double ez = this.getZ() - fz * 1.06 + rz * 0.28;
			world.addParticle(ParticleTypes.SMOKE, ex, this.getY() + 0.45, ez, -fx * 0.03, 0.01, -fz * 0.03);
		}
		if (this.isDamaged() && this.age % 3 == 0) {
			world.addParticle(ParticleTypes.LARGE_SMOKE, this.getX() + fx * 0.4, this.getY() + 0.9, this.getZ() + fz * 0.4, 0.0, 0.05, 0.0);
		}
	}

	@Override
	protected void readCustomDataFromNbt(NbtCompound nbt) {
		this.setFuel(nbt.contains("Fuel") ? nbt.getFloat("Fuel") : 20.0F);
		this.setHealth(nbt.contains("Health") ? nbt.getFloat("Health") : MAX_HEALTH);
		this.dataTracker.set(DATA_GEAR, MathHelper.clamp(nbt.getInt("Gear"), -1, MAX_GEAR));
	}

	@Override
	protected void writeCustomDataToNbt(NbtCompound nbt) {
		nbt.putFloat("Fuel", this.fuelExact);
		nbt.putFloat("Health", this.getHealth());
		nbt.putInt("Gear", this.getGear());
	}
}
