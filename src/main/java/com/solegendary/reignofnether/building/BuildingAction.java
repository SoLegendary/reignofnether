package com.solegendary.reignofnether.building;

// actions that can be done to Building objects themselves
public enum BuildingAction {
    PLACE, // provide serverside building data to client (on new placement and sync existing buildings for new logins)
    PLACE_AND_QUEUE, // PLACE but add to the worker's queue action
    PLACE_CUSTOM, // custom building; itemName == structure name instead of a building registry key
    PLACE_AND_QUEUE_CUSTOM,
    DESTROY, // WIP building cancelled by owner or destroyed by someone
    REMOVE, // removes a building withouit destroying its blocks
    SYNC_BLOCKS_AND_OWNER, // sync client building health with server (client doesn't always have the blocks loaded to check natively)
    SYNC_GUARD_RESPAWN, // sync the ticks left until a tower's dead guard respawns
    SET_RALLY_POINT,
    SET_ATTACK_RALLY_POINT,
    ADD_RALLY_POINT,
    ADD_ATTACK_RALLY_POINT,
    SET_RALLY_POINT_ENTITY,
    START_PRODUCTION, // start ProductionItem
    COMPLETE_PRODUCTION, // don't let client complete items themselves, only via reflected clientbound packets for consistency
    CANCEL_PRODUCTION, // remove ProductionItem from front of queue
    CANCEL_BACK_PRODUCTION, // remove ProductionItem from back of queue
    CHECK_STOCKPILE_CHEST, // check stockpile chests for resources to consume
    CHANGE_PORTAL, // changes a portal clientside to match server when another player upgrades it
    CHANGE_BEACON,
    CHANGE_STRUCTURE,
    REQUEST_REPLACEMENT, // if the client is missing a building for some reason, ask the server to resend a PLACE packet
    REQUEST_PRODUCTION_SYNC, // request that any-in progress production be resynced to client
    CLEAR_PRODUCTION // run when a serverside building completes its last production item to resync the client's queue
}
