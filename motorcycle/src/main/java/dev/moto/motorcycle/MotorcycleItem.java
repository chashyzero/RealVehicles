package dev.moto.motorcycle;

import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;

public class MotorcycleItem extends Item {
	public MotorcycleItem(Item.Settings settings) {
		super(settings);
	}

	@Override
	public ActionResult useOnBlock(ItemUsageContext context) {
		World world = context.getWorld();
		if (world.isClient) {
			return ActionResult.SUCCESS;
		}
		MotorcycleEntity bike = MotorcycleMod.MOTORCYCLE.create(world);
		if (bike == null) {
			return ActionResult.FAIL;
		}
		BlockPos pos = context.getBlockPos().offset(context.getSide());
		Vec3d at = Vec3d.ofBottomCenter(pos);
		bike.setPosition(at.x, at.y, at.z);
		bike.setYaw(context.getPlayerYaw());
		if (!world.isSpaceEmpty(bike)) {
			return ActionResult.FAIL;
		}
		world.spawnEntity(bike);
		world.emitGameEvent(context.getPlayer(), GameEvent.ENTITY_PLACE, at);
		context.getStack().decrementUnlessCreative(1, context.getPlayer());
		return ActionResult.SUCCESS;
	}
}
