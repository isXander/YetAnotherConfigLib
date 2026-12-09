package dev.isxander.yacl3.gui;

import dev.isxander.yacl3.platform.YACLPlatform;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;

import java.util.function.Supplier;

public class ResetButtonWidget extends Button.Plain {
    private static final Component RESET_ICON = Component.literal("\u27F2")
            .withStyle(Style.EMPTY.withFont(new FontDescription.Resource(YACLPlatform.rl("reset"))));

    public ResetButtonWidget(int x, int y, int width, int height, Supplier<Component> targetSupplier, OnPress onPress) {
        super(x, y, width, height, RESET_ICON, onPress, n -> Component.translatable("narrator.controls.reset", targetSupplier.get()));
    }

    public ResetButtonWidget(int x, int y, int width, int height, Component target, OnPress onPress) {
        this(x, y, width, height, () -> target, onPress);
    }
}

