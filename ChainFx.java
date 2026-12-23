package dev.cloveraddon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * Draws Magna's Soul Chain the way it looks in the anime: a glowing blue-white chain that grows out of a rune circle
 * on his chest and locks onto a matching circle on the target's chest. It hangs in loose loops when the fighters are
 * close, pulls straight and bright when taut, and blazes orange when it surges. A big rune array is drawn on the ground
 * when the spell is prepared.
 */
@EventBusSubscriber(modid = CloverAddon.ID, value = Dist.CLIENT)
public final class ChainFx {
   private static final class View {
      int owner;
      int target;
      int mode;
      int leash;
      long start;
      long end;
   }

   private static final class Arr {
      long start;
      long end;
      Vec3 at = Vec3.ZERO;
   }

   private static final Map<Integer, View> CHAINS = new HashMap<>();
   private static final Map<Integer, Arr> ARRAYS = new HashMap<>();
   private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);

   private static final int[] BLUE_CORE = {215, 238, 255, 235};
   private static final int[] BLUE_GLOW = {70, 150, 255, 46};
   private static final int[] FIRE_CORE = {255, 232, 190, 235};
   private static final int[] FIRE_GLOW = {255, 110, 20, 52};
   private static final int[] RUNE_BLUE = {150, 205, 255, 200};
   private static final int[] RUNE_FIRE = {255, 150, 60, 200};

   private ChainFx() {
   }

   // ------------------------------------------------------------------ network
   public static void handle(AddonNet.ChainPayload p) {
      ClientLevel lv = Minecraft.getInstance().level;
      if (lv == null) {
         return;
      }

      long now = lv.getGameTime();
      switch (p.mode()) {
         case AddonNet.END -> {
            View v = CHAINS.remove(p.owner());
            if (v != null) {
               shatter(lv, v);
            }
         }
         case AddonNet.CHAIN, AddonNet.SURGE -> {
            View v = CHAINS.get(p.owner());
            if (v == null || v.target != p.target()) {
               v = new View();
               v.start = now;
               CHAINS.put(p.owner(), v);
            }

            if (p.mode() == AddonNet.SURGE && v.mode != AddonNet.SURGE) {
               burst(lv, v);
            }

            v.owner = p.owner();
            v.target = p.target();
            v.mode = p.mode();
            v.leash = Math.max(6, p.leash());
            v.end = now + (long)p.ticks();
         }
         case AddonNet.ARRAY -> {
            Arr a = new Arr();
            a.start = now;
            a.end = now + (long)p.ticks();
            Entity o = lv.getEntity(p.owner());
            a.at = o != null ? o.position() : Vec3.ZERO;
            ARRAYS.put(p.owner(), a);
         }
         default -> {
         }
      }
   }

   // ------------------------------------------------------------------ geometry helpers
   private static Vec3 chest(Entity e, float pt) {
      Vec3 base = e.getPosition(pt);
      double yaw = e instanceof LivingEntity le ? (double)Mth.rotLerp(pt, le.yBodyRotO, le.yBodyRot) : (double)e.getYRot();
      double r = Math.toRadians(yaw);
      return base.add(-Math.sin(r) * 0.28, (double)e.getBbHeight() * 0.68, Math.cos(r) * 0.28);
   }

   private static Vec3 facing(Entity e, float pt) {
      double yaw = e instanceof LivingEntity le ? (double)Mth.rotLerp(pt, le.yBodyRotO, le.yBodyRot) : (double)e.getYRot();
      double r = Math.toRadians(yaw);
      return new Vec3(-Math.sin(r), 0.0, Math.cos(r));
   }

   private static Vec3 perp(Vec3 d) {
      Vec3 ref = Math.abs(d.y) < 0.95 ? UP : new Vec3(1.0, 0.0, 0.0);
      Vec3 p = d.cross(ref);
      return p.lengthSqr() < 1.0E-8 ? new Vec3(1.0, 0.0, 0.0) : p.normalize();
   }

   private static Vec3 norm(Vec3 v) {
      return v.lengthSqr() < 1.0E-10 ? new Vec3(0.0, 0.0, 1.0) : v.normalize();
   }

   private static void vertex(VertexConsumer vc, Matrix4f m, Vec3 p, int[] c) {
      vc.addVertex(m, (float)p.x, (float)p.y, (float)p.z).setColor(c[0], c[1], c[2], c[3]);
   }

   /** A quad drawn with both windings so it is visible from either side. */
   private static void quad(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int[] col) {
      vertex(vc, m, a, col);
      vertex(vc, m, b, col);
      vertex(vc, m, c, col);
      vertex(vc, m, d, col);
      vertex(vc, m, d, col);
      vertex(vc, m, c, col);
      vertex(vc, m, b, col);
      vertex(vc, m, a, col);
   }

   private static void box(VertexConsumer vc, Matrix4f m, Vec3 c, Vec3 a, Vec3 b, Vec3 d, double ha, double hb, double hd, int[] col) {
      Vec3 sa = a.scale(ha);
      Vec3 sb = b.scale(hb);
      Vec3 sd = d.scale(hd);
      Vec3[] v = new Vec3[8];
      for (int i = 0; i < 8; i++) {
         double xa = (i & 1) == 0 ? -1.0 : 1.0;
         double xb = (i & 2) == 0 ? -1.0 : 1.0;
         double xd = (i & 4) == 0 ? -1.0 : 1.0;
         v[i] = c.add(sa.scale(xa)).add(sb.scale(xb)).add(sd.scale(xd));
      }

      quad(vc, m, v[0], v[2], v[6], v[4], col);
      quad(vc, m, v[1], v[3], v[7], v[5], col);
      quad(vc, m, v[0], v[1], v[5], v[4], col);
      quad(vc, m, v[2], v[3], v[7], v[6], col);
      quad(vc, m, v[0], v[1], v[3], v[2], col);
      quad(vc, m, v[4], v[5], v[7], v[6], col);
   }

   /** A thin bar between two points. */
   private static void bar(VertexConsumer vc, Matrix4f m, Vec3 p0, Vec3 p1, double w, int[] col) {
      Vec3 d = p1.subtract(p0);
      double len = d.length();
      if (len < 1.0E-4) {
         return;
      }

      Vec3 a = d.scale(1.0 / len);
      Vec3 b = perp(a);
      Vec3 c = a.cross(b).normalize();
      box(vc, m, p0.add(p1).scale(0.5), a, b, c, len * 0.5, w, w, col);
   }

   private static Vec3 onPlane(Vec3 c, Vec3 rt, Vec3 up, double r, double a) {
      return c.add(rt.scale(Math.cos(a) * r)).add(up.scale(Math.sin(a) * r));
   }

   private static void ring(VertexConsumer vc, Matrix4f m, Vec3 c, Vec3 rt, Vec3 up, double r0, double r1, int seg, double rot, int[] col) {
      for (int i = 0; i < seg; i++) {
         double a0 = rot + Math.PI * 2.0 * (double)i / (double)seg;
         double a1 = rot + Math.PI * 2.0 * (double)(i + 1) / (double)seg;
         quad(vc, m, onPlane(c, rt, up, r0, a0), onPlane(c, rt, up, r1, a0), onPlane(c, rt, up, r1, a1), onPlane(c, rt, up, r0, a1), col);
      }
   }

   private static void flatBar(VertexConsumer vc, Matrix4f m, Vec3 n, Vec3 p0, Vec3 p1, double w, int[] col) {
      Vec3 d = p1.subtract(p0);
      Vec3 side = n.cross(d);
      if (side.lengthSqr() < 1.0E-10) {
         return;
      }

      side = side.normalize().scale(w * 0.5);
      quad(vc, m, p0.add(side), p0.subtract(side), p1.subtract(side), p1.add(side), col);
   }

   /** A magic circle: two rings, a rotating eight-pointed star and a counter-rotating band of runes. */
   private static void rune(VertexConsumer vc, Matrix4f m, Vec3 c, Vec3 rt, Vec3 up, double r, double time, int[] col) {
      Vec3 n = norm(rt.cross(up));
      ring(vc, m, c, rt, up, r * 0.93, r, 56, 0.0, col);
      ring(vc, m, c, rt, up, r * 0.64, r * 0.69, 44, 0.0, col);
      ring(vc, m, c, rt, up, r * 0.16, r * 0.21, 20, time * 0.04, col);
      for (int i = 0; i < 8; i++) {
         double a0 = time * 0.025 + (double)i * Math.PI / 4.0;
         double a1 = time * 0.025 + (double)((i + 3) % 8) * Math.PI / 4.0;
         flatBar(vc, m, n, onPlane(c, rt, up, r * 0.64, a0), onPlane(c, rt, up, r * 0.64, a1), r * 0.035, col);
      }

      for (int i = 0; i < 24; i++) {
         double a = -time * 0.035 + (double)i * Math.PI / 12.0;
         double len = (i % 3 == 0) ? 0.2 : 0.11;
         flatBar(vc, m, n, onPlane(c, rt, up, r * 0.73, a), onPlane(c, rt, up, r * (0.73 + len), a), r * 0.04, col);
      }
   }

   private static Vec3 path(Vec3 a, Vec3 b, double t, double sag, double amp, double time, Vec3 side) {
      double bell = Math.sin(Math.PI * t);
      Vec3 p = a.add(b.subtract(a).scale(t));
      return p.add(0.0, -sag * 4.0 * t * (1.0 - t) + amp * 0.5 * bell * Math.cos(t * 7.0 + time * 0.15), 0.0)
         .add(side.scale(amp * bell * Math.sin(t * 9.0 + time * 0.12)));
   }

   // ------------------------------------------------------------------ rendering
   @SubscribeEvent
   public static void render(RenderLevelStageEvent event) {
      if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      ClientLevel lv = mc.level;
      if (lv == null || CHAINS.isEmpty() && ARRAYS.isEmpty()) {
         return;
      }

      float pt = event.getPartialTick().getGameTimeDeltaPartialTick(false);
      long now = lv.getGameTime();
      double time = (double)now + (double)pt;
      PoseStack ps = event.getPoseStack();
      Vec3 cam = event.getCamera().getPosition();
      ps.pushPose();
      ps.translate(-cam.x, -cam.y, -cam.z);
      Matrix4f m = ps.last().pose();
      MultiBufferSource.BufferSource bs = mc.renderBuffers().bufferSource();
      VertexConsumer vc = bs.getBuffer(RenderType.lightning());

      Iterator<Map.Entry<Integer, Arr>> ai = ARRAYS.entrySet().iterator();
      while (ai.hasNext()) {
         Arr a = ai.next().getValue();
         if (now >= a.end) {
            ai.remove();
            continue;
         }

         double age = (double)(now - a.start) + (double)pt;
         double grow = Math.min(1.0, age / 12.0);
         double eased = 1.0 - (1.0 - grow) * (1.0 - grow);
         double fade = Math.min(1.0, (double)(a.end - now) / 20.0);
         int[] col = {RUNE_BLUE[0], RUNE_BLUE[1], RUNE_BLUE[2], (int)(190.0 * fade)};
         Vec3 c = a.at.add(0.0, 0.06, 0.0);
         Vec3 rt = new Vec3(1.0, 0.0, 0.0);
         Vec3 up = new Vec3(0.0, 0.0, 1.0);
         rune(vc, m, c, rt, up, 5.4 * eased, time, col);
         rune(vc, m, c.add(0.0, 0.01, 0.0), rt, up, 3.1 * eased, -time * 1.3, col);
         ring(vc, m, c, rt, up, 5.55 * eased, 5.7 * eased, 64, 0.0, new int[]{col[0], col[1], col[2], (int)(110.0 * fade)});
      }

      Iterator<Map.Entry<Integer, View>> ci = CHAINS.entrySet().iterator();
      while (ci.hasNext()) {
         View v = ci.next().getValue();
         Entity eo = lv.getEntity(v.owner);
         Entity et = lv.getEntity(v.target);
         if (now >= v.end || eo == null || et == null || !eo.isAlive() || !et.isAlive()) {
            if (now >= v.end || eo == null || et == null) {
               ci.remove();
            }

            continue;
         }

         boolean fire = v.mode == AddonNet.SURGE;
         int[] core = fire ? FIRE_CORE : BLUE_CORE;
         int[] glow = fire ? FIRE_GLOW : BLUE_GLOW;
         int[] runeCol = fire ? RUNE_FIRE : RUNE_BLUE;
         Vec3 a = chest(eo, pt);
         Vec3 b = chest(et, pt);
         double dist = a.distanceTo(b);
         double age = (double)(now - v.start) + (double)pt;
         double prog = Math.min(1.0, age / 6.0);
         double slack = Math.max(0.0, (double)v.leash - dist);
         double taut = Math.max(0.0, Math.min(1.0, (dist - (double)v.leash * 0.75) / ((double)v.leash * 0.25)));
         double sag = Math.min(2.6, slack * 0.2) * (1.0 - taut);
         double amp = Math.min(1.3, slack * 0.1) * (1.0 - taut);
         Vec3 dir = b.subtract(a);
         Vec3 side = norm(new Vec3(-dir.z, 0.0, dir.x));
         if (taut > 0.5) {
            core = new int[]{255, 255, 255, 255};
            glow = new int[]{glow[0], glow[1], glow[2], 80};
         }

         // soul circles on both chests
         Vec3 fa = facing(eo, pt);
         Vec3 fb = facing(et, pt);
         double pulse = 1.0 + 0.06 * Math.sin(time * 0.4);
         rune(vc, m, a.add(fa.scale(0.04)), norm(fa.cross(UP)), UP, 0.4 * pulse * prog, time, runeCol);
         rune(vc, m, b.add(fb.scale(0.04)), norm(fb.cross(UP)), UP, 0.4 * pulse * prog, -time, runeCol);

         // the chain
         int links = Math.max(6, Math.min(72, (int)(dist * 3.0 + slack * 1.2)));
         double linkLen = (dist + slack * 0.6) / (double)links;
         for (int i = 0; i < links; i++) {
            double t = ((double)i + 0.5) / (double)links;
            if (t > prog) {
               break;
            }

            Vec3 pc = path(a, b, t, sag, amp, time, side);
            Vec3 tn = norm(path(a, b, Math.min(1.0, t + 0.012), sag, amp, time, side).subtract(path(a, b, Math.max(0.0, t - 0.012), sag, amp, time, side)));
            Vec3 n1 = perp(tn);
            Vec3 n2 = norm(tn.cross(n1));
            Vec3 u = i % 2 == 0 ? n1 : n2;
            Vec3 w = i % 2 == 0 ? n2 : n1;
            double hl = Math.min(0.2, Math.max(0.1, linkLen * 0.55));
            double hw = 0.085;
            box(vc, m, pc.add(u.scale(hw)), tn, u, w, hl, 0.03, 0.03, core);
            box(vc, m, pc.subtract(u.scale(hw)), tn, u, w, hl, 0.03, 0.03, core);
            box(vc, m, pc.add(tn.scale(hl)), u, tn, w, hw, 0.03, 0.03, core);
            box(vc, m, pc.subtract(tn.scale(hl)), u, tn, w, hw, 0.03, 0.03, core);
            box(vc, m, pc, tn, u, w, hl * 1.1, hw + 0.07, 0.09, glow);
         }

         // thin light threads whipping around the link when it first forms
         if (age < 26.0) {
            double fadeT = 1.0 - age / 26.0;
            int[] thread = {core[0], core[1], core[2], (int)(200.0 * fadeT)};
            Vec3 axis = norm(dir);
            Vec3 ta = perp(axis);
            Vec3 tb = norm(axis.cross(ta));
            for (int k = 0; k < 3; k++) {
               Vec3 prev = null;
               for (int s = 0; s <= 36; s++) {
                  double t = (double)s / 36.0;
                  if (t > Math.min(1.0, prog + 0.15)) {
                     break;
                  }

                  double ang = t * 11.0 + time * 0.45 + (double)k * 2.1;
                  double rad = 0.9 * fadeT * Math.sin(Math.PI * t) + 0.08;
                  Vec3 p = a.add(dir.scale(t)).add(ta.scale(Math.cos(ang) * rad)).add(tb.scale(Math.sin(ang) * rad));
                  if (prev != null) {
                     bar(vc, m, prev, p, 0.012, thread);
                  }

                  prev = p;
               }
            }
         }
      }

      ps.popPose();
      bs.endBatch(RenderType.lightning());
   }

   // ------------------------------------------------------------------ particles
   private static void along(ClientLevel lv, View v, ParticleOptions o, int n) {
      Entity eo = lv.getEntity(v.owner);
      Entity et = lv.getEntity(v.target);
      if (eo == null || et == null) {
         return;
      }

      Vec3 a = chest(eo, 1.0F);
      Vec3 b = chest(et, 1.0F);
      for (int i = 0; i < n; i++) {
         double t = lv.random.nextDouble();
         Vec3 p = a.add(b.subtract(a).scale(t)).add(0.0, -0.4 * Math.sin(Math.PI * t), 0.0);
         lv.addParticle(o, p.x, p.y, p.z, (lv.random.nextDouble() - 0.5) * 0.06, (lv.random.nextDouble() - 0.2) * 0.06, (lv.random.nextDouble() - 0.5) * 0.06);
      }
   }

   private static void shatter(ClientLevel lv, View v) {
      along(lv, v, ParticleTypes.FLAME, 40);
      along(lv, v, ParticleTypes.ELECTRIC_SPARK, 40);
      along(lv, v, ParticleTypes.LAVA, 14);
      along(lv, v, ParticleTypes.END_ROD, 20);
   }

   private static void burst(ClientLevel lv, View v) {
      along(lv, v, ParticleTypes.FLAME, 30);
      along(lv, v, ParticleTypes.LAVA, 10);
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent.Post event) {
      ClientLevel lv = Minecraft.getInstance().level;
      if (lv == null) {
         CHAINS.clear();
         ARRAYS.clear();
         return;
      }

      long now = lv.getGameTime();
      Iterator<Map.Entry<Integer, View>> it = CHAINS.entrySet().iterator();
      while (it.hasNext()) {
         View v = it.next().getValue();
         if (now >= v.end) {
            it.remove();
            continue;
         }

         if (v.mode == AddonNet.SURGE) {
            along(lv, v, ParticleTypes.FLAME, 2);
            if (now % 3 == 0) {
               along(lv, v, ParticleTypes.LAVA, 1);
            }
         } else {
            along(lv, v, ParticleTypes.ELECTRIC_SPARK, 2);
            if (now % 4 == 0) {
               along(lv, v, ParticleTypes.END_ROD, 1);
            }
         }
      }
   }
}
