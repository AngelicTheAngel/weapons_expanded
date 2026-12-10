package net.angelic.weaponsexpanded;

import net.angelic.weaponsexpanded.client.render.HeavyArrowEntityRenderer;
import net.angelic.weaponsexpanded.entity.ModEntities;
import net.angelic.weaponsexpanded.item.custom.BastardSwordItem;
import net.angelic.weaponsexpanded.item.custom.ChainCrossbowItem;
import net.angelic.weaponsexpanded.item.custom.HalberdItem;
import net.angelic.weaponsexpanded.item.custom.WarhammerItem;
import net.angelic.weaponsexpanded.network.*;
import net.angelic.weaponsexpanded.util.tags.ModItemTags;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.TippableArrowRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import com.mojang.blaze3d.platform.InputConstants;

import static net.angelic.weaponsexpanded.WeaponsExpanded.MOD_ID;

@SuppressWarnings({"unused", "ConstantValue"})
public class WeaponsExpandedClient implements ClientModInitializer {

    private static final KeyMapping.Category WEAPONSEXPANDED$KEY_CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "general"));
    private static final String WEAPONSEXPANDED$KEY_TOGGLE_BASTARD_SWORD =
            "key.weaponsexpanded.toggle_bastard_sword_mode";

    private static KeyMapping weaponsexpanded$toggleBastardSwordModeKey;

    @Override
    public void onInitializeClient() {
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.HEAVY_ARROW, HeavyArrowEntityRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.EXPLOSIVE_ARROW, TippableArrowRenderer::new);

        ItemTooltipCallback.EVENT.register((stack, context, flag, tooltip) -> {
            if(stack.is(ModItemTags.TWOHANDED)) {
                tooltip.add(1, Component.translatable("tooltip.weaponsexpanded.twohandedsword").withStyle(ChatFormatting.BLUE));
            }
        });

        weaponsexpanded$toggleBastardSwordModeKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping(
                        WEAPONSEXPANDED$KEY_TOGGLE_BASTARD_SWORD,
                        InputConstants.KEY_V,
                        WEAPONSEXPANDED$KEY_CATEGORY
                )
        );

        ModPackets.register();

        ClientTickEvents.END_CLIENT_TICK.register(WeaponsExpandedClient::weaponsexpanded$handleChainCrossbowLeftClick);
        ClientTickEvents.END_CLIENT_TICK.register(WeaponsExpandedClient::weaponsexpanded$handleBastardSwordToggleKey);
    }

    private static void weaponsexpanded$handleBastardSwordToggleKey(Minecraft client) {
        if (client.player == null) return;

        while (weaponsexpanded$toggleBastardSwordModeKey.consumeClick()) {
            ItemStack stack = client.player.getMainHandItem();
            if (!(stack.getItem() instanceof BastardSwordItem || stack.getItem() instanceof WarhammerItem || stack.getItem() instanceof HalberdItem)) return;

            if(stack.getItem() instanceof BastardSwordItem) {
                ClientPlayNetworking.send(new ToggleBastardSwordModePayload());
                client.player.resetAttackStrengthTicker();
            }

            if(stack.getItem() instanceof WarhammerItem) {
                ClientPlayNetworking.send(new ToggleWarhammerModePayload());
                client.player.resetAttackStrengthTicker();
            }

            if(stack.getItem() instanceof HalberdItem) {
                ClientPlayNetworking.send(new ToggleHalberdModePayload());
                client.player.resetAttackStrengthTicker();
            }
        }
    }

    private static void weaponsexpanded$handleChainCrossbowLeftClick(Minecraft client) {
        if (client.player == null) return;
        if (client.options == null) return;

        while (client.options.keyAttack.consumeClick()) {
            ItemStack stack = client.player.getMainHandItem();
            if (!(stack.getItem() instanceof ChainCrossbowItem)) return;
            if (!net.minecraft.world.item.CrossbowItem.isCharged(stack)) return;

            if (client.hitResult != null && client.hitResult.getType() != HitResult.Type.MISS) return;

            ClientPlayNetworking.send(new FireChainCrossbowPayload());
        }
    }
}