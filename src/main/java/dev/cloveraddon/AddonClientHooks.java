package dev.cloveraddon;

/** Entry points called from network handlers; only ever executed on the client. */
final class AddonClientHooks {
   private AddonClientHooks() {
   }

   static void chain(AddonNet.ChainPayload payload) {
      ChainFx.handle(payload);
   }
}
