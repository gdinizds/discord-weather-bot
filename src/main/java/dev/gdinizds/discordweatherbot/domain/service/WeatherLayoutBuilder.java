package dev.gdinizds.discordweatherbot.domain.service;

import dev.gdinizds.discordweatherbot.domain.model.CurrentWeather;
import dev.gdinizds.discordweatherbot.domain.model.DailyForecast;
import dev.gdinizds.discordweatherbot.domain.model.Location;
import dev.gdinizds.discordweatherbot.domain.model.WeatherSession;
import dev.gdinizds.discordweatherbot.domain.service.WeatherCodeTranslator.WeatherCondition;

import java.time.DayOfWeek;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class WeatherLayoutBuilder {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final int TEXT_DISPLAY = 10;
    private static final int SEPARATOR = 14;
    private static final int CONTAINER = 17;
    private static final int ACTION_ROW = 1;
    private static final int BUTTON = 2;
    private static final int STYLE_PRIMARY = 1;
    private static final int STYLE_SECONDARY = 2;
    private static final int SPACING_SMALL = 1;

    private static final int COLOR_INFO = 0x3B82F6;
    private static final int COLOR_ERROR = 0xED4245;
    private static final int COLOR_SUCCESS = 0x10B981;

    public record RenderedWeather(List<Map<String, Object>> components) {}

    public RenderedWeather render(WeatherSession session, CurrentWeather current) {
        int index = session.currentDayIndex();
        List<DailyForecast> daily = session.daily();
        DailyForecast targetDay = daily.get(Math.min(index, daily.size() - 1));
        Location location = session.location();
        boolean today = index == 0 && current != null;

        WeatherCondition condition = WeatherCodeTranslator.translate(targetDay.weatherCode());

        String headline = today
                ? "### " + formatTemp(current.temperature()) + " · " + condition.emoji() + " " + condition.description()
                : "### " + condition.emoji() + " " + condition.description();

        StringBuilder details = new StringBuilder();
        details.append("🌡️ **Máx / Mín:** 🔺 ").append(formatTemp(targetDay.tempMax()))
                .append(" / 🔻 ").append(formatTemp(targetDay.tempMin())).append("\n");

        if (today) {
            details.append("♨️ **Sensação:** ").append(formatTemp(current.apparentTemperature())).append("\n");
        } else {
            details.append("♨️ **Sensação:** 🔺 ").append(formatTemp(targetDay.apparentTempMax()))
                    .append(" / 🔻 ").append(formatTemp(targetDay.apparentTempMin())).append("\n");
        }

        details.append("💨 **Vento Máx:** ").append(targetDay.windSpeedMax()).append(" km/h\n");
        details.append("🌧️ **Chuva:** ").append(targetDay.precipitationProbabilityMax())
                .append("% (").append(targetDay.precipitationSum()).append(" mm)");

        if (today) {
            details.append("\n💧 **Umidade:** ").append(current.relativeHumidity()).append("%");
        }

        if (targetDay.uvIndexMax() != null) {
            details.append("\n☀️ **Índice UV:** ").append(String.format(Locale.US, "%.1f", targetDay.uvIndexMax()));
        }

        String footer = "-# 📅 " + formatDayOfWeek(targetDay.date().getDayOfWeek()) + ", "
                + targetDay.date().format(DATE_FORMATTER)
                + " · Dia " + (index + 1) + " de " + daily.size() + " · Open-Meteo";

        List<Map<String, Object>> children = new ArrayList<>();
        children.add(text("## Clima em " + location.displayName()));
        children.add(text(headline));
        children.add(separator(true, SPACING_SMALL));
        children.add(text(details.toString()));
        children.add(separator(false, SPACING_SMALL));
        children.add(text(footer));
        children.add(buildNavigationButtons(session.sessionId(), index, daily.size()));

        return new RenderedWeather(List.of(container(condition.colorHex(), children)));
    }

    public RenderedWeather renderUnconfigured() {
        return card(COLOR_INFO, "🌍 Localização não configurada", """
                Você ainda não definiu sua localização padrão!

                Para consultar o clima de forma rápida sem precisar digitar o local todas as vezes, configure agora:
                • Comando Slash: **/clima-config cidade: [Sua Cidade]**
                • Comando Prefixo: **.clima config [Sua Cidade], [Estado], [País]**""",
                "-# *Exemplo:* `/clima-config cidade: São Paulo estado: SP pais: Brasil`");
    }

    public RenderedWeather renderNotFound(String query) {
        return card(COLOR_ERROR, "🔍 Localização não encontrada",
                "Não foi possível encontrar a localização **" + (query != null ? query : "") + "**. Verifique o nome da cidade ou CEP informado.",
                null);
    }

    public RenderedWeather renderConfigSaved(Location location) {
        return card(COLOR_SUCCESS, "✅ Localização configurada com sucesso!",
                "Sua localização padrão foi definida para **" + location.displayName() + "**.",
                "-# Agora você pode usar `/clima` ou `.clima` diretamente sem parâmetros!");
    }

    public RenderedWeather renderError(String message) {
        return card(COLOR_ERROR, "⚠️ Falha ao consultar o clima",
                message != null && !message.isBlank() ? message : "Ocorreu um erro inesperado ao consultar a previsão do tempo.",
                null);
    }

    public RenderedWeather renderNotice(String message) {
        return new RenderedWeather(List.of(text(message)));
    }

    private static RenderedWeather card(int color, String title, String body, String footer) {
        List<Map<String, Object>> children = new ArrayList<>();
        children.add(text("### " + title));
        children.add(text(body));
        if (footer != null) {
            children.add(separator(false, SPACING_SMALL));
            children.add(text(footer));
        }
        return new RenderedWeather(List.of(container(color, children)));
    }

    private static Map<String, Object> container(int accentColor, List<Map<String, Object>> children) {
        return Map.of(
                "type", CONTAINER,
                "accent_color", accentColor,
                "components", List.copyOf(children)
        );
    }

    private static Map<String, Object> text(String content) {
        return Map.of("type", TEXT_DISPLAY, "content", content);
    }

    private static Map<String, Object> separator(boolean divider, int spacing) {
        return Map.of("type", SEPARATOR, "divider", divider, "spacing", spacing);
    }

    private static Map<String, Object> buildNavigationButtons(String sessionId, int currentIndex, int totalDays) {
        List<Map<String, Object>> buttons = List.of(
                button(STYLE_SECONDARY, "weather:prev:" + sessionId, "◀ Anterior", currentIndex <= 0),
                button(STYLE_PRIMARY, "weather:today:" + sessionId, "📅 Hoje", currentIndex == 0),
                button(STYLE_SECONDARY, "weather:next:" + sessionId, "Próximo ▶", currentIndex >= totalDays - 1)
        );
        return Map.of("type", ACTION_ROW, "components", buttons);
    }

    private static Map<String, Object> button(int style, String customId, String label, boolean disabled) {
        return Map.of(
                "type", BUTTON,
                "style", style,
                "custom_id", customId,
                "label", label,
                "disabled", disabled
        );
    }

    private static String formatTemp(double temp) {
        return Math.round(temp) + "°C";
    }

    private static String formatDayOfWeek(DayOfWeek dayOfWeek) {
        return switch (dayOfWeek) {
            case MONDAY -> "Segunda";
            case TUESDAY -> "Terça";
            case WEDNESDAY -> "Quarta";
            case THURSDAY -> "Quinta";
            case FRIDAY -> "Sexta";
            case SATURDAY -> "Sábado";
            case SUNDAY -> "Domingo";
        };
    }
}
