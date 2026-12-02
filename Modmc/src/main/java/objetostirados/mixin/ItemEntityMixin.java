package objetostirados.mixin;

import net.minecraft.entity.ItemEntity;
import net.minecraft.server.world.ServerWorld;
import objetostirados.ServidorMarcas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fusión de objetos iguales en el suelo: si uno de los dos estaba marcado y uno desaparece,
 * el superviviente pasa a ser la única entrada, con la cantidad total y su reloj real.
 * require = 0: si Minecraft cambia este método, el mod sigue cargando (la entrada sobrante
 * se limpia igualmente con la comprobación periódica).
 */
@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
    @Unique
    private boolean objetostirados$habiaMarca;

    @Inject(method = "tryMerge(Lnet/minecraft/entity/ItemEntity;)V", at = @At("HEAD"), require = 0)
    private void objetostirados$antesDeFusionar(ItemEntity otro, CallbackInfo ci) {
        ItemEntity yo = (ItemEntity) (Object) this;
        objetostirados$habiaMarca = ServidorMarcas.estaMarcado(yo) || ServidorMarcas.estaMarcado(otro);
    }

    @Inject(method = "tryMerge(Lnet/minecraft/entity/ItemEntity;)V", at = @At("RETURN"), require = 0)
    private void objetostirados$despuesDeFusionar(ItemEntity otro, CallbackInfo ci) {
        if (!objetostirados$habiaMarca) return;
        objetostirados$habiaMarca = false;
        ItemEntity yo = (ItemEntity) (Object) this;
        if (yo.isRemoved() == otro.isRemoved()) return; // no hubo fusión completa
        ItemEntity superviviente = yo.isRemoved() ? otro : yo;
        if (superviviente.getWorld() instanceof ServerWorld mundo) {
            ServidorMarcas.trasFusion(mundo, superviviente);
        }
    }
}
