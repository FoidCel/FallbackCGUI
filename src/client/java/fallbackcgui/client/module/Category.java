package fallbackcgui.client.module;

public enum Category {
    EXAMPLE_1("Example 1", 0xFF00E676),
    EXAMPLE_2("Example 2", 0xFFFF4081),
    EXAMPLE_3("Example 3", 0xFFC2185B);

    private final String displayName;
    private final int color;

    Category(String displayName, int color) {
        this.displayName = displayName;
        this.color = color;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getColor() {
        return color;
    }
}

