package com.solegendary.reignofnether.commands;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.solegendary.reignofnether.commands.rtsapi.argument.PlayerNameArgument;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.alliance.AlliancesServerEvents;
import com.solegendary.reignofnether.api.ReignOfNetherRegistries;
import com.solegendary.reignofnether.building.Building;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.BuildingServerEvents;
import com.solegendary.reignofnether.building.custombuilding.CustomBuildingServerEvents;
import com.solegendary.reignofnether.commands.rtsapi.RTSApiCommands;
import com.solegendary.reignofnether.commands.rtsapi.RonIds;
import com.solegendary.reignofnether.player.PlayerClientboundPacket;
import com.solegendary.reignofnether.player.PlayerRoles;
import com.solegendary.reignofnether.player.PlayerServerEvents;
import com.solegendary.reignofnether.player.RTSPlayer;
import com.solegendary.reignofnether.research.ResearchServerEvents;
import com.solegendary.reignofnether.resources.ResourceName;
import com.solegendary.reignofnether.resources.Resources;
import com.solegendary.reignofnether.resources.ResourcesServerEvents;
import com.solegendary.reignofnether.rtsmap.RTSMapInfoAction;
import com.solegendary.reignofnether.rtsmap.RTSMapInfoClientboundPacket;
import com.solegendary.reignofnether.rtsmap.RTSMapInfoServerEvents;
import com.solegendary.reignofnether.sandbox.SandboxServer;
import com.solegendary.reignofnether.startpos.StartPosServerEvents;
import com.solegendary.reignofnether.unit.EnemySearchBehaviour;
import com.solegendary.reignofnether.unit.UnitAction;
import com.solegendary.reignofnether.unit.UnitActionItem;
import com.solegendary.reignofnether.unit.UnitServerEvents;
import com.solegendary.reignofnether.unit.interfaces.AttackerUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.packets.UnitSyncClientboundPacket;
import com.solegendary.reignofnether.util.MiscUtil;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.CompoundTagArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.server.players.ServerOpListEntry;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Rotation;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;


import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class CommandsServerEvents {
	
	private static final SimpleCommandExceptionType UNKNOWN_BUILDING =
		new SimpleCommandExceptionType(Component.translatable("commands.reignofnether.error.unknown_building"));
	private static final SimpleCommandExceptionType UNKNOWN_RESOURCE =
		new SimpleCommandExceptionType(Component.translatable("commands.reignofnether.error.unknown_resource"));
	private static final SimpleCommandExceptionType NO_SERVER_LEVEL =
		new SimpleCommandExceptionType(Component.translatable("commands.reignofnether.error.no_server_level"));
	
	@SubscribeEvent
	public static void onRegisterCommands(RegisterCommandsEvent event) {
		CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
		RTSApiCommands.register(dispatcher);
		
		dispatcher.register(Commands.literal("rtsapi-place-building")
			.requires(source -> source.hasPermission(2))
			.then(Commands.argument("buildingName", StringArgumentType.string())
				.then(placeBuildingTail(ctx -> ""))
				.then(Commands.argument("ownerName", StringArgumentType.string())
					.then(placeBuildingTail(ctx -> resolveOwner(StringArgumentType.getString(ctx, "ownerName"))))
				)
				.then(Commands.argument("ownerSelector", EntityArgument.player())
					.then(placeBuildingTail(ctx -> resolveOwner(selectorName(ctx, "ownerSelector"))))
				)
			)
		);
		
		dispatcher.register(Commands.literal("rtsapi-destroy-building")
			.requires(source -> source.hasPermission(2))
			.then(Commands.argument("pos", BlockPosArgument.blockPos())
				.executes(ctx -> destroyBuildingsAt(BlockPosArgument.getLoadedBlockPos(ctx, "pos"), ctx.getSource()))
			)
		);
		
		dispatcher.register(Commands.literal("rtsapi-set-unit-owner")
			.requires(source -> source.hasPermission(2))
			.then(setUnitOwnerTail(ctx -> ""))
			.then(Commands.argument("ownerName", StringArgumentType.string())
				.then(setUnitOwnerTail(ctx -> resolveOwner(StringArgumentType.getString(ctx, "ownerName"))))
				.then(Commands.argument("newOwnerName", StringArgumentType.string())
					.then(setUnitOwnerTail(
						ctx -> resolveOwner(StringArgumentType.getString(ctx, "ownerName")),
						ctx -> resolveOwner(StringArgumentType.getString(ctx, "newOwnerName"))
					))
				)
				.then(Commands.argument("newOwnerSelector", EntityArgument.player())
					.then(setUnitOwnerTail(
						ctx -> resolveOwner(StringArgumentType.getString(ctx, "ownerName")),
						ctx -> resolveOwner(selectorName(ctx, "newOwnerSelector"))
					))
				)
			)
			.then(Commands.argument("ownerSelector", EntityArgument.player())
				.then(setUnitOwnerTail(ctx -> resolveOwner(selectorName(ctx, "ownerSelector"))))
				.then(Commands.argument("newOwnerName", StringArgumentType.string())
					.then(setUnitOwnerTail(
						ctx -> resolveOwner(selectorName(ctx, "ownerSelector")),
						ctx -> resolveOwner(StringArgumentType.getString(ctx, "newOwnerName"))
					))
				)
				.then(Commands.argument("newOwnerSelector", EntityArgument.player())
					.then(setUnitOwnerTail(
						ctx -> resolveOwner(selectorName(ctx, "ownerSelector")),
						ctx -> resolveOwner(selectorName(ctx, "newOwnerSelector"))
					))
				)
			)
		);
		
		dispatcher.register(Commands.literal("rtsapi-set-building-owner")
			.requires(source -> source.hasPermission(2))
			.then(buildingSelectionTail(ctx -> ""))
			.then(Commands.argument("ownerName", StringArgumentType.string())
				.then(buildingSelectionTail(ctx -> resolveOwner(StringArgumentType.getString(ctx, "ownerName"))))
			)
			.then(Commands.argument("ownerSelector", EntityArgument.player())
				.then(buildingSelectionTail(ctx -> resolveOwner(selectorName(ctx, "ownerSelector"))))
			)
		);
		
		dispatcher.register(Commands.literal("rtsapi-set-anchor")
			.requires(source -> source.hasPermission(2))
			.then(Commands.argument("from", BlockPosArgument.blockPos())
				.then(Commands.argument("to", BlockPosArgument.blockPos())
					.then(Commands.argument("anchor", BlockPosArgument.blockPos())
						.executes(ctx -> setAnchor(
							ctx,
							BlockPosArgument.getLoadedBlockPos(ctx, "from"),
							BlockPosArgument.getLoadedBlockPos(ctx, "to"),
							BlockPosArgument.getLoadedBlockPos(ctx, "anchor")
						))
					)
				)
			)
		);
		
		dispatcher.register(Commands.literal("rtsapi-remove-anchor")
			.requires(source -> source.hasPermission(2))
			.then(Commands.argument("from", BlockPosArgument.blockPos())
				.then(Commands.argument("to", BlockPosArgument.blockPos())
					.executes(ctx -> removeAnchor(
						ctx,
						BlockPosArgument.getLoadedBlockPos(ctx, "from"),
						BlockPosArgument.getLoadedBlockPos(ctx, "to")
					))
				)
			)
		);
		
		dispatcher.register(Commands.literal("rtsapi-change-resources")
			.requires(source -> source.hasPermission(2))
			.then(Commands.argument("resource", StringArgumentType.string())
				.then(Commands.argument("points", IntegerArgumentType.integer())
					.then(Commands.argument("playerName", StringArgumentType.string())
						.executes(ctx -> changeResources(
							ctx,
							StringArgumentType.getString(ctx, "resource"),
							IntegerArgumentType.getInteger(ctx, "points"),
							resolveOwner(StringArgumentType.getString(ctx, "playerName"))
						))
					)
					.then(Commands.argument("playerSelector", EntityArgument.player())
						.executes(ctx -> changeResources(
							ctx,
							StringArgumentType.getString(ctx, "resource"),
							IntegerArgumentType.getInteger(ctx, "points"),
							resolveOwner(selectorName(ctx, "playerSelector"))
						))
					)
				)
			)
		);
		
		dispatcher.register(Commands.literal("rtsapi-unit-action")
			.requires(source -> source.hasPermission(2))
			.then(Commands.argument("ownerName", StringArgumentType.string())
				.then(unitActionTail(ctx -> resolveOwner(StringArgumentType.getString(ctx, "ownerName"))))
			)
			.then(Commands.argument("ownerSelector", EntityArgument.player())
				.then(unitActionTail(ctx -> resolveOwner(selectorName(ctx, "ownerSelector"))))
			)
		);
		
		dispatcher.register(Commands.literal("rtsapi-unit-action")
			.requires(source -> source.hasPermission(2))
			.then(Commands.argument("ownerName", StringArgumentType.string())
				.then(unitActionTail(ctx -> resolveOwner(StringArgumentType.getString(ctx, "ownerName"))))
			)
			.then(Commands.argument("ownerSelector", EntityArgument.player())
				.then(unitActionTail(ctx -> resolveOwner(selectorName(ctx, "ownerSelector"))))
			)
		);
		
		dispatcher.register(Commands.literal("rtsapi-victory")
			.requires(source -> source.hasPermission(2))
			.then(Commands.argument("ownerName", StringArgumentType.string())
				.then(Commands.argument("reason", StringArgumentType.string())
					.executes(ctx -> victoryPlayer(
						resolveOwner(StringArgumentType.getString(ctx, "ownerName")),
						StringArgumentType.getString(ctx, "reason")
					))))
			.then(Commands.argument("ownerSelector", EntityArgument.player())
				.then(Commands.argument("reason", StringArgumentType.string())
					.executes(ctx -> victoryPlayer(
						resolveOwner(selectorName(ctx, "ownerSelector")),
						StringArgumentType.getString(ctx, "reason")
					))))
		);
		
		dispatcher.register(Commands.literal("rtsapi-defeat")
			.requires(source -> source.hasPermission(2))
			.then(Commands.argument("ownerName", StringArgumentType.string())
				.then(Commands.argument("reason", StringArgumentType.string())
					.executes(ctx -> defeatPlayer(
						resolveOwner(StringArgumentType.getString(ctx, "ownerName")),
						StringArgumentType.getString(ctx, "reason")
					))))
			.then(Commands.argument("ownerSelector", EntityArgument.player())
				.then(Commands.argument("reason", StringArgumentType.string())
					.executes(ctx -> defeatPlayer(
						resolveOwner(selectorName(ctx, "ownerSelector")),
						StringArgumentType.getString(ctx, "reason")
					))))
		);
		
		dispatcher.register(Commands.literal("rtsapi-summon")
			.requires(source -> source.hasPermission(2))
			.then(Commands.argument("ownerName", StringArgumentType.string())
				.then(Commands.argument("entity", ResourceLocationArgument.id())
					.suggests((ctx, builder) -> SharedSuggestionProvider.suggestResource(
						ForgeRegistries.ENTITY_TYPES.getKeys().stream(), builder))
					.executes(ctx -> summonEntity(
						ctx,
						resolveOwner(StringArgumentType.getString(ctx, "ownerName")),
						ResourceLocationArgument.getId(ctx, "entity"),
						BlockPos.containing(ctx.getSource().getPosition()),
						null
					))
					.then(Commands.argument("pos", BlockPosArgument.blockPos())
						.executes(ctx -> summonEntity(
							ctx,
							resolveOwner(StringArgumentType.getString(ctx, "ownerName")),
							ResourceLocationArgument.getId(ctx, "entity"),
							BlockPosArgument.getSpawnablePos(ctx, "pos"),
							null
						))
						.then(Commands.argument("nbt", CompoundTagArgument.compoundTag())
							.executes(ctx -> summonEntity(
								ctx,
								resolveOwner(StringArgumentType.getString(ctx, "ownerName")),
								ResourceLocationArgument.getId(ctx, "entity"),
								BlockPosArgument.getSpawnablePos(ctx, "pos"),
								CompoundTagArgument.getCompoundTag(ctx, "nbt")
							))
						)
					)
				)
			)
		);
		
		dispatcher.register(Commands.literal("rtsapi-add-research")
			.requires(source -> source.hasPermission(2))
			.then(Commands.argument("researchItem", ResourceLocationArgument.id())
				.suggests((ctx, builder) -> SharedSuggestionProvider.suggestResource(
					ReignOfNetherRegistries.PRODUCTION_ITEM.keySet().stream(), builder))
				.then(Commands.argument("playerName", StringArgumentType.string())
					.executes(ctx -> addResearch(
						ctx,
						RonIds.arg(ctx, "researchItem"),
						resolveOwner(StringArgumentType.getString(ctx, "playerName"))
					))
				)
				.then(Commands.argument("playerSelector", EntityArgument.player())
					.executes(ctx -> addResearch(
						ctx,
						RonIds.arg(ctx, "researchItem"),
						resolveOwner(selectorName(ctx, "playerSelector"))
					))
				)
			)
		);
		
		dispatcher.register(Commands.literal("rtsapi-remove-research")
			.requires(source -> source.hasPermission(2))
			.then(Commands.argument("researchItem", ResourceLocationArgument.id())
				.suggests((ctx, builder) -> SharedSuggestionProvider.suggestResource(
					ReignOfNetherRegistries.PRODUCTION_ITEM.keySet().stream(), builder))
				.then(Commands.argument("playerName", StringArgumentType.string())
					.executes(ctx -> removeResearch(
						ctx,
						RonIds.arg(ctx, "researchItem"),
						resolveOwner(StringArgumentType.getString(ctx, "playerName"))
					))
				)
				.then(Commands.argument("playerSelector", EntityArgument.player())
					.executes(ctx -> removeResearch(
						ctx,
						RonIds.arg(ctx, "researchItem"),
						resolveOwner(selectorName(ctx, "playerSelector"))
					))
				)
			)
		);
		
		dispatcher.register(Commands.literal("rtsapi-set-unit-enemy-search")
			.requires(source -> source.hasPermission(2))
			.then(Commands.argument("ownerName", StringArgumentType.string())
				.then(searchBehaviourTail(ctx -> resolveOwner(StringArgumentType.getString(ctx, "ownerName"))))
			)
			.then(Commands.argument("ownerSelector", EntityArgument.player())
				.then(searchBehaviourTail(ctx -> resolveOwner(selectorName(ctx, "ownerSelector"))))
			)
		);
		
		dispatcher.register(Commands.literal("rtsapi-set-camera")
			.requires(source -> source.hasPermission(2))
			.then(Commands.argument("playerName", StringArgumentType.string())
				.then(Commands.argument("value", BoolArgumentType.bool())
					.executes(ctx -> setRTSCamera(
						ctx,
						seatName(StringArgumentType.getString(ctx, "playerName")),
						BoolArgumentType.getBool(ctx, "value")
					))))
			.then(Commands.argument("playerSelector", EntityArgument.player())
				.then(Commands.argument("value", BoolArgumentType.bool())
					.executes(ctx -> setRTSCamera(
						ctx,
						selectorName(ctx, "playerSelector"),
						BoolArgumentType.getBool(ctx, "value")
					))))
		);

		dispatcher.register(Commands.literal("rtsapi-teams-mode")
				.requires(source -> source.hasPermission(2))
				.then(Commands.argument("mode", StringArgumentType.string())
						.executes(ctx -> setStartingTeamsMode(
								ctx,
								StringArgumentType.getString(ctx, "mode")
						)))
		);

		dispatcher.register(Commands.literal("rtsapi-set-starting-teams-mode")
				.requires(source -> source.hasPermission(2))
				.then(Commands.argument("mode", StringArgumentType.string())
						.executes(ctx -> setStartingTeamsMode(
								ctx,
								StringArgumentType.getString(ctx, "mode")
						)))
		);

		dispatcher.register(Commands.literal("rtsapi-set-alliance")
				.requires(source -> source.hasPermission(2))
				.then(Commands.argument("value", BoolArgumentType.bool())
						.then(Commands.argument("playerName1", StringArgumentType.string())
								.then(Commands.argument("playerName2", StringArgumentType.string())
										.executes(ctx -> setAlliance(
												ctx,
												BoolArgumentType.getBool(ctx, "value"),
												resolveOwner(StringArgumentType.getString(ctx, "playerName1")),
												resolveOwner(StringArgumentType.getString(ctx, "playerName2"))
										)))))
		);

		dispatcher.register(Commands.literal("rtsapi-export-custom-buildings")
				.requires(source -> source.hasPermission(2))
				.executes(ctx -> {
					CustomBuildingServerEvents.retainBuildings = true;
					ctx.getSource().sendSuccess(
							() -> Component.translatable("commands.reignofnether.error.export_custom_buildings"),
							true
					);
					return 1;
				})
		);

		// vanilla only registers these on dedicated servers, which leaves LAN and P2P hosts unable to grant op
		if (event.getCommandSelection() == Commands.CommandSelection.INTEGRATED) {
			dispatcher.register(opCommand("op", true));
			dispatcher.register(opCommand("deop", false));
		}
	}

	private static LiteralArgumentBuilder<CommandSourceStack> opCommand(String name, boolean op) {
		return Commands.literal(name)
			.requires(source -> source.isPlayer() && PlayerServerEvents.isOpOrHost(source.getPlayer()))
			.then(Commands.argument("targets", GameProfileArgument.gameProfile())
				.suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
					ctx.getSource().getOnlinePlayerNames(), builder))
				.executes(ctx -> setOp(ctx.getSource(), GameProfileArgument.getGameProfiles(ctx, "targets"), op))
			);
	}

	private static int setOp(CommandSourceStack source, Collection<GameProfile> profiles, boolean op) {
		PlayerList playerList = source.getServer().getPlayerList();
		int changed = 0;
		for (GameProfile profile : profiles) {
			if (playerList.isOp(profile) == op)
				continue;
			if (op) {
				// PlayerList.op() only grants level 2 on integrated servers, our op checks need 4
				playerList.getOps().add(new ServerOpListEntry(profile, 4, false));
				ServerPlayer player = playerList.getPlayer(profile.getId());
				if (player != null)
					playerList.sendPlayerPermissionLevel(player);
			} else {
				playerList.deop(profile);
			}
			source.sendSuccess(
				() -> Component.translatable(op ? "commands.op.success" : "commands.deop.success", profile.getName()),
				true
			);
			changed++;
		}
		if (changed == 0)
			source.sendFailure(Component.translatable(op ? "commands.op.failed" : "commands.deop.failed"));
		return changed;
	}

	private static ArgumentBuilder<CommandSourceStack, ?> placeBuildingTail(NameResolver ownerResolver) {
		return Commands.argument("autoBuild", BoolArgumentType.bool())
			.then(Commands.argument("pos", BlockPosArgument.blockPos())
				.executes(ctx -> placeBuilding(
					ctx,
					StringArgumentType.getString(ctx, "buildingName"),
					ownerResolver.resolve(ctx),
					BoolArgumentType.getBool(ctx, "autoBuild"),
					BlockPosArgument.getSpawnablePos(ctx, "pos"),
					Rotation.NONE
				))
				// with rotation
				.then(Commands.argument("rotation", StringArgumentType.word())
					.suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
						List.of("0", "90", "180", "270"),
						builder
					))
					.executes(ctx -> placeBuilding(
						ctx,
						StringArgumentType.getString(ctx, "buildingName"),
						ownerResolver.resolve(ctx),
						BoolArgumentType.getBool(ctx, "autoBuild"),
						BlockPosArgument.getSpawnablePos(ctx, "pos"),
						parseRotation(StringArgumentType.getString(ctx, "rotation"))
					))
				)
			);
	}
	
	@FunctionalInterface
	public interface ShiftQueueExecutor {
		int execute(CommandContext<CommandSourceStack> ctx, boolean shiftQueue) throws CommandSyntaxException;
	}
	
	// makes the node executable and adds an optional trailing [shiftQueue] bool (default false)
	public static <T extends ArgumentBuilder<CommandSourceStack, T>> T shiftQueueTail(T node, ShiftQueueExecutor executor) {
		return node
			.executes(ctx -> executor.execute(ctx, false))
			.then(Commands.argument("shiftQueue", BoolArgumentType.bool())
				.executes(ctx -> executor.execute(ctx, BoolArgumentType.getBool(ctx, "shiftQueue"))));
	}
	
	public static ArgumentBuilder<CommandSourceStack, ?> unitActionTail(NameResolver ownerResolver) {
		return Commands.argument("selectFrom", BlockPosArgument.blockPos())
			.then(Commands.argument("selectTo", BlockPosArgument.blockPos())
				.then(shiftQueueTail(Commands.argument("action", StringArgumentType.word())
					.suggests((ctx, builder) ->
						SharedSuggestionProvider.suggest(
							List.of(
								UnitAction.NONE.name(),
								UnitAction.ATTACK.name(),
								UnitAction.ATTACK_BUILDING.name(),
								UnitAction.STOP.name(),
								UnitAction.HOLD.name(),
								UnitAction.MOVE.name(),
								UnitAction.GARRISON.name(),
								UnitAction.UNGARRISON.name(),
								UnitAction.ATTACK_MOVE.name(),
								UnitAction.FOLLOW.name(),
								UnitAction.BUILD_REPAIR.name(),
								UnitAction.FARM.name(),
								UnitAction.RETURN_RESOURCES.name(),
								UnitAction.RETURN_RESOURCES_TO_CLOSEST.name(),
								UnitAction.DELETE.name()
							),
							builder
						)
					),
					// (1) action only – no position or entity target
					(ctx, shiftQueue) -> issueUnitAction(
						ctx,
						ownerResolver.resolve(ctx),
						BlockPosArgument.getLoadedBlockPos(ctx, "selectFrom"),
						BlockPosArgument.getLoadedBlockPos(ctx, "selectTo"),
						StringArgumentType.getString(ctx, "action"),
						null,   // targetPos
						null,
						shiftQueue
					))
					// (2) action + targetPos (MOVE, ATTACK_MOVE, GARRISON, BUILD_REPAIR, FARM, RETURN_RESOURCES, etc)
					.then(shiftQueueTail(Commands.argument("targetPos", BlockPosArgument.blockPos()),
						(ctx, shiftQueue) -> issueUnitAction(
							ctx,
							ownerResolver.resolve(ctx),
							BlockPosArgument.getLoadedBlockPos(ctx, "selectFrom"),
							BlockPosArgument.getLoadedBlockPos(ctx, "selectTo"),
							StringArgumentType.getString(ctx, "action"),
							BlockPosArgument.getLoadedBlockPos(ctx, "targetPos"),
							null,
							shiftQueue
						)
					))
					// (3) action + target unit (first unit found between targetFrom to targetTo) (ATTACK, FOLLOW, entity-targeting abilities)
					.then(Commands.argument("targetFrom", BlockPosArgument.blockPos())
						.then(shiftQueueTail(Commands.argument("targetTo", BlockPosArgument.blockPos()),
							(ctx, shiftQueue) -> issueUnitAction(
								ctx,
								ownerResolver.resolve(ctx),
								BlockPosArgument.getLoadedBlockPos(ctx, "selectFrom"),
								BlockPosArgument.getLoadedBlockPos(ctx, "selectTo"),
								StringArgumentType.getString(ctx, "action"),
								BlockPosArgument.getLoadedBlockPos(ctx, "targetFrom"),
								BlockPosArgument.getLoadedBlockPos(ctx, "targetTo"),
								shiftQueue
							)
						))
					)
				)
			);
	}
	
	public static ArgumentBuilder<CommandSourceStack, ?> searchBehaviourTail(NameResolver ownerResolver) {
		return Commands.argument("selectFrom", BlockPosArgument.blockPos())
			.then(Commands.argument("selectTo", BlockPosArgument.blockPos())
				.then(Commands.argument("behaviour", StringArgumentType.word())
					.suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
						List.of(
							EnemySearchBehaviour.NEAREST_ENEMY_BUILDING.name(),
							EnemySearchBehaviour.NEAREST_ENEMY_UNIT.name(),
							EnemySearchBehaviour.NEAREST_ENEMY_WORKER.name(),
							EnemySearchBehaviour.NONE.name()
						),
						builder
					))
					.executes(ctx -> setUnitSearchBehaviour(
						ctx,
						ownerResolver.resolve(ctx),
						BlockPosArgument.getLoadedBlockPos(ctx, "selectFrom"),
						BlockPosArgument.getLoadedBlockPos(ctx, "selectTo"),
						StringArgumentType.getString(ctx, "behaviour")
					))
				)
			);
	}
	
	/**
	 * Command-block friendly way to issue UnitActions
	 * @param ownerName  selects only units with this ownerName
	 * @param selectFrom start of unit selection range
	 * @param selectTo   end of unit selection range
	 * @param actionName string value of UnitAction to enact
	 * @param targetFrom targeted pos (or start of target selection range if targetTo is non-null)
	 * @param targetTo   end of target selection range
	 * @param shiftQueue queue the action after each unit's current actions instead of replacing them
	 */
	public static int issueUnitAction(
		CommandContext<CommandSourceStack> ctx,
		String ownerName,
		BlockPos selectFrom,
		BlockPos selectTo,
		String actionName,
		BlockPos targetFrom,
		BlockPos targetTo,
		boolean shiftQueue
	) {
		UnitAction action;
		try {
			action = UnitAction.valueOf(actionName.trim().toUpperCase());
		} catch (IllegalArgumentException ex) {
			ctx.getSource().sendFailure(Component.translatable(
				"commands.reignofnether.action.unknown.details", actionName,
					java.util.Arrays.stream(UnitAction.values())
						.map(a -> a.name().toLowerCase())
						.collect(java.util.stream.Collectors.joining(", "))
			));
			return 0;
		}
		int[] unitIds = collectUnitIds(selectFrom, selectTo);
		if (unitIds.length == 0) {
			ctx.getSource().sendFailure(Component.translatable("commands.reignofnether.unit.selection.none"));
			return 0;
		}
		int[] targetUnitIds = new int[]{};
		if (targetFrom != null && targetTo != null) { // find one
			targetUnitIds = collectUnitIds(targetFrom, targetTo);
		}
		
		int targetUnitId = targetUnitIds.length != 0 ? targetUnitIds[0] : -1;
		BlockPos targetPos = targetFrom != null ? targetFrom : new BlockPos(0, 0, 0);
		if (shiftQueue) {
			UnitServerEvents.addActionItem(ownerName, action, targetUnitId, unitIds, targetPos, new BlockPos(0, 0, 0), true);
		} else {
			new UnitActionItem(ownerName, action, targetUnitId, unitIds, targetPos, new BlockPos(0, 0, 0))
				.action(ctx.getSource().getLevel());
		}

		Component ownersText = ownerName.isEmpty() ? Component.empty() : Component.translatable("commands.reignofnether.unit.action.issue.owner", ownerName);
		ctx.getSource().sendSuccess(
			() -> Component.translatable(
				"commands.reignofnether.unit.action.issue.with_owner.success",
					action.name().toLowerCase(),
					unitIds.length, ownersText
			),
			true
		);
		return unitIds.length;
	}
	
	public static int victoryPlayer(
		String ownerName,
		String reason
	) {
		int playersDefeated = 0;
		ArrayList<String> playersToDefeat = new ArrayList<>();
		Set<String> winners = new HashSet<>();
		synchronized (PlayerServerEvents.rtsPlayers) {
			if (PlayerServerEvents.isRTSPlayer(ownerName))
				for (RTSPlayer rtsPlayer : PlayerServerEvents.rtsPlayers)
					if (!rtsPlayer.name.equals(ownerName) && !AlliancesServerEvents.isAllied(rtsPlayer.name, ownerName))
						playersToDefeat.add(rtsPlayer.name);
					else
						winners.add(rtsPlayer.name);
		}
		// nobody to defeat (a map against scripted enemies): they win as they are, but the editor isn't a match
		if (playersToDefeat.isEmpty())
			return !SandboxServer.isSandboxPlayer(ownerName) && PlayerServerEvents.victory(winners) ? 1 : 0;
		for (String playerName : playersToDefeat) {
			PlayerServerEvents.defeat(playerName, reason);
			playersDefeated += 1;
		}
		return playersDefeated;
	}
	
	public static int defeatPlayer(
		String ownerName,
		String reason
	) {
		synchronized (PlayerServerEvents.rtsPlayers) {
			if (PlayerServerEvents.isRTSPlayer(ownerName)) {
				PlayerServerEvents.defeat(ownerName, reason);
				return 1;
			}
		}
		return 0;
	}
	
	public static int summonEntity(
		CommandContext<CommandSourceStack> ctx,
		String ownerName,
		ResourceLocation entityId,
		BlockPos pos,
		CompoundTag nbt
	) {
		return summonEntity(ctx, ownerName, entityId, pos, nbt, false);
	}

	// ground: on the surface at pos's x and z (dry ground, or on water), whatever its y
	public static int summonEntity(
		CommandContext<CommandSourceStack> ctx,
		String ownerName,
		ResourceLocation entityId,
		BlockPos pos,
		CompoundTag nbt,
		boolean ground
	) {
		ServerLevel level = ctx.getSource().getLevel();
		loadChunks(level, pos, 0);
		if (ground)
			pos = MiscUtil.getHighestGroundBlock(level, pos).above(2); // it returns the block under the surface
		BlockPos fPos = pos;
		
		CompoundTag tag = nbt != null ? nbt.copy() : new CompoundTag();
		tag.putString("id", entityId.toString());
		
		Entity entity = EntityType.loadEntityRecursive(tag, level, e -> {
			e.moveTo(fPos.getX() + 0.5, fPos.getY(), fPos.getZ() + 0.5,
				e.getYRot(), e.getXRot());
			return e;
		});
		
		if (entity == null) {
			ctx.getSource().sendFailure(Component.translatable("commands.reignofnether.entity.create.failed", entityId));
			return 0;
		}
		level.addFreshEntity(entity);
		
		if (entity instanceof Unit unit) {
			unit.setOwnerName(ownerName);
			UnitSyncClientboundPacket.sendSyncOwnerNamePacket(unit);
		}
		
		ctx.getSource().sendSuccess(
			() -> Component.translatable("commands.reignofnether.entity.summon.success", entityId, ownerName, formatPos(fPos)), true
		);
		return 1;
	}
	
	public static Rotation parseRotation(String input) throws CommandSyntaxException {
		return switch (input.toLowerCase()) {
			case "0" -> Rotation.NONE;
			case "90" -> Rotation.CLOCKWISE_90;
			case "180" -> Rotation.CLOCKWISE_180;
			case "270" -> Rotation.COUNTERCLOCKWISE_90;
			default -> throw new SimpleCommandExceptionType(
				Component.translatable("commands.reignofnether.entity.rotation.invalid", input)).create();
		};
	}
	
	private static ArgumentBuilder<CommandSourceStack, ?> setUnitOwnerTail(NameResolver ownerResolver) {
		return setUnitOwnerTail(null, ownerResolver);
	}
	
	public static ArgumentBuilder<CommandSourceStack, ?> setUnitOwnerTail(NameResolver currentOwnerResolver, NameResolver newOwnerResolver) {
		return Commands.argument("from", BlockPosArgument.blockPos())
			.then(Commands.argument("to", BlockPosArgument.blockPos())
				.executes(ctx -> setUnitOwner(
					ctx,
					currentOwnerResolver != null ? currentOwnerResolver.resolve(ctx) : null,
					newOwnerResolver.resolve(ctx),
					BlockPosArgument.getLoadedBlockPos(ctx, "from"),
					BlockPosArgument.getLoadedBlockPos(ctx, "to")
				))
			);
	}
	
	private static ArgumentBuilder<CommandSourceStack, ?> buildingSelectionTail(NameResolver ownerResolver) {
		return Commands.argument("from", BlockPosArgument.blockPos())
			.then(Commands.argument("to", BlockPosArgument.blockPos())
				.executes(ctx -> setBuildingOwner(
					ctx,
					ownerResolver.resolve(ctx),
					BlockPosArgument.getLoadedBlockPos(ctx, "from"),
					BlockPosArgument.getLoadedBlockPos(ctx, "to")
				))
			);
	}
	
	
	public static String getPlayerName(ServerPlayer player) {
		return player.getName().getString();
	}

	// a map seat name means whoever plays that seat, or the seat itself when nobody does
	// a player selector's name; @s from a seat with no entity (a bot's or an offline player's building trigger)
	// is that seat's owner, so "rtsapi-change-resources wood 10 @s" works for every owner
	private static String selectorName(CommandContext<CommandSourceStack> ctx, String arg) throws CommandSyntaxException {
		try {
			return getPlayerName(EntityArgument.getPlayer(ctx, arg));
		} catch (CommandSyntaxException e) {
			String owner = ctx.getSource().getEntity() == null ? PlayerNameArgument.sourceOwner(ctx.getSource()) : "";
			if (owner.isEmpty())
				throw e;
			return owner;
		}
	}

	private static String seatName(String name) {
		String occupant = StartPosServerEvents.seatOccupant(name);
		return occupant != null ? occupant : name;
	}

	// seatName, and a co-commander acts as the owner they command with
	private static String resolveOwner(String name) {
		return PlayerRoles.ownerOf(seatName(name));
	}
	
	public static int placeBuilding(
		CommandContext<CommandSourceStack> ctx,
		String buildingName,
		String ownerName,
		boolean autoBuild,
		BlockPos pos,
		Rotation rotation
	) throws CommandSyntaxException {
		Building building = RonIds.building(buildingName);
		if (building == null) {
			throw UNKNOWN_BUILDING.create();
		}
		if (BuildingServerEvents.getServerLevel() == null) {
			throw NO_SERVER_LEVEL.create();
		}
		loadChunks(BuildingServerEvents.getServerLevel(), pos, 48);
		
		BuildingPlacement placement = BuildingServerEvents.placeBuilding(
			building,
			pos,
			rotation,
			ownerName,
			new int[0],
			false,
			false,
			true,
			true
		);
		if (placement == null) {
			ctx.getSource().sendFailure(Component.translatable("commands.reignofnether.building.place.unable", formatPos(pos)));
			return 0;
		}
		placement.selfBuilding = autoBuild;
		ctx.getSource().sendSuccess(
			() -> Component.translatable("commands.reignofnether.building.place.success", building.name, ownerName, formatPos(pos)),
			true
		);
		return 1;
	}
	
	// a map script may place or summon where nobody is: the chunks within radius blocks are loaded (from disk, or
	// generated) so it works; they unload again on their own, and a building's later blocks load theirs as they go up
	private static void loadChunks(ServerLevel level, BlockPos pos, int radius) {
		for (int cx = (pos.getX() - radius) >> 4; cx <= (pos.getX() + radius) >> 4; cx++)
			for (int cz = (pos.getZ() - radius) >> 4; cz <= (pos.getZ() + radius) >> 4; cz++)
				level.getChunk(cx, cz);
	}

	public static int destroyBuildingsAt(BlockPos pos, CommandSourceStack source) {
		int removed = 0;
		for (BuildingPlacement placement : new ArrayList<>(BuildingServerEvents.getBuildings())) {
			if (!placement.isPosInsideBuilding(pos))
				continue;
			placement.destroy(source.getLevel());
			removed++;
		}
		
		if (removed == 0) {
			source.sendFailure(Component.translatable("commands.reignofnether.building.not_found", formatPos(pos)));
		} else {
			int finalRemoved = removed;
			source.sendSuccess(
				() -> Component.translatable("commands.reignofnether.building.destroy.at", finalRemoved, formatPos(pos)),
				true
			);
		}
		return removed;
	}
	
	public static int setUnitOwner(
		CommandContext<CommandSourceStack> ctx,
		String currentOwnerName,
		String ownerName,
		BlockPos from,
		BlockPos to
	) {
		BlockPos min = min(from, to);
		BlockPos max = max(from, to);
		
		List<Integer> ids = new ArrayList<>();
		for (LivingEntity entity : UnitServerEvents.getAllUnits()) {
			if (entity instanceof Unit unit &&
				(currentOwnerName == null || unit.getOwnerName().equals(currentOwnerName)) &&
				isWithin(entity.getOnPos(), min, max)) {
				ids.add(entity.getId());
			}
		}
		var idArray = new int[ids.size()];
		for (int i = 0; i < idArray.length; i++) {
			idArray[i] = ids.get(i);
		}
		SandboxServer.setUnitOwner(idArray, ownerName);
		ctx.getSource().sendSuccess(
			() -> Component.translatable("commands.reignofnether.unit.assign.success", ids.size(), ownerName),
			true
		);
		return ids.size();
	}
	
	public static int setBuildingOwner(
		CommandContext<CommandSourceStack> ctx,
		String ownerName,
		BlockPos from,
		BlockPos to
	) {
		BlockPos min = min(from, to);
		BlockPos max = max(from, to);
		int changed = 0;
		for (BuildingPlacement placement : BuildingServerEvents.getBuildings()) {
			if (intersects(placement, min, max)) {
				placement.ownerName = ownerName;
				changed++;
			}
		}
		if (changed == 0) {
			ctx.getSource().sendFailure(Component.translatable("commands.reignofnether.building.selection.none"));
		} else {
			int finalChanged = changed;
			ctx.getSource().sendSuccess(
				() -> Component.translatable("commands.reignofnether.building.owner.update", finalChanged),
				true
			);
		}
		return changed;
	}
	
	public static int setAnchor(
		CommandContext<CommandSourceStack> ctx,
		BlockPos from,
		BlockPos to,
		BlockPos anchor
	) {
		int[] ids = collectUnitIds(from, to);
		SandboxServer.setAnchor(ids, anchor);
		ctx.getSource().sendSuccess(
			() -> Component.translatable("commands.reignofnether.unit.anchor.set.success", ids.length),
			true
		);
		return ids.length;
	}
	
	public static int removeAnchor(
		CommandContext<CommandSourceStack> ctx,
		BlockPos from,
		BlockPos to
	) {
		int[] ids = collectUnitIds(from, to);
		SandboxServer.removeAnchor(ids);
		ctx.getSource().sendSuccess(
			() -> Component.translatable("commands.reignofnether.unit.anchor.remove.success", ids.length),
			true
		);
		return ids.length;
	}
	
	private static int changeResources(
		CommandContext<CommandSourceStack> ctx,
		String resourceName,
		int amount,
		String playerName
	) throws CommandSyntaxException {
		ResourceName resource = resolveResource(resourceName);
		if (ResourcesServerEvents.resourcesList.stream().noneMatch(r -> r.ownerName.equals(playerName))) {
			ctx.getSource().sendFailure(Component.translatable("commands.reignofnether.player.unknown", playerName));
			return 0;
		}
		int food = resource == ResourceName.FOOD ? amount : 0;
		int wood = resource == ResourceName.WOOD ? amount : 0;
		int ore = resource == ResourceName.ORE ? amount : 0;
		int emerald = resource == ResourceName.EMERALD ? amount : 0;
		
		ResourcesServerEvents.addSubtractResources(new Resources(playerName, food, wood, ore, emerald));
		ctx.getSource().sendSuccess(
			() -> Component.translatable("commands.reignofnether.player.resource.add", Component.translatable("resources.reignofnether." + resource.name().toLowerCase()), amount, playerName),
			true
		);
		return 1;
	}
	
	private static int addResearch(
		CommandContext<CommandSourceStack> ctx,
		ResourceLocation researchItemName,
		String playerName
	) {
		ResearchServerEvents.addResearch(playerName, researchItemName);
		ctx.getSource().sendSuccess(
			() -> Component.translatable("commands.reignofnether.research.add.success", researchItemName, playerName),
			true
		);
		return 1;
	}
	
	private static int removeResearch(
		CommandContext<CommandSourceStack> ctx,
		ResourceLocation researchItemName,
		String playerName
	) {
		ResearchServerEvents.removeResearch(playerName, researchItemName);
		ctx.getSource().sendSuccess(
			() -> Component.translatable("commands.reignofnether.research.remove.success", researchItemName, playerName),
			true
		);
		return 1;
	}
	
	public static int setUnitSearchBehaviour(
		CommandContext<CommandSourceStack> ctx,
		String ownerName,
		BlockPos from,
		BlockPos to,
		String behaviourName
	) {
		EnemySearchBehaviour behaviour = EnemySearchBehaviour.valueOf(behaviourName.trim().toUpperCase());
		BlockPos min = min(from, to);
		BlockPos max = max(from, to);
		
		int changed = 0;
		for (LivingEntity entity : UnitServerEvents.getAllUnits()) {
			if (entity instanceof AttackerUnit attacker
				&& entity instanceof Unit unit
				&& unit.getOwnerName().equals(ownerName)
				&& isWithin(entity.getOnPos(), min, max)) {
				Unit.fullResetBehaviours(unit);
				attacker.setEnemySearchBehaviour(behaviour);
				changed++;
			}
		}
		if (changed == 0) {
			ctx.getSource().sendFailure(Component.translatable("commands.reignofnether.unit.attacker.not_found", ownerName));
		} else {
			int finalChanged = changed;
			ctx.getSource().sendSuccess(
				() -> Component.translatable("commands.reignofnether.behaviour.set", behaviour.name(), finalChanged),
				true
			);
		}
		return changed;
	}
	
	private static int setRTSCamera(
		CommandContext<CommandSourceStack> ctx,
		String playerName,
		Boolean value
	) {
		PlayerClientboundPacket.setRTSCamera(playerName, value);
		ctx.getSource().sendSuccess(
			() -> Component.translatable("commands.reignofnether.player.rts_camera.set", value, playerName),
			true
		);
		return 1;
	}
	
	private static int[] collectUnitIds(BlockPos from, BlockPos to) {
		BlockPos min = min(from, to);
		BlockPos max = max(from, to);
		List<Integer> ids = new ArrayList<>();
		for (LivingEntity entity : UnitServerEvents.getAllUnits()) {
			if (entity instanceof Unit && isWithin(entity.getOnPos(), min, max)) {
				ids.add(entity.getId());
			}
		}
		
		var idArray = new int[ids.size()];
		for (int i = 0; i < idArray.length; i++) {
			idArray[i] = ids.get(i);
		}
		return idArray;
	}
	
	
	public static int setStartingTeamsMode(
		CommandContext<CommandSourceStack> ctx,
		String mode
	) {
		if (StartPosServerEvents.isStartingGame()) {
			return 0;
		}
		if (RTSMapInfoServerEvents.rtsMapInfo == null) {
			ctx.getSource().sendFailure(Component.translatable("commands.reignofnether.rtsmap.not_load"));
			return 0;
		}
		if (!RTSMapInfoServerEvents.rtsMapInfo.supportsMode(mode)) {
			ctx.getSource().sendFailure(Component.translatable("commands.reignofnether.rtsmap.unknown_mode", mode));
			return 0;
		}
		RTSMapInfoServerEvents.rtsMapInfo.setSelectedMode(mode);
		RTSMapInfoClientboundPacket.sendValue(RTSMapInfoAction.SET_MODE, RTSMapInfoServerEvents.rtsMapInfo.getSelectedMode());
		ctx.getSource().sendSuccess(
			() -> Component.translatable("commands.reignofnether.rtsmap.starting_team_mode.set", mode),
			true
		);
		StartPosServerEvents.loadPositionsFromMapInfo();
		return 1;
	}

	public static int setAlliance(
		CommandContext<CommandSourceStack> ctx,
		boolean value,
		String playerName1,
		String playerName2
	) {
		if (playerName1.equals(playerName2)) {
			ctx.getSource().sendFailure(Component.translatable("commands.reignofnether.player.ally_self"));
			return 0;
		}

		boolean alreadyAllied = AlliancesServerEvents.isAllied(playerName1, playerName2);

		if (value) {
			if (alreadyAllied) {
				ctx.getSource().sendFailure(Component.translatable("commands.reignofnether.player.ally.already", playerName1, playerName2));
				return 0;
			}
			AlliancesServerEvents.addAlliance(playerName1, playerName2);
			ctx.getSource().sendSuccess(
					() -> Component.translatable("commands.reignofnether.player.ally.success", playerName1, playerName2),
					true
			);
		} else {
			if (!alreadyAllied) {
				ctx.getSource().sendFailure(Component.translatable("commands.reignofnether.player.ally.not_allied", playerName1, playerName2));
				return 0;
			}
			AlliancesServerEvents.removeAlliance(playerName1, playerName2);
			ctx.getSource().sendSuccess(
					() -> Component.translatable("commands.reignofnether.player.unally.success", playerName1, playerName2),
					true
			);
		}
		return 1;
	}


	private static ResourceName resolveResource(String name) throws CommandSyntaxException {
		try {
			return ResourceName.valueOf(name.trim().toUpperCase());
		} catch (IllegalArgumentException ex) {
			throw UNKNOWN_RESOURCE.create();
		}
	}
	
	private static BlockPos min(BlockPos a, BlockPos b) {
		return new BlockPos(
			Math.min(a.getX(), b.getX()),
			Math.min(a.getY(), b.getY()),
			Math.min(a.getZ(), b.getZ())
		);
	}
	
	private static BlockPos max(BlockPos a, BlockPos b) {
		return new BlockPos(
			Math.max(a.getX(), b.getX()),
			Math.max(a.getY(), b.getY()),
			Math.max(a.getZ(), b.getZ())
		);
	}
	
	private static boolean isWithin(BlockPos target, BlockPos min, BlockPos max) {
		return target.getX() >= min.getX() && target.getX() <= max.getX()
			&& target.getY() >= min.getY() && target.getY() <= max.getY()
			&& target.getZ() >= min.getZ() && target.getZ() <= max.getZ();
	}
	
	private static boolean intersects(BuildingPlacement placement, BlockPos min, BlockPos max) {
		BlockPos bMin = placement.minCorner;
		BlockPos bMax = placement.maxCorner;
		return !(bMax.getX() < min.getX() || bMin.getX() > max.getX()
			|| bMax.getY() < min.getY() || bMin.getY() > max.getY()
			|| bMax.getZ() < min.getZ() || bMin.getZ() > max.getZ());
	}
	
	private static String formatPos(BlockPos pos) {
		return "(" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + ")";
	}
	
	@FunctionalInterface
	public interface NameResolver {
		String resolve(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException;
	}
}

