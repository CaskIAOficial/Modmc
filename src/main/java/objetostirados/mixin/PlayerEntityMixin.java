package objetostirados.mixin;

import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import objetostirados.ServidorMarcas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * El jugador tira un objeto, se le cae o los suelta al morir.
 * Este método lo usan la tecla de tirar, arrastrar fuera del inventario y PlayerInventory#dropAll.
 */
@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {
    @Inject(method = "dropItem(Lnet/minecraft/item/ItemStack;ZZ)Lnet/minecraft/entity/ItemEntity;", at = @At("RETURN"))
    private void objetostirados$alSoltar(ItemStack stack, boolean tirarAleatorio, boolean conservarPropietario,
                                         CallbackInfoReturnable<ItemEntity> cir) {
        ItemEntity entidad = cir.getReturnValue();
        PlayerEntity yo = (PlayerEntity) (Object) this;
        if (entidad != null && yo.getWorld() instanceof ServerWorld mundo) {
            ServidorMarcas.registrarSiActivo(mundo, entidad);
        }
    }
}
