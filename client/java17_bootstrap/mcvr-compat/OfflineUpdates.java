/* SPDX-License-Identifier: GPL-3.0-or-later */
package mcvr.java17.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Mod Menu initializes its HTTP client even when the update setting is off.
// Preserve logger setup, the menu UI and local configuration screens.
@Pseudo
@Mixin(targets="com.terraformersmc.modmenu.util.ModrinthUtil", remap=false)
abstract class OfflineUpdates {
    @Inject(method="<clinit>", at=@At(value="INVOKE",
        target="Ljava/net/http/HttpClient;newHttpClient()Ljava/net/http/HttpClient;"),
        cancellable=true, require=0)
    private static void mcvrSkipClient(CallbackInfo ci) { ci.cancel(); }

    @Inject(method={"checkForUpdates()V","triggerV2DeprecatedToast()V"},
        at=@At("HEAD"), cancellable=true, require=0)
    private static void mcvrSkipUpdate(CallbackInfo ci) { ci.cancel(); }
}
