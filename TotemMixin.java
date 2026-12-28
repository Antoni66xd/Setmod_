package setmod.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import setmod.SetMod;

@Mixin(ClientPlayNetworkHandler.class)
public class TotemMixin {
    @Inject(method = "onEntityStatus", at = @At("TAIL"))
    private void setmod$totem(EntityStatusS2CPacket packet, CallbackInfo ci) {
        var world = MinecraftClient.getInstance().world;
        if (packet.getStatus() != 35 || world == null) return;
        Entity entity = packet.getEntity(world);
        if (entity != null) SetMod.POPS.merge(entity.getUuid(), 1, Integer::sum);
    }
}
