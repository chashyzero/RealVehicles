package dev.moto.motorcycle;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record ShiftPayload(int delta) implements CustomPayload {
	public static final CustomPayload.Id<ShiftPayload> ID = new CustomPayload.Id<>(Identifier.of(MotorcycleMod.MOD_ID, "shift"));
	public static final PacketCodec<RegistryByteBuf, ShiftPayload> CODEC =
		PacketCodec.tuple(PacketCodecs.VAR_INT, ShiftPayload::delta, ShiftPayload::new);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
