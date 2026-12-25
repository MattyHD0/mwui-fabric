package dev.mwtty.mwui.hud;

/** Where an overlay is drawn relative to the vanilla HUD. */
public enum HudLayer {
    /** Behind the hotbar, hearts and everything else. */
    BEHIND_VANILLA,
    /** Over the hotbar, scoreboard and titles, but under the chat and the player list. */
    BELOW_CHAT,
    /** Over the whole vanilla HUD, chat included. */
    ABOVE_VANILLA
}
