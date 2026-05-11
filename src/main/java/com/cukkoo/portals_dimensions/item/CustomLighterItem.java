package com.cukkoo.portals_dimensions.item;

import com.cukkoo.portals_dimensions.LighterSettings;
import com.cukkoo.portals_dimensions.ModDataComponents;
import com.cukkoo.portals_dimensions.gui.CustomLighterScreen;
import com.cukkoo.portals_dimensions.network.ModNetworking;
import com.cukkoo.portals_dimensions.portal.PortalBuilderLogic;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

public class CustomLighterItem extends Item {

    public CustomLighterItem(Properties properties) {
        super(properties);
    }

    public static LighterSettings getSettings(ItemStack stack) {
        LighterSettings settings = stack.get(ModDataComponents.LIGHTER_SETTINGS);
        return settings != null ? settings : LighterSettings.defaults();
    }

    public static void setSettings(ItemStack stack, LighterSettings settings) {
        stack.set(ModDataComponents.LIGHTER_SETTINGS, settings);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            openGui(player.getItemInHand(hand));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getLevel().isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        ItemStack stack = context.getItemInHand();
        LighterSettings settings = getSettings(stack);
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.FAIL;

        boolean built = PortalBuilderLogic.tryBuildPortal(
            context.getLevel(), context.getClickedPos().relative(context.getClickedFace()),
            context.getClickedFace(), settings, player
        );

        if (built) {
            player.sendSystemMessage(
                Component.translatable("portals_dimensions.portal_built"));
            return InteractionResult.SUCCESS;
        }

        player.sendSystemMessage(
            Component.translatable("portals_dimensions.invalid_frame"));
        return InteractionResult.FAIL;
    }

    private static void openGui(ItemStack stack) {
        Minecraft.getInstance().setScreen(new CustomLighterScreen(stack));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
                                 TooltipDisplay tooltipDisplay, Consumer<Component> consumer,
                                 TooltipFlag flag) {
        LighterSettings settings = getSettings(stack);
        consumer.accept(Component.literal("Name: " + settings.displayName()));
        consumer.accept(Component.literal("Min Size: " + settings.portalWidth() + "x" + settings.portalHeight()));
        consumer.accept(Component.literal("Frame: " + settings.frameBlock()));
        consumer.accept(Component.literal("Target: " + settings.targetDimension()));
        String colorHex = String.format("#%06X", settings.portalColor() & 0xFFFFFF);
        consumer.accept(Component.literal("Color: " + colorHex));
        consumer.accept(Component.literal("Particle: " + settings.particleType()));
        consumer.accept(Component.literal("Weather: " + settings.weatherLock()));
        consumer.accept(Component.literal("Sounds: " + (settings.ambientSounds() ? "ON" : "OFF")));
    }

    @Override
    public Component getName(ItemStack stack) {
        LighterSettings settings = getSettings(stack);
        String name = settings.displayName();
        return name != null && !name.isEmpty()
            ? Component.literal(name)
            : Component.translatable("item.portals_dimensions.custom_lighter");
    }
}
