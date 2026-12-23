package dev.cloveraddon;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Tells clients about Magna's Soul Chain so they can draw it. */
public final class AddonNet {
   public static final int END = 0;
   public static final int CHAIN = 1;
   public static final int SURGE = 2;
   public static final int ARRAY = 3;

   private AddonNet() {
   }

   /** mode: 0 = chain ends (shatters), 1 = chain, 2 = chain surging (orange), 3 = ground rune array (target unused). */
   public record ChainPayload(int owner, int target, int ticks, int mode, int leash) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<ChainPayload> TYPE = new CustomPacketPayload.Type<>(
         ResourceLocation.fromNamespaceAndPath(CloverAddon.ID, "chain")
      );
      public static final StreamCodec<RegistryFriendlyByteBuf, ChainPayload> CODEC = StreamCodec.composite(
         ByteBufCodecs.VAR_INT, ChainPayload::owner,
         ByteBufCodecs.VAR_INT, ChainPayload::target,
         ByteBufCodecs.VAR_INT, ChainPayload::ticks,
         ByteBufCodecs.VAR_INT, ChainPayload::mode,
         ByteBufCodecs.VAR_INT, ChainPayload::leash,
         ChainPayload::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static void register(RegisterPayloadHandlersEvent event) {
      PayloadRegistrar registrar = event.registrar("1");
      registrar.playToClient(ChainPayload.TYPE, ChainPayload.CODEC, (payload, ctx) -> ctx.enqueueWork(() -> AddonClientHooks.chain(payload)));
   }

   public static void send(ServerPlayer owner, LivingEntity target, int ticks, int mode, int leash) {
      PacketDistributor.sendToPlayersTrackingEntityAndSelf(
         owner, new ChainPayload(owner.getId(), target == null ? -1 : target.getId(), ticks, mode, leash)
      );
   }
}
