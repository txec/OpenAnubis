package com.example.client.mixin;

import net.anubis.client.module.impl.movement.SneakModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.PlayerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

@Environment(EnvType.CLIENT)
@Mixin({ClientPlayerEntity.class})
public abstract class MixinSneakLocalPlayer {
   @Shadow
   private PlayerInput lastPlayerInput;

   // Compare the current input as it would be sent, so enabling/disabling Packet mode is
   // detected even while the player is standing still.
   @ModifyArg(
      method = {"tick()V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/util/PlayerInput;equals(Ljava/lang/Object;)Z"
      )},
      index = 0
   )
   private Object anubis$packetSneakCompare(Object original) {
      return original instanceof PlayerInput input ? anubis$applyPacketSneak(input) : original;
   }

   // The packet constructor is a single, reliable target; changing the input field itself would
   // also change movement instead of only the packet.
   @ModifyArg(
      method = {"tick()V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/network/packet/c2s/play/PlayerInputC2SPacket;<init>(Lnet/minecraft/util/PlayerInput;)V"
      )},
      index = 0
   )
   private PlayerInput anubis$packetSneakSend(PlayerInput original) {
      return anubis$applyPacketSneak(original);
   }

   // Keep the remembered input in the same form that was sent, otherwise the next tick would
   // immediately send the original input again.
   @Redirect(
      method = {"tick()V"},
      at = {@At(
         value = "FIELD",
         target = "Lnet/minecraft/client/network/ClientPlayerEntity;lastPlayerInput:Lnet/minecraft/util/PlayerInput;",
         opcode = 181
      )}
   )
   private void anubis$packetSneakRemember(ClientPlayerEntity instance, PlayerInput value) {
      this.lastPlayerInput = anubis$applyPacketSneak(value);
   }

   private static PlayerInput anubis$applyPacketSneak(PlayerInput original) {
      SneakModule sneak = SneakModule.active;
      return sneak != null && !original.sneak() && sneak.doPacket()
         ? new PlayerInput(
            original.forward(), original.backward(), original.left(), original.right(), original.jump(), true, original.sprint()
         )
         : original;
   }
}
