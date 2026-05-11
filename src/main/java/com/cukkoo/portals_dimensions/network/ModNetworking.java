package com.cukkoo.portals_dimensions.network;

import com.cukkoo.portals_dimensions.LighterSettings;
import com.cukkoo.portals_dimensions.dimension.DimensionConfig;
import com.cukkoo.portals_dimensions.dimension.DimensionRegistrar;
import com.cukkoo.portals_dimensions.item.CustomLighterItem;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public class ModNetworking {

    private static volatile boolean initialized = false;

    public record SaveSettingsPayload(LighterSettings settings) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<SaveSettingsPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("portals_dimensions", "save_settings"));
        public static final StreamCodec<FriendlyByteBuf, SaveSettingsPayload> CODEC =
            StreamCodec.composite(LighterSettings.STREAM_CODEC, SaveSettingsPayload::settings, SaveSettingsPayload::new);
        @Override public CustomPacketPayload.Type<SaveSettingsPayload> type() { return TYPE; }
    }

    public record CreateDimensionPayload(DimensionConfig config) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<CreateDimensionPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("portals_dimensions", "create_dimension"));
        public static final StreamCodec<FriendlyByteBuf, CreateDimensionPayload> CODEC =
            StreamCodec.composite(DimensionConfig.STREAM_CODEC, CreateDimensionPayload::config, CreateDimensionPayload::new);
        @Override public CustomPacketPayload.Type<CreateDimensionPayload> type() { return TYPE; }
    }

    public record DeleteDimensionPayload(String dimensionId) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<DeleteDimensionPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("portals_dimensions", "delete_dimension"));
        public static final StreamCodec<FriendlyByteBuf, DeleteDimensionPayload> CODEC =
            StreamCodec.composite(
                StreamCodec.of(FriendlyByteBuf::writeUtf, FriendlyByteBuf::readUtf),
                DeleteDimensionPayload::dimensionId, DeleteDimensionPayload::new);
        @Override public CustomPacketPayload.Type<DeleteDimensionPayload> type() { return TYPE; }
    }

    public record SyncDimensionPayload(DimensionConfig config) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<SyncDimensionPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("portals_dimensions", "sync_dimension"));
        public static final StreamCodec<FriendlyByteBuf, SyncDimensionPayload> CODEC =
            StreamCodec.composite(DimensionConfig.STREAM_CODEC, SyncDimensionPayload::config, SyncDimensionPayload::new);
        @Override public CustomPacketPayload.Type<SyncDimensionPayload> type() { return TYPE; }
    }

    public static void init() {
        if (initialized) return;
        initialized = true;

        // Sync existing dimension configs to newly joining players
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            var data = com.cukkoo.portals_dimensions.dimension.PortalDimensionData.get(server);
            if (data == null) return;
            for (DimensionConfig config : data.getDimensions().values()) {
                ServerPlayNetworking.send(handler.getPlayer(), new SyncDimensionPayload(config));
            }
        });

        PayloadTypeRegistry.serverboundPlay().register(SaveSettingsPayload.TYPE, SaveSettingsPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(CreateDimensionPayload.TYPE, CreateDimensionPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(DeleteDimensionPayload.TYPE, DeleteDimensionPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SyncDimensionPayload.TYPE, SyncDimensionPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(SaveSettingsPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            ItemStack stack = player.getMainHandItem();
            if (stack.getItem() instanceof CustomLighterItem) {
                CustomLighterItem.setSettings(stack, payload.settings());
                player.sendSystemMessage(
                    Component.translatable("portals_dimensions.settings_saved"));
            }
        });

        ServerPlayNetworking.registerGlobalReceiver(CreateDimensionPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            var server = ((ServerLevel) player.level()).getServer();
            DimensionRegistrar.createDimension(server, payload.config());
            player.sendSystemMessage(
                Component.translatable("portals_dimensions.dimension_created",
                    payload.config().getId()));
            // Sync to all players
            syncDimensionToAll(player, payload.config());
        });

        ServerPlayNetworking.registerGlobalReceiver(DeleteDimensionPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            var server = ((ServerLevel) player.level()).getServer();
            DimensionRegistrar.deleteDimension(server, payload.dimensionId());
            player.sendSystemMessage(
                Component.translatable("portals_dimensions.dimension_deleted",
                    payload.dimensionId()));
        });
    }

    public static void syncDimensionToAll(ServerPlayer creator, DimensionConfig config) {
        var payload = new SyncDimensionPayload(config);
        var server = ((ServerLevel) creator.level()).getServer();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    private static volatile boolean clientInitialized = false;

    public static void initClient() {
        if (clientInitialized) return;
        clientInitialized = true;
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(
            SyncDimensionPayload.TYPE, (payload, context) -> {
                var key = net.minecraft.resources.ResourceKey.create(
                    net.minecraft.core.registries.Registries.DIMENSION,
                    Identifier.fromNamespaceAndPath("portals_dimensions", payload.config().getId()));
                com.cukkoo.portals_dimensions.client.ClientDimensionCache.put(key, payload.config());
                String dimId = payload.config().getId();
                if (!com.cukkoo.portals_dimensions.gui.CustomLighterScreen.knownDimensions.contains(dimId)) {
                    com.cukkoo.portals_dimensions.gui.CustomLighterScreen.knownDimensions.add(dimId);
                }
            });
    }
}
