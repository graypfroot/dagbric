package daggry.loader;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundAddExperienceOrbPacket;
import net.minecraft.network.protocol.game.ClientboundAddPlayerPacket;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.network.protocol.game.ClientboundAwardStatsPacket;
import net.minecraft.network.protocol.game.ClientboundBlockChangedAckPacket;
import net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundBlockEventPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.network.protocol.game.ClientboundChangeDifficultyPacket;
import net.minecraft.network.protocol.game.ClientboundChunksBiomesPacket;
import net.minecraft.network.protocol.game.ClientboundClearTitlesPacket;
import net.minecraft.network.protocol.game.ClientboundCommandSuggestionsPacket;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundCooldownPacket;
import net.minecraft.network.protocol.game.ClientboundCustomChatCompletionsPacket;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundDeleteChatPacket;
import net.minecraft.network.protocol.game.ClientboundDisguisedChatPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.protocol.game.ClientboundHorseScreenOpenPacket;
import net.minecraft.network.protocol.game.ClientboundHurtAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundInitializeBorderPacket;
import net.minecraft.network.protocol.game.ClientboundKeepAlivePacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundMapItemDataPacket;
import net.minecraft.network.protocol.game.ClientboundMerchantOffersPacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ClientboundOpenBookPacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.network.protocol.game.ClientboundOpenSignEditorPacket;
import net.minecraft.network.protocol.game.ClientboundPingPacket;
import net.minecraft.network.protocol.game.ClientboundPlaceGhostRecipePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerAbilitiesPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerChatPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerCombatEndPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerCombatEnterPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerCombatKillPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerLookAtPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundRecipePacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundResourcePackPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundRotateHeadPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSelectAdvancementsTabPacket;
import net.minecraft.network.protocol.game.ClientboundServerDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetBorderCenterPacket;
import net.minecraft.network.protocol.game.ClientboundSetBorderLerpSizePacket;
import net.minecraft.network.protocol.game.ClientboundSetBorderSizePacket;
import net.minecraft.network.protocol.game.ClientboundSetBorderWarningDelayPacket;
import net.minecraft.network.protocol.game.ClientboundSetBorderWarningDistancePacket;
import net.minecraft.network.protocol.game.ClientboundSetCameraPacket;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheCenterPacket;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheRadiusPacket;
import net.minecraft.network.protocol.game.ClientboundSetDefaultSpawnPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetDisplayObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityLinkPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.network.protocol.game.ClientboundSetObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket;
import net.minecraft.network.protocol.game.ClientboundSetScorePacket;
import net.minecraft.network.protocol.game.ClientboundSetSimulationDistancePacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ClientboundTabListPacket;
import net.minecraft.network.protocol.game.ClientboundTagQueryPacket;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAdvancementsPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateEnabledFeaturesPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateRecipesPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateTagsPacket;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundBlockEntityTagQuery;
import net.minecraft.network.protocol.game.ServerboundChangeDifficultyPacket;
import net.minecraft.network.protocol.game.ServerboundChatAckPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import net.minecraft.network.protocol.game.ServerboundChatSessionUpdatePacket;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.network.protocol.game.ServerboundClientInformationPacket;
import net.minecraft.network.protocol.game.ServerboundCommandSuggestionPacket;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ServerboundEditBookPacket;
import net.minecraft.network.protocol.game.ServerboundEntityTagQuery;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundJigsawGeneratePacket;
import net.minecraft.network.protocol.game.ServerboundKeepAlivePacket;
import net.minecraft.network.protocol.game.ServerboundLockDifficultyPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ServerboundPaddleBoatPacket;
import net.minecraft.network.protocol.game.ServerboundPickItemPacket;
import net.minecraft.network.protocol.game.ServerboundPlaceRecipePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerAbilitiesPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundPongPacket;
import net.minecraft.network.protocol.game.ServerboundRecipeBookChangeSettingsPacket;
import net.minecraft.network.protocol.game.ServerboundRecipeBookSeenRecipePacket;
import net.minecraft.network.protocol.game.ServerboundRenameItemPacket;
import net.minecraft.network.protocol.game.ServerboundResourcePackPacket;
import net.minecraft.network.protocol.game.ServerboundSeenAdvancementsPacket;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.network.protocol.game.ServerboundSetBeaconPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundSetCommandBlockPacket;
import net.minecraft.network.protocol.game.ServerboundSetCommandMinecartPacket;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.network.protocol.game.ServerboundSetJigsawBlockPacket;
import net.minecraft.network.protocol.game.ServerboundSetStructureBlockPacket;
import net.minecraft.network.protocol.game.ServerboundSignUpdatePacket;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.network.protocol.game.ServerboundTeleportToEntityPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

final class PacketNames {
    private static final Map<Class<?>, String> NAMES = new HashMap<>();
    static final Set<String> ALL;

    static {
        NAMES.put(ClientboundAddEntityPacket.class, "add_entity");
        NAMES.put(ClientboundAddExperienceOrbPacket.class, "add_experience_orb");
        NAMES.put(ClientboundAnimatePacket.class, "animate");
        NAMES.put(ClientboundAwardStatsPacket.class, "award_stats");
        NAMES.put(ClientboundBlockChangedAckPacket.class, "block_changed_ack");
        NAMES.put(ClientboundBlockDestructionPacket.class, "block_destruction");
        NAMES.put(ClientboundBlockEntityDataPacket.class, "block_entity_data");
        NAMES.put(ClientboundBlockEventPacket.class, "block_event");
        NAMES.put(ClientboundBlockUpdatePacket.class, "block_update");
        NAMES.put(ClientboundBossEventPacket.class, "boss_event");
        NAMES.put(ClientboundChangeDifficultyPacket.class, "change_difficulty");
        NAMES.put(ClientboundChunksBiomesPacket.class, "chunks_biomes");
        NAMES.put(ClientboundClearTitlesPacket.class, "clear_titles");
        NAMES.put(ClientboundCommandSuggestionsPacket.class, "command_suggestions");
        NAMES.put(ClientboundCommandsPacket.class, "commands");
        NAMES.put(ClientboundContainerClosePacket.class, "container_close");
        NAMES.put(ClientboundContainerSetContentPacket.class, "container_set_content");
        NAMES.put(ClientboundContainerSetDataPacket.class, "container_set_data");
        NAMES.put(ClientboundContainerSetSlotPacket.class, "container_set_slot");
        NAMES.put(ClientboundCooldownPacket.class, "cooldown");
        NAMES.put(ClientboundCustomChatCompletionsPacket.class, "custom_chat_completions");
        NAMES.put(ClientboundCustomPayloadPacket.class, "custom_payload");
        NAMES.put(ClientboundDamageEventPacket.class, "damage_event");
        NAMES.put(ClientboundDeleteChatPacket.class, "delete_chat");
        NAMES.put(ClientboundDisguisedChatPacket.class, "disguised_chat");
        NAMES.put(ClientboundEntityEventPacket.class, "entity_event");
        NAMES.put(ClientboundExplodePacket.class, "explode");
        NAMES.put(ClientboundForgetLevelChunkPacket.class, "forget_level_chunk");
        NAMES.put(ClientboundGameEventPacket.class, "game_event");
        NAMES.put(ClientboundHorseScreenOpenPacket.class, "mount_screen_open");
        NAMES.put(ClientboundHurtAnimationPacket.class, "hurt_animation");
        NAMES.put(ClientboundInitializeBorderPacket.class, "initialize_border");
        NAMES.put(ClientboundKeepAlivePacket.class, "keep_alive");
        NAMES.put(ClientboundLevelChunkWithLightPacket.class, "level_chunk_with_light");
        NAMES.put(ClientboundLevelEventPacket.class, "level_event");
        NAMES.put(ClientboundLevelParticlesPacket.class, "level_particles");
        NAMES.put(ClientboundLightUpdatePacket.class, "light_update");
        NAMES.put(ClientboundLoginPacket.class, "login");
        NAMES.put(ClientboundMapItemDataPacket.class, "map_item_data");
        NAMES.put(ClientboundMerchantOffersPacket.class, "merchant_offers");
        NAMES.put(ClientboundMoveEntityPacket.Pos.class, "move_entity_pos");
        NAMES.put(ClientboundMoveEntityPacket.PosRot.class, "move_entity_pos_rot");
        NAMES.put(ClientboundMoveEntityPacket.Rot.class, "move_entity_rot");
        NAMES.put(ClientboundMoveVehiclePacket.class, "move_vehicle");
        NAMES.put(ClientboundOpenBookPacket.class, "open_book");
        NAMES.put(ClientboundOpenScreenPacket.class, "open_screen");
        NAMES.put(ClientboundOpenSignEditorPacket.class, "open_sign_editor");
        NAMES.put(ClientboundPingPacket.class, "ping");
        NAMES.put(ClientboundPlaceGhostRecipePacket.class, "place_ghost_recipe");
        NAMES.put(ClientboundPlayerAbilitiesPacket.class, "player_abilities");
        NAMES.put(ClientboundPlayerChatPacket.class, "player_chat");
        NAMES.put(ClientboundPlayerCombatEndPacket.class, "player_combat_end");
        NAMES.put(ClientboundPlayerCombatEnterPacket.class, "player_combat_enter");
        NAMES.put(ClientboundPlayerCombatKillPacket.class, "player_combat_kill");
        NAMES.put(ClientboundPlayerInfoRemovePacket.class, "player_info_remove");
        NAMES.put(ClientboundPlayerInfoUpdatePacket.class, "player_info_update");
        NAMES.put(ClientboundPlayerLookAtPacket.class, "player_look_at");
        NAMES.put(ClientboundPlayerPositionPacket.class, "player_position");
        NAMES.put(ClientboundRecipePacket.class, "recipe");
        NAMES.put(ClientboundRemoveEntitiesPacket.class, "remove_entities");
        NAMES.put(ClientboundRemoveMobEffectPacket.class, "remove_mob_effect");
        NAMES.put(ClientboundRespawnPacket.class, "respawn");
        NAMES.put(ClientboundRotateHeadPacket.class, "rotate_head");
        NAMES.put(ClientboundSectionBlocksUpdatePacket.class, "section_blocks_update");
        NAMES.put(ClientboundSelectAdvancementsTabPacket.class, "select_advancements_tab");
        NAMES.put(ClientboundServerDataPacket.class, "server_data");
        NAMES.put(ClientboundSetActionBarTextPacket.class, "set_action_bar_text");
        NAMES.put(ClientboundSetBorderCenterPacket.class, "set_border_center");
        NAMES.put(ClientboundSetBorderLerpSizePacket.class, "set_border_lerp_size");
        NAMES.put(ClientboundSetBorderSizePacket.class, "set_border_size");
        NAMES.put(ClientboundSetBorderWarningDelayPacket.class, "set_border_warning_delay");
        NAMES.put(ClientboundSetBorderWarningDistancePacket.class, "set_border_warning_distance");
        NAMES.put(ClientboundSetCameraPacket.class, "set_camera");
        NAMES.put(ClientboundSetCarriedItemPacket.class, "set_held_slot");
        NAMES.put(ClientboundSetChunkCacheCenterPacket.class, "set_chunk_cache_center");
        NAMES.put(ClientboundSetChunkCacheRadiusPacket.class, "set_chunk_cache_radius");
        NAMES.put(ClientboundSetDefaultSpawnPositionPacket.class, "set_default_spawn_position");
        NAMES.put(ClientboundSetDisplayObjectivePacket.class, "set_display_objective");
        NAMES.put(ClientboundSetEntityDataPacket.class, "set_entity_data");
        NAMES.put(ClientboundSetEntityLinkPacket.class, "set_entity_link");
        NAMES.put(ClientboundSetEntityMotionPacket.class, "set_entity_motion");
        NAMES.put(ClientboundSetEquipmentPacket.class, "set_equipment");
        NAMES.put(ClientboundSetExperiencePacket.class, "set_experience");
        NAMES.put(ClientboundSetHealthPacket.class, "set_health");
        NAMES.put(ClientboundSetObjectivePacket.class, "set_objective");
        NAMES.put(ClientboundSetPassengersPacket.class, "set_passengers");
        NAMES.put(ClientboundSetPlayerTeamPacket.class, "set_player_team");
        NAMES.put(ClientboundSetScorePacket.class, "set_score");
        NAMES.put(ClientboundSetSimulationDistancePacket.class, "set_simulation_distance");
        NAMES.put(ClientboundSetSubtitleTextPacket.class, "set_subtitle_text");
        NAMES.put(ClientboundSetTimePacket.class, "set_time");
        NAMES.put(ClientboundSetTitleTextPacket.class, "set_title_text");
        NAMES.put(ClientboundSetTitlesAnimationPacket.class, "set_titles_animation");
        NAMES.put(ClientboundSoundEntityPacket.class, "sound_entity");
        NAMES.put(ClientboundSoundPacket.class, "sound");
        NAMES.put(ClientboundStopSoundPacket.class, "stop_sound");
        NAMES.put(ClientboundSystemChatPacket.class, "system_chat");
        NAMES.put(ClientboundTabListPacket.class, "tab_list");
        NAMES.put(ClientboundTagQueryPacket.class, "tag_query");
        NAMES.put(ClientboundTakeItemEntityPacket.class, "take_item_entity");
        NAMES.put(ClientboundTeleportEntityPacket.class, "teleport_entity");
        NAMES.put(ClientboundUpdateAdvancementsPacket.class, "update_advancements");
        NAMES.put(ClientboundUpdateAttributesPacket.class, "update_attributes");
        NAMES.put(ClientboundUpdateMobEffectPacket.class, "update_mob_effect");
        NAMES.put(ClientboundUpdateRecipesPacket.class, "update_recipes");
        NAMES.put(ClientboundUpdateTagsPacket.class, "update_tags");
        NAMES.put(ClientboundUpdateEnabledFeaturesPacket.class, "update_enabled_features");
        NAMES.put(ClientboundResourcePackPacket.class, "resource_pack_push");
        NAMES.put(ClientboundAddPlayerPacket.class, "add_entity");
        NAMES.put(ServerboundAcceptTeleportationPacket.class, "accept_teleportation");
        NAMES.put(ServerboundChangeDifficultyPacket.class, "change_difficulty");
        NAMES.put(ServerboundChatAckPacket.class, "chat_ack");
        NAMES.put(ServerboundChatCommandPacket.class, "chat_command");
        NAMES.put(ServerboundChatPacket.class, "chat");
        NAMES.put(ServerboundChatSessionUpdatePacket.class, "chat_session_update");
        NAMES.put(ServerboundClientCommandPacket.class, "client_command");
        NAMES.put(ServerboundClientInformationPacket.class, "client_information");
        NAMES.put(ServerboundCommandSuggestionPacket.class, "command_suggestion");
        NAMES.put(ServerboundContainerButtonClickPacket.class, "container_button_click");
        NAMES.put(ServerboundContainerClickPacket.class, "container_click");
        NAMES.put(ServerboundContainerClosePacket.class, "container_close");
        NAMES.put(ServerboundCustomPayloadPacket.class, "custom_payload");
        NAMES.put(ServerboundEditBookPacket.class, "edit_book");
        NAMES.put(ServerboundInteractPacket.class, "interact");
        NAMES.put(ServerboundJigsawGeneratePacket.class, "jigsaw_generate");
        NAMES.put(ServerboundKeepAlivePacket.class, "keep_alive");
        NAMES.put(ServerboundLockDifficultyPacket.class, "lock_difficulty");
        NAMES.put(ServerboundMovePlayerPacket.Pos.class, "move_player_pos");
        NAMES.put(ServerboundMovePlayerPacket.PosRot.class, "move_player_pos_rot");
        NAMES.put(ServerboundMovePlayerPacket.Rot.class, "move_player_rot");
        NAMES.put(ServerboundMovePlayerPacket.StatusOnly.class, "move_player_status_only");
        NAMES.put(ServerboundMoveVehiclePacket.class, "move_vehicle");
        NAMES.put(ServerboundPaddleBoatPacket.class, "paddle_boat");
        NAMES.put(ServerboundPickItemPacket.class, "pick_item_from_block");
        NAMES.put(ServerboundPlaceRecipePacket.class, "place_recipe");
        NAMES.put(ServerboundPlayerAbilitiesPacket.class, "player_abilities");
        NAMES.put(ServerboundPlayerActionPacket.class, "player_action");
        NAMES.put(ServerboundPlayerCommandPacket.class, "player_command");
        NAMES.put(ServerboundPlayerInputPacket.class, "player_input");
        NAMES.put(ServerboundPongPacket.class, "pong");
        NAMES.put(ServerboundRecipeBookChangeSettingsPacket.class, "recipe_book_change_settings");
        NAMES.put(ServerboundRecipeBookSeenRecipePacket.class, "recipe_book_seen_recipe");
        NAMES.put(ServerboundRenameItemPacket.class, "rename_item");
        NAMES.put(ServerboundResourcePackPacket.class, "resource_pack");
        NAMES.put(ServerboundSeenAdvancementsPacket.class, "seen_advancements");
        NAMES.put(ServerboundSelectTradePacket.class, "select_trade");
        NAMES.put(ServerboundSetBeaconPacket.class, "set_beacon");
        NAMES.put(ServerboundSetCarriedItemPacket.class, "set_carried_item");
        NAMES.put(ServerboundSetCommandBlockPacket.class, "set_command_block");
        NAMES.put(ServerboundSetCommandMinecartPacket.class, "set_command_minecart");
        NAMES.put(ServerboundSetCreativeModeSlotPacket.class, "set_creative_mode_slot");
        NAMES.put(ServerboundSetJigsawBlockPacket.class, "set_jigsaw_block");
        NAMES.put(ServerboundSetStructureBlockPacket.class, "set_structure_block");
        NAMES.put(ServerboundSignUpdatePacket.class, "sign_update");
        NAMES.put(ServerboundSwingPacket.class, "punch");
        NAMES.put(ServerboundTeleportToEntityPacket.class, "teleport_to_entity");
        NAMES.put(ServerboundUseItemOnPacket.class, "use_item_on");
        NAMES.put(ServerboundUseItemPacket.class, "use_item");
        NAMES.put(ServerboundBlockEntityTagQuery.class, "block_entity_tag_query");
        NAMES.put(ServerboundEntityTagQuery.class, "entity_tag_query");
        ALL = new HashSet<>(NAMES.values());
        ALL.add("attack");
    }

    private static final class Kind implements ServerboundInteractPacket.Handler {
        private boolean attack;

        @Override
        public void onInteraction(InteractionHand hand) {}

        @Override
        public void onInteraction(InteractionHand hand, Vec3 at) {}

        @Override
        public void onAttack() {
            attack = true;
        }
    }

    static String of(Packet<?> packet) {
        if (packet instanceof ServerboundInteractPacket interact) {
            Kind kind = new Kind();
            interact.dispatch(kind);
            if (kind.attack) return "attack";
        }
        return NAMES.get(packet.getClass());
    }

    static int sequence(Packet<?> packet) {
        if (packet instanceof ServerboundPlayerActionPacket action) return action.getSequence();
        if (packet instanceof ServerboundUseItemOnPacket use) return use.getSequence();
        return packet instanceof ServerboundUseItemPacket use ? use.getSequence() : -1;
    }

    static BlockHitResult hit(ServerboundUseItemOnPacket packet) {
        return packet.getHitResult();
    }

    static Entity target(Packet<?> packet, ServerLevel level) {
        return packet instanceof ServerboundInteractPacket interact ? interact.getTarget(level) : null;
    }

    static void drop(Packet<?> packet) {
        if (packet instanceof ServerboundCustomPayloadPacket payload) payload.getData().release();
    }

    static Packet<?> vehicle(Entity vehicle) {
        return new ClientboundMoveVehiclePacket(vehicle);
    }

    static Packet<?> slot(ServerPlayer player) {
        return new ClientboundSetCarriedItemPacket(player.getInventory().selected);
    }
}
