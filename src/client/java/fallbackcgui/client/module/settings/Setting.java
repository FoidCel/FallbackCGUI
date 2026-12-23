package fallbackcgui.client.module.settings;

import java.util.function.Consumer;
import java.util.function.Supplier;

public abstract class Setting<T> {
    private final String name;
    private final String description;
    private final T defaultValue;
    private T value;
    private Supplier<Boolean> visibility = () -> true;
    private Consumer<T> changeListener;

    public Setting(String name, String description, T defaultValue) {
        this.name = name;
        this.description = description;
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    public void reset() {
        this.setValue(defaultValue);
    }

    public T getDefaultValue() {
        return defaultValue;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public T getValue() {
        return value;
    }

    public void setValue(T value) {
        this.value = value;
        if (this.changeListener != null) {
            this.changeListener.accept(value);
        }
    }

    public Setting<T> onChange(Consumer<T> listener) {
        this.changeListener = listener;
        return this;
    }

    public boolean isVisible() {
        return visibility != null && Boolean.TRUE.equals(visibility.get());
    }

    public Setting<T> visibleWhen(Supplier<Boolean> visibility) {
        this.visibility = (visibility != null) ? visibility : () -> true;
        return this;
    }
}

