package objetostirados.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import objetostirados.cliente.DatosCliente;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Brillo en los costados: reutiliza el contorno de entidades brillantes, solo en el cliente. */
@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    @Inject(method = "hasOutline", at = @At("HEAD"), cancellable = true)
    private void objetostirados$contorno(Entity entidad, CallbackInfoReturnable<Boolean> cir) {
        if (entidad instanceof ItemEntity && DatosCliente.tieneHaz(entidad.getUuid())) {
            cir.setReturnValue(true);
        }
    }
}
