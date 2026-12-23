package nova;

import java.util.function.IntConsumer;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

final class Slider extends AbstractSliderButton {
    private final String label;
    private final int min, max;
    private final IntConsumer setter;

    Slider(int x, int y, int w, String label, int min, int max, int current, IntConsumer setter) {
        super(x, y, w, 20, Component.empty(), (Math.clamp(current, min, max) - min) / (double) (max - min));
        this.label = label;
        this.min = min;
        this.max = max;
        this.setter = setter;
        updateMessage();
    }

    private int number() { return (int) Math.round(min + value * (max - min)); }

    @Override
    protected void updateMessage() { setMessage(Component.literal(label + ": " + number())); }

    @Override
    protected void applyValue() { setter.accept(number()); }
}
