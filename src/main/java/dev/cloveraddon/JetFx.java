package dev.cloveraddon;

import dev.clovercraft.character.CharacterData;
import dev.clovercraft.registry.ModAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Jet exhaust from Sheara's thruster boots while she flies in her armoured forms. */
@EventBusSubscriber(modid = CloverAddon.ID, value = Dist.CLIENT)
public final class JetFx {
   private JetFx() {
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent.Post event) {
      ClientLevel lv = Minecraft.getInstance().level;
      if (lv == null) {
         return;
      }

      for (Player p : lv.players()) {
         CharacterData d = p.getData(ModAttachments.CHARACTER);
         if (d == null || !"sheara".equals(d.character()) || d.form() < 1 || d.flight() <= 0) {
            continue;
         }

         double yaw = Math.toRadians((double)p.yBodyRot);
         Vec3 right = new Vec3(Math.cos(yaw), 0.0, Math.sin(yaw));
         boolean gold = d.form() >= 2;
         for (int side = -1; side <= 1; side += 2) {
            Vec3 at = p.position().add(right.scale(0.16 * (double)side)).add(0.0, 0.08, 0.0);
            lv.addParticle(gold ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y, at.z, 0.0, -0.22, 0.0);
            lv.addParticle(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y - 0.1, at.z, (lv.random.nextDouble() - 0.5) * 0.04, -0.3, (lv.random.nextDouble() - 0.5) * 0.04);
            if (lv.random.nextInt(2) == 0) {
               lv.addParticle(ParticleTypes.CLOUD, at.x, at.y - 0.2, at.z, 0.0, -0.1, 0.0);
            }

            if (lv.random.nextInt(4) == 0) {
               lv.addParticle(ParticleTypes.ELECTRIC_SPARK, at.x, at.y - 0.15, at.z, (lv.random.nextDouble() - 0.5) * 0.2, -0.25, (lv.random.nextDouble() - 0.5) * 0.2);
            }
         }
      }
   }
}
