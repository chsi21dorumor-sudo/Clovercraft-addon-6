package dev.cloveraddon;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Builds the renderer "Look" entries (which model parts show in which form) for the addon characters.
 * CharacterRenderer.Look is a private record, so it is created reflectively from an existing entry.
 */
public final class AddonLooks {
   private static final Set<String> SOLARIS = Set.of("sl_rays", "sl_lance_r", "sl_shield_l");
   private static final Set<String> LUNARIS = Set.of("sl_crescent", "sl_glaive_r", "sl_glaive_l", "sl_moon_pauld_r", "sl_moon_pauld_l");

   private AddonLooks() {
   }

   @SuppressWarnings("unchecked")
   public static Map<String, Object> extend(Map<String, Object> base) {
      try {
                  Object luck = base.get("luck");
         Object noelle = base.get("noelle");
         Class<?> lc = noelle.getClass();
         Method mParts = lc.getDeclaredMethod("parts");
         Method mVis = lc.getDeclaredMethod("visible");
         Method mGlow = lc.getDeclaredMethod("baseGlow");
         mParts.setAccessible(true);
         mVis.setAccessible(true);
         mGlow.setAccessible(true);
         Constructor<?> ctor = lc.getDeclaredConstructor(List.class, Map.class, boolean.class);
         ctor.setAccessible(true);
         Map<String, Object> out = new HashMap<>(base);

         // Patri: Yami rig (katana of light). base / dark elf (Yami mana zone set) / blacklight (kikongan set without horns)
         Object yami = base.get("yami");
         Map<String, Set<String>> yv = (Map<String, Set<String>>)mVis.invoke(yami);
         Map<String, Set<String>> pv = new HashMap<>();
         pv.put("base", without(yv.get("base"), "cig"));
         pv.put("darkelf", without(yv.get("manazone"), "cig"));
         pv.put("blacklight", without(yv.get("kikongan"), "cig", "horn"));
         out.put("patri", ctor.newInstance((List<String>)mParts.invoke(yami), pv, mGlow.invoke(yami)));

         // Magna: Luck rig. No claws/horns/shoes; gauntlets only in Soul Chain and Anti-Magic.
         // Luck's thunder-god gloves are huge blocks, so they stay hidden in every form (kept in "parts" so they are hidden).
         // Only the glowing fire knuckle bars show, and only during Soul Chain Deathmatch.
         Set<String> gloves = Set.of("lk_glove_r", "lk_glove_l");
         Set<String> knuckles = Set.of("mg_knuckle_r", "mg_knuckle_l");
         Map<String, Set<String>> mv = new HashMap<>();
         mv.put("base", Set.of());
         mv.put("soulchain", knuckles);
         mv.put("antimagic", Set.of());
         Set<String> mparts = new TreeSet<>((List<String>)mParts.invoke(luck));
         mparts.addAll(gloves);
         mparts.addAll(knuckles);
         out.put("magna", ctor.newInstance(new ArrayList<>(mparts), mv, mGlow.invoke(luck)));

         // Conrad: Yami rig; Elsdocia replaces the katana; compound form drops the robe for wings, keyhole and greatsword.
         Set<String> cparts = new TreeSet<>((List<String>)mParts.invoke(yami));
         cparts.addAll(Set.of("saya", "holster", "tunic_f", "cd_elsdocia", "cd_greatsword", "cd_wing_r", "cd_wing_l", "cd_keyhole"));
         Set<String> b0 = without(yv.get("base"), "cig");
         b0.add("tunic_f");
         b0.add("cd_elsdocia");
         Set<String> b1 = new HashSet<>(b0);
         b1.add("cd_keyhole");
         Map<String, Set<String>> cv = new HashMap<>();
         cv.put("base", b0);
         cv.put("elsdocia", b1);
         cv.put("compound", Set.of("cd_greatsword", "cd_wing_r", "cd_wing_l", "cd_keyhole"));
         out.put("conrad", ctor.newInstance(new ArrayList<>(cparts), cv, mGlow.invoke(yami)));

         // Solene: Noelle rig; Valkyrie/Saint armour recoloured, plus the new Solaris / Lunaris bones.
         Map<String, Set<String>> nv = (Map<String, Set<String>>)mVis.invoke(noelle);
         Map<String, Set<String>> sv = new HashMap<>();
         sv.put("base", strip(nv.get("base")));
         sv.put("manazone", strip(nv.get("valkyrie")));
         Set<String> sol = strip(nv.get("saint"));
         sol.addAll(SOLARIS);
         sv.put("solaris", sol);
         Set<String> lun = strip(nv.get("valkyrie"));
         lun.addAll(LUNARIS);
         sv.put("lunaris", lun);
         Set<String> parts = new TreeSet<>((List<String>)mParts.invoke(noelle));
         parts.addAll(SOLARIS);
         parts.addAll(LUNARIS);
         out.put("solene", ctor.newInstance(new ArrayList<>(parts), sv, mGlow.invoke(noelle)));
         // Sheara: Noelle rig (uniform base look, armour forms). Pigtails hidden; custom blade, crests, vent, bodice, fins and ring bones.
         Set<String> shNew = Set.of("sh_blade_r", "sh_blade_ext", "sh_blade_l", "sh_blade_l_ext", "sh_crest_l", "sh_crest_r", "sh_vent", "sh_bodice", "sh_scarf", "sh_ears", "sh_ring", "sh_heel_r", "sh_heel_l");
         Set<String> pigtails = Set.of("pigtail_r", "pigtail_r_2", "pigtail_r_3", "pigtail_r_4", "pigtail_l", "pigtail_l_2", "pigtail_l_3", "pigtail_l_4");
         Set<String> shParts = new TreeSet<>((List<String>)mParts.invoke(noelle));
         shParts.addAll(shNew);
         shParts.addAll(pigtails);
         Set<String> shBase = without(nv.get("base"), "wand", "cape_back", "cape_shoulder", "pouch");
         shBase.add("sh_blade_r");
         shBase.add("sh_scarf");
         Set<String> shBond = new HashSet<>(Set.of("vd_spaulder_l", "vd_spaulder_r", "vd_vambrace_l", "vd_vambrace_r", "vd_greave_l", "vd_greave_r", "tunic_tail_r", "tunic_tail_l", "belt", "cape_collar"));
         shBond.addAll(Set.of("sh_blade_r", "sh_blade_ext", "sh_bodice", "sh_crest_l", "sh_crest_r", "sh_vent", "sh_heel_r", "sh_heel_l", "sh_scarf"));
         Set<String> shAur = new HashSet<>(shBond);
         shAur.addAll(Set.of("sh_ears", "sh_ring", "sh_blade_l", "sh_blade_l_ext"));
         Map<String, Set<String>> shv = new HashMap<>();
         shv.put("base", shBase);
         shv.put("bond", shBond);
         shv.put("aurum", shAur);
         out.put("sheara", ctor.newInstance(new ArrayList<>(shParts), shv, mGlow.invoke(noelle)));

         return Map.copyOf(out);
      } catch (Throwable t) {
         System.err.println("[cloveraddon] could not build looks, addon characters fall back to defaults: " + t);
         return base;
      }
   }

   private static Set<String> without(Set<String> in, String... parts) {
      Set<String> out = new HashSet<>();
      for (String s : in) {
         boolean drop = false;
         for (String p : parts) {
            if (s.contains(p)) {
               drop = true;
            }
         }

         if (!drop) {
            out.add(s);
         }
      }

      return out;
   }

   private static Set<String> strip(Set<String> in) {
      Set<String> out = new HashSet<>();
      for (String s : in) {
         if (!s.contains("lance") && !s.contains("wand")) {
            out.add(s);
         }
      }

      return out;
   }
}
