package com.lacmi.client.feature.misc;

import com.lacmi.client.core.ModuleManager;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Watches received server messages for event announcements.
 *
 * EventHelper does not guess an event schedule or query an undocumented
 * server endpoint. It only parses information actually announced by the
 * server, remembers the latest announced anarchy number and presents the
 * server's /event command as a local suggestion.
 *
 * The suggested command is displayed locally. It is never sent to a server
 * automatically.
 */
public final class EventHelper {
    private static final Pattern EVENT_CONTEXT_PATTERN = Pattern.compile(
            "(?iu)(?:[еи]вент|event|событи[ея]|ближайш|скоро|начина|начн[её]т|старт)"
    );

    private static final Pattern ANARCHY_NUMBER_PATTERN = Pattern.compile(
            "(?iu)(?:анарх(?:ия|ии|ию|ке)?|анке|anarchy)\\s*(?:[#№:]\\s*)?(\\d{1,3})\\b"
    );

    private static boolean initialized;

    private static volatile String latestCommand;
    private static volatile String latestSourceMessage;

    private EventHelper() {
    }

    /**
     * Registers listeners for both server system messages and ordinary chat.
     */
    public static void initialize() {
        if (initialized) {
            return;
        }

        initialized = true;

        ClientReceiveMessageEvents.GAME.register((message, overlay) ->
                inspectMessage(message.getString())
        );

        ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, parameters, receivedAt) ->
                inspectMessage(message.getString())
        );
    }

    private static void inspectMessage(String receivedMessage) {
        if (receivedMessage == null || receivedMessage.isBlank()) {
            return;
        }

        if (!ModuleManager.isEnabled("event_helper")) {
            return;
        }

        String normalizedMessage = receivedMessage.toLowerCase(Locale.ROOT);

        if (!EVENT_CONTEXT_PATTERN.matcher(normalizedMessage).find()) {
            return;
        }

        Matcher anarchyMatcher = ANARCHY_NUMBER_PATTERN.matcher(normalizedMessage);

        if (!anarchyMatcher.find()) {
            return;
        }

        int anarchyNumber;

        try {
            anarchyNumber = Integer.parseInt(anarchyMatcher.group(1));
        } catch (NumberFormatException exception) {
            return;
        }

        if (anarchyNumber < 1 || anarchyNumber > 999) {
            return;
        }

        String suggestedCommand = "/event";

        if (suggestedCommand.equals(latestCommand)
                && receivedMessage.equals(latestSourceMessage)) {
            return;
        }

        latestCommand = suggestedCommand;
        latestSourceMessage = receivedMessage;

        MinecraftClient client = MinecraftClient.getInstance();

        client.execute(() -> publishDetection(client, suggestedCommand, anarchyNumber));
    }

    private static void publishDetection(
            MinecraftClient client,
            String suggestedCommand,
            int anarchyNumber
    ) {
        if (client.player == null) {
            return;
        }

        String chatMessage = "Lacmi EventHelper: событие на анархии " + anarchyNumber
                + " — команда " + suggestedCommand;

        boolean notifyChat = ModuleManager
                .getBooleanSetting("event_helper", "notify_chat")
                .map(setting -> setting.getValue())
                .orElse(true);

        boolean notifyOverlay = ModuleManager
                .getBooleanSetting("event_helper", "notify_overlay")
                .map(setting -> setting.getValue())
                .orElse(false);

        if (notifyChat) {
            client.player.sendMessage(Text.literal(chatMessage), false);
        }

        if (notifyOverlay && client.inGameHud != null) {
            client.inGameHud.setOverlayMessage(
                    Text.literal("Event: " + suggestedCommand + " | Anarchy " + anarchyNumber),
                    false
            );
        }
    }

    /**
     * Returns the most recently parsed command, or null if no announcement
     * has been seen during this client session.
     */
    public static String getLatestCommand() {
        return latestCommand;
    }
}
