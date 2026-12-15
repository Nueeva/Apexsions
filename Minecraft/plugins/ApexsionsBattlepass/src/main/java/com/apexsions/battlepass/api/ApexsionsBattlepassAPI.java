package com.apexsions.battlepass.api;

import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Public service interface for ApexsionsBattlepass.
 */
public interface ApexsionsBattlepassAPI {

    int getCurrentSeasonId();

    int getPlayerTier(@NotNull UUID uuid);

    int getPlayerXp(@NotNull UUID uuid);

    void addPlayerXp(@NotNull UUID uuid, int xp);

    boolean hasPremiumPass(@NotNull UUID uuid);

    boolean hasPass(@NotNull UUID uuid, @NotNull String passId);

    @NotNull
    String getPlayerHighestPassId(@NotNull UUID uuid);

    @NotNull
    String getPlayerHighestPassDisplayName(@NotNull UUID uuid);

    int getPlayerPoints(@NotNull UUID uuid);

    void addPlayerPoints(@NotNull UUID uuid, int points);

    boolean removePlayerPoints(@NotNull UUID uuid, int points);

    /**
     * Advances matching Battlepass quests from external plugins (e.g. ApexsionsFishing FISH,
     * ApexsionsCustomEnchants ENCHANT_ITEM, ApexsionsCrates CUSTOM).
     */
    default void incrementQuestProgress(@NotNull org.bukkit.entity.Player player, @NotNull String objectiveType, @org.jetbrains.annotations.Nullable String target, int amount) {}
}
