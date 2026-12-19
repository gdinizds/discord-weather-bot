package dev.gdinizds.discordweatherbot.domain;

import dev.gdinizds.discordweatherbot.domain.model.CurrentWeather;
import dev.gdinizds.discordweatherbot.domain.model.DailyForecast;
import dev.gdinizds.discordweatherbot.domain.model.Location;
import dev.gdinizds.discordweatherbot.domain.model.WeatherSession;
import dev.gdinizds.discordweatherbot.domain.service.WeatherLayoutBuilder;
import dev.gdinizds.discordweatherbot.support.ComponentTree;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class WeatherLayoutBuilderTest {

    private final WeatherLayoutBuilder builder = new WeatherLayoutBuilder();

    @Test
    void shouldRenderDayZeroWithVerticalLayoutAndPortugueseDay() {
        Location location = new Location("Pau Grande", "RO", "Brasil", -10.0, -62.0, "America/Porto_Velho");
        CurrentWeather current = new CurrentWeather(LocalDateTime.now(), 30.0, 32.0, 75, 0.0, 80, 10.5, 1);
        DailyForecast day0 = new DailyForecast(LocalDate.of(2026, 10, 14), 81, 36.0, 25.0, 37.0, 25.0, 9.1, 4.0, 84, 10.5);
        DailyForecast day1 = new DailyForecast(LocalDate.of(2026, 10, 15), 81, 32.0, 25.0, 33.0, 25.0, 8.0, 3.0, 66, 9.0);

        WeatherSession session = new WeatherSession("s1", "g1", "c1", "u1", "m1", location, 0, List.of(day0, day1), current, Instant.now().plusSeconds(3600));

        var rendered = builder.render(session, current);

        assertThat(rendered.components()).hasSize(1);
        Map<String, Object> container = rendered.components().get(0);
        assertThat(container.get("type")).isEqualTo(17);
        assertThat(container.get("accent_color")).isNotNull();

        String text = ComponentTree.text(rendered.components());
        assertThat(text).contains("## Clima em Pau Grande, RO - Brasil");
        assertThat(text).contains("### 30°C · 🌧️ Pancadas de chuva");
        assertThat(text).contains("🌡️ **Máx / Mín:** 🔺 36°C / 🔻 25°C");
        assertThat(text).contains("♨️ **Sensação:** 32°C");
        assertThat(text).contains("💨 **Vento Máx:** 10.5 km/h");
        assertThat(text).contains("🌧️ **Chuva:** 84% (4.0 mm)");
        assertThat(text).contains("💧 **Umidade:** 75%");
        assertThat(text).contains("☀️ **Índice UV:** 9.1");
        assertThat(text).contains("-# 📅 Quarta, 14/10/2026 · Dia 1 de 2 · Open-Meteo");

        List<Map<?, ?>> buttons = ComponentTree.buttons(rendered.components());
        assertThat(buttons).hasSize(3);
        assertThat(buttons).allSatisfy(b -> assertThat(b.get("style")).isInstanceOf(Integer.class));

        Map<?, ?> prevButton = (Map<?, ?>) buttons.get(0);
        assertThat(prevButton.get("label")).isEqualTo("◀ Anterior");
        assertThat(prevButton.get("disabled")).isEqualTo(true);

        Map<?, ?> todayButton = (Map<?, ?>) buttons.get(1);
        assertThat(todayButton.get("label")).isEqualTo("📅 Hoje");
        assertThat(todayButton.get("disabled")).isEqualTo(true);

        Map<?, ?> nextButton = (Map<?, ?>) buttons.get(2);
        assertThat(nextButton.get("label")).isEqualTo("Próximo ▶");
        assertThat(nextButton.get("disabled")).isEqualTo(false);
    }

    @Test
    void shouldRenderDayOneWithNavigationDisabledNextOnLastDay() {
        Location location = new Location("Curitiba", "PR", "Brasil", -25.42, -49.27, "America/Sao_Paulo");
        DailyForecast day0 = new DailyForecast(LocalDate.of(2026, 10, 14), 0, 20.0, 10.0, 20.0, 10.0, null, 0.0, 0, 10.0);
        DailyForecast day1 = new DailyForecast(LocalDate.of(2026, 10, 15), 3, 19.0, 11.0, 19.0, 11.0, 5.0, 1.0, 30, 8.0);

        WeatherSession session = new WeatherSession("s2", "g1", "c1", "u1", "m1", location, 1, List.of(day0, day1), null, Instant.now().plusSeconds(3600));

        var rendered = builder.render(session, null);

        String text = ComponentTree.text(rendered.components());
        assertThat(text).contains("### ☁️ Encoberto");
        assertThat(text).contains("♨️ **Sensação:** 🔺 19°C / 🔻 11°C");
        assertThat(text).contains("☀️ **Índice UV:** 5.0");
        assertThat(text).doesNotContain("Umidade");

        List<Map<?, ?>> buttons = ComponentTree.buttons(rendered.components());
        Map<?, ?> prevButton = (Map<?, ?>) buttons.get(0);
        assertThat(prevButton.get("disabled")).isEqualTo(false);
        assertThat(prevButton.get("label")).isEqualTo("◀ Anterior");

        Map<?, ?> todayButton = (Map<?, ?>) buttons.get(1);
        assertThat(todayButton.get("disabled")).isEqualTo(false);
        assertThat(todayButton.get("label")).isEqualTo("📅 Hoje");

        Map<?, ?> nextButton = (Map<?, ?>) buttons.get(2);
        assertThat(nextButton.get("disabled")).isEqualTo(true);
        assertThat(nextButton.get("label")).isEqualTo("Próximo ▶");
    }

    @Test
    void shouldFormatAllDaysOfWeekInPortuguese() {
        Location location = new Location("Cidade", "UF", "Brasil", 0.0, 0.0, "UTC");
        LocalDate start = LocalDate.of(2026, 10, 12);
        for (int i = 0; i < 7; i++) {
            LocalDate date = start.plusDays(i);
            DailyForecast day = new DailyForecast(date, 0, 25.0, 15.0, 25.0, 15.0, 5.0, 0.0, 0, 5.0);
            WeatherSession session = new WeatherSession("s" + i, "g", "c", "u", "m", location, 0, List.of(day), null, Instant.now());
            var rendered = builder.render(session, null);
            String desc = ComponentTree.text(rendered.components());
            String expectedDay = switch (date.getDayOfWeek()) {
                case MONDAY -> "Segunda";
                case TUESDAY -> "Terça";
                case WEDNESDAY -> "Quarta";
                case THURSDAY -> "Quinta";
                case FRIDAY -> "Sexta";
                case SATURDAY -> "Sábado";
                case SUNDAY -> "Domingo";
            };
            assertThat(desc).contains(expectedDay);
        }
    }

    @Test
    void shouldRenderUnconfiguredGuidance() {
        var rendered = builder.renderUnconfigured();
        assertThat(rendered.components()).hasSize(1);
        assertThat(rendered.components().get(0).get("type")).isEqualTo(17);
        assertThat(ComponentTree.text(rendered.components())).contains("/clima-config");
        assertThat(ComponentTree.buttons(rendered.components())).isEmpty();
    }

    @Test
    void shouldRenderNotFound() {
        var rendered = builder.renderNotFound("Narnia");
        assertThat(rendered.components()).hasSize(1);
        assertThat(ComponentTree.text(rendered.components())).contains("Narnia");
    }

    @Test
    void shouldRenderError() {
        var rendered = builder.renderError("Erro teste");
        assertThat(rendered.components()).hasSize(1);
        assertThat(ComponentTree.text(rendered.components())).contains("Erro teste");

        var renderedDefault = builder.renderError(null);
        assertThat(ComponentTree.text(renderedDefault.components())).contains("erro inesperado");
    }

    @Test
    void shouldRenderNoticeAsTopLevelTextDisplay() {
        var rendered = builder.renderNotice("Aviso");
        assertThat(rendered.components()).hasSize(1);
        assertThat(rendered.components().get(0)).containsEntry("type", 10).containsEntry("content", "Aviso");
    }
}
