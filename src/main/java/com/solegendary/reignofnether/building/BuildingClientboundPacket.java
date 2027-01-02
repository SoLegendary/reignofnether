package com.solegendary.reignofnether.building;

import com.solegendary.reignofnether.api.ReignOfNetherRegistries;
import com.solegendary.reignofnether.building.buildings.placements.BeaconPlacement;
import com.solegendary.reignofnether.building.buildings.placements.PortalPlacement;
import com.solegendary.reignofnether.building.custombuilding.CustomBuilding;
import com.solegendary.reignofnether.building.custombuilding.CustomBuildingClientEvents;
import com.solegendary.reignofnether.fogofwar.FogOfWarServerEvents;
import com.solegendary.reignofnether.registrars.PacketHandler;
import com.solegendary.reignofnether.util.MiscUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

import static com.solegendary.reignofnether.building.BuildingUtils.findBuilding;

public class BuildingClientboundPacket {
    public static final ResourceLocation EMPTY = ResourceLocation.fromNamespaceAndPath("", "");

    // pos is used to identify the building object serverside
    public BuildingAction action;
    public BlockPos buildingPos;
    public ResourceLocation itemKey;
    public String itemName;
    public Rotation rotation;
    public String ownerName;
    public int scenarioRoleIndex;
    public int blocksPlaced; // for syncing out-of-view clientside buildings
    public int numQueuedBlocks; // used for delaying destroy checks clientside
    public boolean isDiagonalBridge;
    public int upgradeLevel;
    public boolean isBuilt;
    public PortalPlacement.PortalType portalType;
    public BlockPos portalDestination;
    public double partialBlocksDestroyed = 0;
    public int guardRespawnTicks = -1;

    // send only to players whose fog reveals at least one corner of this building
    private static void sendFiltered(BlockPos buildingPos, BuildingClientboundPacket packet) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        BuildingPlacement b = findBuilding(false, buildingPos);
        if (b == null) return;
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            boolean placingSeenBuilding = b.seenByPlayers.contains(sp.getName().getString()) &&
                    List.of(BuildingAction.PLACE, BuildingAction.PLACE_CUSTOM).contains(packet.action);
            boolean alliedOrOwned = MiscUtil.isAlliedOrOwned(b.level, sp.getName().getString(), b.ownerName);
            boolean canSeeBuilding = FogOfWarServerEvents.canPlayerSeeBuilding(sp, b);
            BuildingClientboundPacket toSend = packet;
            if (placingSeenBuilding && !canSeeBuilding && !alliedOrOwned) {
                // strip unnecessary info so players don't intentionally relog to gain data
                toSend = new BuildingClientboundPacket(
                        packet.action,
                        packet.itemKey,
                        packet.itemName,
                        packet.buildingPos,
                        packet.rotation,
                        packet.ownerName,
                        packet.scenarioRoleIndex,
                        packet.blocksPlaced,
                        packet.numQueuedBlocks,
                        packet.isDiagonalBridge,
                        0,
                        true,
                        PortalPlacement.PortalType.BASIC,
                        new BlockPos(0,0,0)
                );
                toSend.partialBlocksDestroyed = packet.partialBlocksDestroyed;
            }
            if (canSeeBuilding || placingSeenBuilding || alliedOrOwned) {
                b.seenByPlayers.add(sp.getName().getString());
                PacketHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> sp), toSend);
            }
        }
    }

    public static void placeBuilding(
            BlockPos buildingPos,
            Building building,
            Rotation rotation,
            String ownerName,
            int scenarioRoleIndex,
            int numQueuedBlocks,
            boolean isDiagonalBridge,
            int upgradeLevel,
            boolean isBuilt,
            PortalPlacement.PortalType portalType,
            BlockPos portalDestination
    ) {
        sendFiltered(buildingPos, new BuildingClientboundPacket(
                building instanceof CustomBuilding ? BuildingAction.PLACE_CUSTOM : BuildingAction.PLACE,
                building instanceof CustomBuilding ? EMPTY : ReignOfNetherRegistries.BUILDING.getKey(building),
                building.name,
                buildingPos,
                rotation,
                ownerName,
                scenarioRoleIndex,
                0,
                numQueuedBlocks,
                isDiagonalBridge,
                upgradeLevel,
                isBuilt,
                portalType,
                portalDestination
        ));
    }

    public static void syncBuilding(BlockPos buildingPos, int blocksPlaced, double partialBlocksDestroyed, String ownerName, int scenarioRoleIndex) {
        BuildingClientboundPacket packet = new BuildingClientboundPacket(BuildingAction.SYNC_BLOCKS_AND_OWNER,
                EMPTY,
                "",
                buildingPos,
                Rotation.NONE,
                ownerName,
                scenarioRoleIndex,
                blocksPlaced,
                0,
                false,
                0,
                false,
                PortalPlacement.PortalType.BASIC,
                new BlockPos(0,0,0)
        );
        packet.partialBlocksDestroyed = partialBlocksDestroyed;
        sendFiltered(buildingPos, packet);
    }

    public static void syncGuardRespawn(BlockPos buildingPos, int guardRespawnTicks) {
        BuildingClientboundPacket packet = new BuildingClientboundPacket(BuildingAction.SYNC_GUARD_RESPAWN, EMPTY, "", buildingPos);
        packet.guardRespawnTicks = guardRespawnTicks;
        sendFiltered(buildingPos, packet);
    }

    public static void changePortal(BlockPos buildingPos, PortalPlacement.PortalType type) {
        sendFiltered(buildingPos,
                new BuildingClientboundPacket(BuildingAction.CHANGE_PORTAL,
                        EMPTY,
                        "",
                        buildingPos,
                        Rotation.NONE,
                        "",
                        0,
                        0,
                        0,
                        false,
                        0,
                        false,
                        type,
                        new BlockPos(0,0,0)
                )
        );
    }

    public static void changeBeacon(BlockPos buildingPos, int upgradeLevel) {
        sendFiltered(buildingPos,
                new BuildingClientboundPacket(BuildingAction.CHANGE_BEACON,
                        EMPTY,
                        "",
                        buildingPos,
                        Rotation.NONE,
                        "",
                        0,
                        0,
                        0,
                        false,
                        upgradeLevel,
                        false,
                        PortalPlacement.PortalType.BASIC,
                        new BlockPos(0,0,0)
                )
        );
    }

    public static void changeStructure(BlockPos buildingPos, String structureName) {
        sendFiltered(buildingPos,
                new BuildingClientboundPacket(BuildingAction.CHANGE_STRUCTURE,
                        EMPTY,
                        structureName,
                        buildingPos,
                        Rotation.NONE,
                        "",
                        0,
                        0,
                        0,
                        false,
                        0,
                        false,
                        PortalPlacement.PortalType.BASIC,
                        new BlockPos(0,0,0)
                )
        );
    }

    public static void removeBuilding(BlockPos buildingPos) {
        sendFiltered(buildingPos,
                new BuildingClientboundPacket(BuildingAction.REMOVE, EMPTY, "", buildingPos)
        );
    }

    public BuildingClientboundPacket(
            BuildingAction action,
            ResourceLocation itemKey,
            String itemName,
            BlockPos buildingPos
    ) {
        this.action = action;
        this.itemKey = itemKey;
        this.itemName = itemName;
        this.buildingPos = buildingPos;
        this.rotation = Rotation.NONE;
        this.ownerName = "";
        this.scenarioRoleIndex = 0;
        this.blocksPlaced = 0;
        this.numQueuedBlocks = 0;
        this.isDiagonalBridge = false;
        this.isBuilt = false;
        this.upgradeLevel = 0;
        this.portalType = PortalPlacement.PortalType.BASIC;
        this.portalDestination = new BlockPos(0,0,0);
    }

    public BuildingClientboundPacket(
            BuildingAction action,
            ResourceLocation itemKey,
            String itemName,
            BlockPos buildingPos,
            Rotation rotation,
            String ownerName,
            int scenarioRoleIndex,
            int blocksPlaced,
            int numQueuedBlocks,
            boolean isDiagonalBridge,
            int upgradeLevel,
            boolean isBuilt,
            PortalPlacement.PortalType portalType,
            BlockPos portalDestination
    ) {
        this.action = action;
        this.itemKey = itemKey;
        this.itemName = itemName;
        this.buildingPos = buildingPos;
        this.rotation = rotation;
        this.ownerName = ownerName;
        this.scenarioRoleIndex = scenarioRoleIndex;
        this.blocksPlaced = blocksPlaced;
        this.numQueuedBlocks = numQueuedBlocks;
        this.isDiagonalBridge = isDiagonalBridge;
        this.isBuilt = isBuilt;
        this.upgradeLevel = upgradeLevel;
        this.portalType = portalType;
        this.portalDestination = portalDestination;
    }

    public BuildingClientboundPacket(FriendlyByteBuf buffer) {
        this.action = buffer.readEnum(BuildingAction.class);
        this.itemKey = buffer.readResourceLocation();
        this.itemName = buffer.readUtf();
        this.buildingPos = buffer.readBlockPos();
        this.rotation = buffer.readEnum(Rotation.class);
        this.ownerName = buffer.readUtf();
        this.scenarioRoleIndex = buffer.readInt();
        this.blocksPlaced = buffer.readInt();
        this.numQueuedBlocks = buffer.readInt();
        this.isDiagonalBridge = buffer.readBoolean();
        this.isBuilt = buffer.readBoolean();
        this.upgradeLevel = buffer.readInt();
        this.portalType = buffer.readEnum(PortalPlacement.PortalType.class);
        this.portalDestination = buffer.readBlockPos();
        this.partialBlocksDestroyed = buffer.readDouble();
        this.guardRespawnTicks = buffer.readInt();
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeEnum(this.action);
        buffer.writeResourceLocation(this.itemKey);
        buffer.writeUtf(this.itemName);
        buffer.writeBlockPos(this.buildingPos);
        buffer.writeEnum(this.rotation);
        buffer.writeUtf(this.ownerName);
        buffer.writeInt(this.scenarioRoleIndex);
        buffer.writeInt(this.blocksPlaced);
        buffer.writeInt(this.numQueuedBlocks);
        buffer.writeBoolean(this.isDiagonalBridge);
        buffer.writeBoolean(this.isBuilt);
        buffer.writeInt(this.upgradeLevel);
        buffer.writeEnum(this.portalType);
        buffer.writeBlockPos(this.portalDestination);
        buffer.writeDouble(this.partialBlocksDestroyed);
        buffer.writeInt(this.guardRespawnTicks);
    }

    // server-side packet-consuming functions
    public boolean handle(Supplier<NetworkEvent.Context> ctx) {
        final var success = new AtomicBoolean(false);

        ctx.get().enqueueWork(() -> {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
                BuildingPlacement building = null;
                if (this.action != BuildingAction.PLACE &&
                        this.action != BuildingAction.PLACE_CUSTOM) {
                    building = findBuilding(true, this.buildingPos);
                    if (building == null) {

                        // if the client was missing a building, replace it
                        if (this.action == BuildingAction.SYNC_BLOCKS_AND_OWNER) {
                            BuildingServerboundPacket.requestReplacement(this.buildingPos);
                            //ReignOfNether.LOGGER.warn("Missing building");
                        }
                        return;
                    }
                }
                switch (action) {
                    case PLACE -> BuildingClientEvents.placeBuilding(
                            ReignOfNetherRegistries.BUILDING.get(this.itemKey),
                            this.buildingPos,
                            this.rotation,
                            this.ownerName,
                            this.numQueuedBlocks,
                            this.isDiagonalBridge,
                            this.upgradeLevel,
                            this.isBuilt,
                            this.portalType,
                            this.portalDestination
                    );
                    case PLACE_CUSTOM -> BuildingClientEvents.placeBuilding(
                            CustomBuildingClientEvents.getCustomBuilding(this.itemName),
                            this.buildingPos,
                            this.rotation,
                            this.ownerName,
                            this.numQueuedBlocks,
                            this.isDiagonalBridge,
                            this.upgradeLevel,
                            this.isBuilt,
                            this.portalType,
                            this.portalDestination
                    );
                    case SYNC_BLOCKS_AND_OWNER -> {
                        BuildingClientEvents.syncBuilding(building, this.blocksPlaced, this.partialBlocksDestroyed, this.ownerName, this.scenarioRoleIndex);
                    }
                    case SYNC_GUARD_RESPAWN -> {
                        building.guardRespawnTicks = this.guardRespawnTicks;
                    }
                    case CHANGE_PORTAL -> {
                        if (building instanceof PortalPlacement portal) {
                            portal.changePortalStructure(portalType);
                        }
                    }
                    case CHANGE_BEACON -> {
                        if (building instanceof BeaconPlacement beacon) {
                            beacon.changeBeaconStructure(upgradeLevel);
                        }
                    }
                    case CHANGE_STRUCTURE -> {
                        building.changeStructure(itemName);
                    }
                    case REMOVE -> {
                        BuildingClientEvents.removeBuilding(buildingPos);
                    }
                }
                success.set(true);
            });
        });
        ctx.get().setPacketHandled(true);
        return success.get();
    }
}