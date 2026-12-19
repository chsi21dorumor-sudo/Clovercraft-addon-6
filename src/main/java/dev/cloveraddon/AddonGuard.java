package dev.cloveraddon;

import dev.clovercraft.combat.CombatServer;
import java.lang.reflect.Field;

/** Sets Clover Craft's guard-break / guard-pierce multipliers around a hit, exactly like the base mod's own magic does. */
final class AddonGuard {
   private static Field breakF;
   private static Field pierceF;

   static {
      try {
         breakF = CombatServer.class.getDeclaredField("guardBreak");
         pierceF = CombatServer.class.getDeclaredField("guardPierce");
         breakF.setAccessible(true);
         pierceF.setAccessible(true);
      } catch (Exception e) {
         breakF = null;
         pierceF = null;
         System.err.println("[cloveraddon] guard-break unavailable: " + e);
      }
   }

   private AddonGuard() {
   }

   static void set(float guardBreak, float pierce) {
      if (breakF == null) {
         return;
      }

      try {
         breakF.setFloat(null, guardBreak);
         pierceF.setFloat(null, pierce);
      } catch (Exception ignored) {
      }
   }

   static void reset() {
      set(1.0F, 0.0F);
   }
}
