package objetostirados.mixin;

import net.minecraft.entity.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lee la edad real del objeto (campo privado itemAge). */
@Mixin(ItemEntity.class)
public interface ItemEntityAccessor {
    @Accessor("itemAge")
    int objetostirados$getItemAge();
}
