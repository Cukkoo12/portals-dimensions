package com.cukkoo.portals_dimensions.block;

import com.cukkoo.portals_dimensions.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import java.util.UUID;

public class CustomPortalBlockEntity extends BlockEntity {

    private String targetDimension = "minecraft:overworld";
    private String returnDimension = "minecraft:overworld";
    private int portalColor = 0xFF6B3FA0;
    private String frameBlock = "minecraft:obsidian";
    private int portalWidth = 4;
    private int portalHeight = 5;
    private UUID portalId = UUID.randomUUID();
    private UUID lighterUuid = UUID.randomUUID();
    private int destX = -1;
    private int destY = -1;
    private int destZ = -1;
    private boolean hasDest = false;
    private boolean horizontal = false;
    private String normalAxis = "Z";

    public CustomPortalBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.CUSTOM_PORTAL_ENTITY, pos, state);
        this.horizontal = state.getValue(CustomPortalBlock.HORIZONTAL);
    }

    public String getTargetDimension() { return targetDimension; }
    public void setTargetDimension(String dim) { targetDimension = dim; setChanged(); sync(); }

    public String getReturnDimension() { return returnDimension; }
    public void setReturnDimension(String dim) { returnDimension = dim; setChanged(); sync(); }

    public int getPortalColor() { return portalColor; }
    public void setPortalColor(int color) { portalColor = color; setChanged(); sync(); }

    public String getFrameBlock() { return frameBlock; }
    public void setFrameBlock(String block) { frameBlock = block; setChanged(); sync(); }

    public int getPortalWidth() { return portalWidth; }
    public void setPortalWidth(int w) { portalWidth = w; setChanged(); }

    public int getPortalHeight() { return portalHeight; }
    public void setPortalHeight(int h) { portalHeight = h; setChanged(); }

    public UUID getPortalId() { return portalId; }
    public void setPortalId(UUID id) { portalId = id; setChanged(); }

    public UUID getLighterUuid() { return lighterUuid; }
    public void setLighterUuid(UUID id) { lighterUuid = id; setChanged(); }

    public boolean isHorizontal() { return horizontal; }
    public void setHorizontal(boolean h) { horizontal = h; setChanged(); }

    public String getNormalAxis() { return normalAxis; }
    public void setNormalAxis(String axis) { normalAxis = axis; setChanged(); }

    public boolean hasDestination() { return hasDest; }
    public int getDestX() { return destX; }
    public int getDestY() { return destY; }
    public int getDestZ() { return destZ; }
    public void setDestination(int x, int y, int z) { destX = x; destY = y; destZ = z; hasDest = true; setChanged(); }

    @Override
    protected void saveAdditional(ValueOutput output) {
        output.putString("TargetDimension", targetDimension);
        output.putString("ReturnDimension", returnDimension);
        output.putInt("PortalColor", portalColor);
        output.putString("FrameBlock", frameBlock);
        output.putInt("PortalWidth", portalWidth);
        output.putInt("PortalHeight", portalHeight);
        output.putLong("PortalIdMost", portalId.getMostSignificantBits());
        output.putLong("PortalIdLeast", portalId.getLeastSignificantBits());
        output.putLong("LighterUuidMost", lighterUuid.getMostSignificantBits());
        output.putLong("LighterUuidLeast", lighterUuid.getLeastSignificantBits());
        output.putInt("DestX", destX);
        output.putInt("DestY", destY);
        output.putInt("DestZ", destZ);
        output.putBoolean("HasDest", hasDest);
        output.putBoolean("Horizontal", horizontal);
        output.putString("NormalAxis", normalAxis);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        targetDimension = input.getStringOr("TargetDimension", "minecraft:overworld");
        returnDimension = input.getStringOr("ReturnDimension", "minecraft:overworld");
        portalColor = input.getIntOr("PortalColor", 0xFF6B3FA0);
        frameBlock = input.getStringOr("FrameBlock", "minecraft:obsidian");
        portalWidth = input.getIntOr("PortalWidth", 4);
        portalHeight = input.getIntOr("PortalHeight", 5);
        long pMost = input.getLongOr("PortalIdMost", 0);
        long pLeast = input.getLongOr("PortalIdLeast", 0);
        if (pMost != 0 || pLeast != 0) portalId = new UUID(pMost, pLeast);
        long lMost = input.getLongOr("LighterUuidMost", 0);
        long lLeast = input.getLongOr("LighterUuidLeast", 0);
        if (lMost != 0 || lLeast != 0) lighterUuid = new UUID(lMost, lLeast);
        destX = input.getIntOr("DestX", -1);
        destY = input.getIntOr("DestY", -1);
        destZ = input.getIntOr("DestZ", -1);
        hasDest = input.getBooleanOr("HasDest", false);
        horizontal = input.getBooleanOr("Horizontal", false);
        normalAxis = input.getStringOr("NormalAxis", "Z");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void sync() {
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }
}
