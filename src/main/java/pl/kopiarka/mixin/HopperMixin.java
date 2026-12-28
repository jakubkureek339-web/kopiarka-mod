package pl.kopiarka.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.HopperBlock;
import net.minecraft.block.LeverBlock;
import net.minecraft.block.entity.HopperBlockEntity;
import net.minecraft.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HopperBlockEntity.class)
public class HopperMixin {

    @Unique
    private Boolean kopiarka$wasOn;

    @Inject(method = "serverTick", at = @At("HEAD"), cancellable = true)
    private static void kopiarka$tick(World world, BlockPos pos, BlockState state,
                                      HopperBlockEntity hopper, CallbackInfo ci) {
        // W ukladzie kopiarki (shulker, lejek z dzwignia, skrzynia) lejek
        // nigdy nie przenosi itemow, wiec oryginaly zostaja w shulkerze
        if (state.get(HopperBlock.FACING) == Direction.DOWN
                && world.getBlockEntity(pos.up()) instanceof ShulkerBoxBlockEntity
                && world.getBlockState(pos.down()).getBlock() instanceof ChestBlock
                && kopiarka$findLever(world, pos, false)) {
            ci.cancel();
        }

        HopperMixin self = (HopperMixin) (Object) hopper;
        boolean on = kopiarka$findLever(world, pos, true);
        Boolean before = self.kopiarka$wasOn;
        self.kopiarka$wasOn = on;

        // Tylko w momencie przelaczenia dzwigni z wylaczonej na wlaczona
        // (null = pierwszy tick po zaladowaniu swiata, wtedy nic nie kopiujemy)
        if (before == null || before || !on) return;

        if (state.get(HopperBlock.FACING) != Direction.DOWN) return;

        // Nad lejkiem shulker, pod lejkiem skrzynia
        if (!(world.getBlockEntity(pos.up()) instanceof ShulkerBoxBlockEntity shulker)) return;

        BlockPos chestPos = pos.down();
        BlockState chestState = world.getBlockState(chestPos);
        if (!(chestState.getBlock() instanceof ChestBlock chestBlock)) return;

        // Obsluguje tez podwojna skrzynie
        Inventory chest = ChestBlock.getInventory(chestBlock, chestState, world, chestPos, true);
        if (chest == null) return;

        for (int i = 0; i < shulker.size(); i++) {
            ItemStack original = shulker.getStack(i);
            if (original.isEmpty()) continue;
            // Kopia trafia do skrzyni, oryginal zostaje w shulkerze.
            // Jak skrzynia jest pelna, nadmiar po prostu nie powstaje.
            HopperBlockEntity.transfer(null, chest, original.copy(), Direction.UP);
        }
    }

    @Unique
    private static boolean kopiarka$findLever(World world, BlockPos pos, boolean onlyPowered) {
        for (Direction direction : Direction.values()) {
            BlockState neighbor = world.getBlockState(pos.offset(direction));
            if (neighbor.isOf(Blocks.LEVER) && (!onlyPowered || neighbor.get(LeverBlock.POWERED))) return true;
        }
        return false;
    }
}
