package dev.gdinizds.discordweatherbot.domain.model;

import java.util.List;
import java.util.Map;

public record OutboundResponse(
        String responseType,
        String interactionToken,
        String messageId,
        String channelId,
        String correlationId,
        Boolean finished,
        List<Map<String, Object>> components
) {
    public static OutboundResponse reply(String interactionToken,
                                         String messageId,
                                         String channelId,
                                         String correlationId,
                                         List<Map<String, Object>> components) {
        return new OutboundResponse("REPLY", interactionToken, messageId, channelId, correlationId, true, components);
    }

    public static OutboundResponse updateMessage(String interactionToken,
                                                 String messageId,
                                                 String channelId,
                                                 String correlationId,
                                                 List<Map<String, Object>> components) {
        return new OutboundResponse("UPDATE_MESSAGE", interactionToken, messageId, channelId, correlationId, true, components);
    }

    public static OutboundResponse ephemeralReply(String interactionToken,
                                                  String messageId,
                                                  String channelId,
                                                  String correlationId,
                                                  List<Map<String, Object>> components) {
        if (interactionToken != null && !interactionToken.isBlank()) {
            return new OutboundResponse("EPHEMERAL_REPLY", interactionToken, null, null, correlationId, true, components);
        }
        return new OutboundResponse("REPLY", null, messageId, channelId, correlationId, true, components);
    }
}
