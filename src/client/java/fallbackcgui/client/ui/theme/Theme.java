package fallbackcgui.client.ui.theme;

public record Theme(
    String name,
    String description,
    int accent,
    int secondary,
    int bg,
    int surface,
    int cardHover,
    int textMuted,
    int border,
    int[] swatches
) {}

