package dev.moto.motorcycle;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class MotorcycleMod implements ModInitializer {
	public static final String MOD_ID = "motorcycle";

	public static final EntityType<MotorcycleEntity> MOTORCYCLE = Registry.register(
		Registries.ENTITY_TYPE, id("motorcycle"),
		EntityType.Builder.create(MotorcycleEntity::new, SpawnGroup.MISC)
			.dimensions(0.8F, 1.1F)
			.maxTrackingRange(10)
			.trackingTickInterval(1)
			.build("motorcycle"));
	public static final Item MOTORCYCLE_ITEM = Registry.register(Registries.ITEM, id("motorcycle"), new MotorcycleItem(new Item.Settings().maxCount(1)));
	public static final Item FUEL_CAN = Registry.register(Registries.ITEM, id("fuel_can"), new Item(new Item.Settings().maxCount(16)));

	private static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		Registry.register(Registries.ITEM_GROUP, id("motorcycle"), FabricItemGroup.builder()
			.displayName(Text.translatable("itemGroup.motorcycle"))
			.icon(() -> new ItemStack(MOTORCYCLE_ITEM))
			.entries((context, entries) -> {
				entries.add(MOTORCYCLE_ITEM);
				entries.add(FUEL_CAN);
			})
			.build());

		PayloadTypeRegistry.playC2S().register(ShiftPayload.ID, ShiftPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ShiftPayload.ID, (payload, context) -> {
			var player = context.player();
			if (player.getVehicle() instanceof MotorcycleEntity bike && bike.getControllingPassenger() == player) {
				bike.shift(payload.delta());
			}
		});
	}
}
