package com.bta.zipline.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.SwitchElement;
import net.minecraft.client.gui.options.components.ButtonComponent;
import net.minecraft.client.gui.options.components.FloatOptionComponent;
import net.minecraft.client.gui.options.components.ToggleableOptionComponent;
import net.minecraft.client.option.OptionBoolean;
import net.minecraft.client.option.OptionFloat;
import net.minecraft.client.option.OptionToggleable;
import net.minecraft.client.render.Font;
import net.minecraft.core.lang.I18n;

import java.util.function.BooleanSupplier;

@Environment(EnvType.CLIENT)
public final class DependentOptionComponents {
    private DependentOptionComponents() {
    }

    public static final class DependentBooleanOptionComponent extends ButtonComponent {
        private final OptionBoolean option;
        private final SwitchElement button;
        private final BooleanSupplier enabledCheck;
        private final String translationKey;

        public DependentBooleanOptionComponent(OptionBoolean option, BooleanSupplier enabledCheck) {
            super("options." + option.name);
            this.translationKey = "options." + option.name;
            this.option = option;
            this.enabledCheck = enabledCheck;
            this.option.addCallback(opt -> onChange());
            this.button = new SwitchElement(0, 0, 0, 150, 20, Boolean.TRUE.equals(option.value), "", "");
            onChange();
        }

        private void onChange() {
            boolean val = Boolean.TRUE.equals(this.option.value);
            this.button.setOn(val);
            this.button.displayString = this.option.getDisplayStringValue();
        }

        @Override
        public void init(Minecraft mc) {
            onChange();
        }

        @Override
        public void resetValue() {
            if (!this.enabledCheck.getAsBoolean()) {
                return;
            }
            this.option.set(this.option.getDefaultValue());
            this.option.onUpdate();
            onChange();
        }

        @Override
        public boolean isDefault() {
            if (!this.enabledCheck.getAsBoolean()) {
                return true;
            }
            return Boolean.TRUE.equals(this.option.value) == Boolean.TRUE.equals(this.option.getDefaultValue());
        }

        @Override
        public void onMouseClick(int clickType, int x, int y, int width, int relMouseX, int relMouseY) {
            if (!this.enabledCheck.getAsBoolean()) {
                return;
            }
            super.onMouseClick(clickType, x, y, width, relMouseX, relMouseY);
        }

        @Override
        protected void buttonClicked(int clickType, int x, int y, int width, int height, int relMouseX, int relMouseY) {
            if (!this.enabledCheck.getAsBoolean()) {
                return;
            }
            this.option.toggle();
            this.option.onUpdate();
            onChange();
        }

        @Override
        public void render(int x, int y, int width, int relMouseX, int relMouseY) {
            boolean enabled = this.enabledCheck.getAsBoolean();
            this.button.enabled = enabled;
            if (enabled) {
                super.render(x, y, width, relMouseX, relMouseY);
                return;
            }
            this.resetButton.enabled = false;
            Font font = mc.font;
            String label = I18n.getInstance().translateKey(this.translationKey);
            font.drawStringWithShadow(label, x, y + getHeight() / 2 - 4, 0x808080);
            renderButton(x, y, width - 100, 2, 100, 20, relMouseX, relMouseY);
            int labelW = font.getStringWidth(label);
            int lineRight = x + width - 100 - 8;
            if (x + labelW + 8 < lineRight) {
                drawRect(x + labelW + 8, y + getHeight() / 2, lineRight, y + getHeight() / 2 + 1, 0x3F808080);
            }
        }

        @Override
        protected void renderButton(int x, int y, int relButtonX, int relButtonY, int buttonWidth, int buttonHeight,
                                    int relMouseX, int relMouseY) {
            super.renderButton(x, y, relButtonX, relButtonY, buttonWidth, buttonHeight, relMouseX, relMouseY);
            this.button.xPosition = x + relButtonX;
            this.button.yPosition = y + relButtonY;
            this.button.width = buttonWidth;
            this.button.height = buttonHeight;
            this.button.drawButton(mc, x + relMouseX, y + relMouseY);
        }
    }

    public static final class DependentFloatOptionComponent extends FloatOptionComponent {
        private final BooleanSupplier enabledCheck;
        private final String translationKey;

        public DependentFloatOptionComponent(OptionFloat option, BooleanSupplier enabledCheck) {
            super(option);
            this.translationKey = "options." + option.name;
            this.enabledCheck = enabledCheck;
        }

        @Override
        public boolean isDefault() {
            if (!this.enabledCheck.getAsBoolean()) {
                return true;
            }
            return super.isDefault();
        }

        @Override
        public void resetValue() {
            if (!this.enabledCheck.getAsBoolean()) {
                return;
            }
            super.resetValue();
        }

        @Override
        public void onMouseClick(int clickType, int x, int y, int width, int relMouseX, int relMouseY) {
            if (!this.enabledCheck.getAsBoolean()) {
                return;
            }
            super.onMouseClick(clickType, x, y, width, relMouseX, relMouseY);
        }

        @Override
        protected void buttonClicked(int clickType, int x, int y, int width, int height, int relMouseX, int relMouseY) {
            if (!this.enabledCheck.getAsBoolean()) {
                return;
            }
            super.buttonClicked(clickType, x, y, width, height, relMouseX, relMouseY);
        }

        @Override
        protected void buttonDragged(int x, int y, int width, int height, int relMouseX, int relMouseY) {
            if (!this.enabledCheck.getAsBoolean()) {
                return;
            }
            super.buttonDragged(x, y, width, height, relMouseX, relMouseY);
        }

        @Override
        protected void buttonReleased(int clickType, int x, int y, int width, int height, int relMouseX, int relMouseY) {
            if (!this.enabledCheck.getAsBoolean()) {
                return;
            }
            super.buttonReleased(clickType, x, y, width, height, relMouseX, relMouseY);
        }

        @Override
        public void render(int x, int y, int width, int relMouseX, int relMouseY) {
            boolean enabled = this.enabledCheck.getAsBoolean();
            this.slider.enabled = enabled;
            if (enabled) {
                super.render(x, y, width, relMouseX, relMouseY);
                return;
            }
            this.resetButton.enabled = false;
            Font font = mc.font;
            String label = I18n.getInstance().translateKey(this.translationKey);
            font.drawStringWithShadow(label, x, y + getHeight() / 2 - 4, 0x808080);
            renderButton(x, y, width - 100, 2, 100, 20, relMouseX, relMouseY);
            int labelW = font.getStringWidth(label);
            int lineRight = x + width - 100 - 8;
            if (x + labelW + 8 < lineRight) {
                drawRect(x + labelW + 8, y + getHeight() / 2, lineRight, y + getHeight() / 2 + 1, 0x3F808080);
            }
        }
    }

    public static final class DependentToggleableOptionComponent<E> extends ToggleableOptionComponent<E> {
        private final BooleanSupplier enabledCheck;
        private final String translationKey;

        public DependentToggleableOptionComponent(OptionToggleable<E> option, BooleanSupplier enabledCheck) {
            super(option);
            this.translationKey = "options." + option.name;
            this.enabledCheck = enabledCheck;
        }

        @Override
        public boolean isDefault() {
            if (!this.enabledCheck.getAsBoolean()) {
                return true;
            }
            return super.isDefault();
        }

        @Override
        public void resetValue() {
            if (!this.enabledCheck.getAsBoolean()) {
                return;
            }
            super.resetValue();
        }

        @Override
        public void onMouseClick(int clickType, int x, int y, int width, int relMouseX, int relMouseY) {
            if (!this.enabledCheck.getAsBoolean()) {
                return;
            }
            super.onMouseClick(clickType, x, y, width, relMouseX, relMouseY);
        }

        @Override
        protected void buttonClicked(int clickType, int x, int y, int width, int height, int relMouseX, int relMouseY) {
            if (!this.enabledCheck.getAsBoolean()) {
                return;
            }
            super.buttonClicked(clickType, x, y, width, height, relMouseX, relMouseY);
        }

        @Override
        protected void buttonDragged(int x, int y, int width, int height, int relMouseX, int relMouseY) {
            if (!this.enabledCheck.getAsBoolean()) {
                return;
            }
            super.buttonDragged(x, y, width, height, relMouseX, relMouseY);
        }

        @Override
        protected void buttonReleased(int clickType, int x, int y, int width, int height, int relMouseX, int relMouseY) {
            if (!this.enabledCheck.getAsBoolean()) {
                return;
            }
            super.buttonReleased(clickType, x, y, width, height, relMouseX, relMouseY);
        }

        @Override
        public void render(int x, int y, int width, int relMouseX, int relMouseY) {
            boolean enabled = this.enabledCheck.getAsBoolean();
            this.slider.enabled = enabled;
            if (enabled) {
                super.render(x, y, width, relMouseX, relMouseY);
                return;
            }
            this.resetButton.enabled = false;
            Font font = mc.font;
            String label = I18n.getInstance().translateKey(this.translationKey);
            font.drawStringWithShadow(label, x, y + getHeight() / 2 - 4, 0x808080);
            renderButton(x, y, width - 100, 2, 100, 20, relMouseX, relMouseY);
            int labelW = font.getStringWidth(label);
            int lineRight = x + width - 100 - 8;
            if (x + labelW + 8 < lineRight) {
                drawRect(x + labelW + 8, y + getHeight() / 2, lineRight, y + getHeight() / 2 + 1, 0x3F808080);
            }
        }
    }
}
