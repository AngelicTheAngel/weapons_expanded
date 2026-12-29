package net.angelic.weaponsexpanded.mixin.enchantment;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.angelic.weaponsexpanded.enchantment.ModEnchantmentHelper;
import net.angelic.weaponsexpanded.enchantment.ModEnchantments;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
public abstract class LeechShieldBlockMixin {

    @WrapOperation(
            method = "hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;applyItemBlocking(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)F"
            )
    )
    private float weaponsexpanded$leechAndDisableBlocking(
            LivingEntity defender,
            ServerLevel level,
            DamageSource source,
            float damage,
            Operation<Float> original
    ) {
        ItemStack blockingItem = defender.getItemBlockingWith(); // null if not actually blocking
        int damageBefore = (blockingItem != null && blockingItem.isDamageableItem()) ? blockingItem.getDamageValue() : 0;

        float blocked = original.call(defender, level, source, damage);
        if (blocked <= 0.0F) {
            return blocked;
        }

        // Attacker uses a shield-disabling weapon and shield has Leech: only block 65% of the hit, no Leech bonus.
        if (source.getEntity() instanceof LivingEntity attacker
                && attacker.getSecondsToDisableBlocking() > 0.0F
                && ModEnchantmentHelper.getLevel(level, blockingItem, ModEnchantments.LEECH) > 0) {
            return damage * 0.35F;
        }

        Holder.Reference<Enchantment> leechEntry = level.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(ModEnchantments.LEECH);

        assert blockingItem != null;
        if (EnchantmentHelper.getItemEnchantmentLevel(leechEntry, blockingItem) > 0) {
            int vanillaUsed = blockingItem.isDamageableItem()
                    ? blockingItem.getDamageValue() - damageBefore
                    : 0;
            if (vanillaUsed > 0) {
                int extra = Mth.ceil(vanillaUsed * 0.35F);
                if (extra > 0) {
                    blockingItem.hurtAndBreak(extra, defender, defender.getUsedItemHand().asEquipmentSlot());
                }
            }
            defender.heal(damage * 0.175F);
        }

        return blocked;
    }
}
