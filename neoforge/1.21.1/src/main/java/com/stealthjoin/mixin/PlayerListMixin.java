package com.stealthjoin.mixin;

import com.stealthjoin.HiddenPlayers;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerList.class)
public abstract class PlayerListMixin {

    /** Remembers who is joining so we can check the list. */
    @Inject(method = "placeNewPlayer", at = @At("HEAD"))
    private void stealthjoin$start(Connection connection, ServerPlayer player, CommonListenerCookie cookie, CallbackInfo ci) {
        HiddenPlayers.JOINING.set(player);
    }

    @Inject(method = "placeNewPlayer", at = @At("RETURN"))
    private void stealthjoin$end(Connection connection, ServerPlayer player, CommonListenerCookie cookie, CallbackInfo ci) {
        HiddenPlayers.JOINING.remove();
    }

    /** Skips the "joined the game" message only for players on the list. */
    @Redirect(
            method = "placeNewPlayer",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/players/PlayerList;broadcastSystemMessage(Lnet/minecraft/network/chat/Component;Z)V"
            )
    )
    private void stealthjoin$skipJoinMessage(PlayerList self, Component message, boolean overlay) {
        if (stealthjoin$isJoinKey(message)) {
            ServerPlayer joining = HiddenPlayers.JOINING.get();
            if (joining != null && HiddenPlayers.isHidden(joining.getUUID())) {
                return; // do not broadcast
            }
        }
        self.broadcastSystemMessage(message, overlay);
    }

    private static boolean stealthjoin$isJoinKey(Component message) {
        if (message.getContents() instanceof TranslatableContents tc) {
            String key = tc.getKey();
            return "multiplayer.player.joined".equals(key)
                    || "multiplayer.player.joined.renamed".equals(key);
        }
        return false;
    }
}
