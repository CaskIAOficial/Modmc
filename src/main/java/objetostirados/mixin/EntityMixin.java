package objetostirados.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import objetostirados.cliente.DatosCliente;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** El contorno toma el color de «llegas / no llegas». */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "getTeamColorValue", at = @At("HEAD"), cancellable = true)
    private void objetostirados$colorContorno(CallbackInfoReturnable<Integer> cir) {
        if ((Object) this instanceof ItemEntity item) {
            Integer color = DatosCliente.colorContorno(item.getUuid());
            if (color != null) {
                cir.setReturnValue(color);
            }
        }
    }
}
