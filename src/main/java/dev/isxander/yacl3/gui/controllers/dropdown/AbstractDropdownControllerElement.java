package dev.isxander.yacl3.gui.controllers.dropdown;

import com.mojang.blaze3d.platform.InputConstants;
import dev.isxander.yacl3.api.utils.Dimension;
import dev.isxander.yacl3.gui.YACLScreen;
import dev.isxander.yacl3.gui.controllers.string.StringControllerElement;
import dev.isxander.yacl3.gui.utils.GuiUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.function.Consumer;

public abstract class AbstractDropdownControllerElement<T, U> extends StringControllerElement {

	private final AbstractDropdownController<T> dropdownController;
	protected DropdownWidget<T> dropdownWidget;

	protected boolean dropdownVisible = false;
	private boolean keyboardSelection = false;

	// Stores a cached list of matching values
	protected List<U> matchingValues = null;

	public AbstractDropdownControllerElement(AbstractDropdownController<T> control, YACLScreen screen, Dimension<Integer> dim) {
		super(control, screen, dim, false);
		this.dropdownController = control;
		this.dropdownController.option.addListener((opt, val) -> this.matchingValues = this.computeMatchingValues());
	}

	public void ensureValidValue() {
		if (!dropdownController.isValueValid(inputField)) {
			if (dropdownWidget == null) {
				inputField = dropdownController.getValidValue(inputField);
			} else {
				inputField = dropdownController.getValidValue(inputField, dropdownWidget.selectedIndex());
				dropdownWidget.resetSelectedIndex();
			}
			caretPos = getDefaultCaretPos();
			this.matchingValues = this.computeMatchingValues();
		}
	}

    @Override
    public boolean mouseClicked(@NonNull MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) {
            if (!dropdownVisible) {
                createDropdownWidget();
                doSelectAll();
            }
            return true;
        }
        return false;
    }

	@Override
	public void setFocused(boolean focused) {
		if (focused) {
			doSelectAll();
			super.setFocused(true);
		} else unfocus();
	}

	@Override
	public void unfocus() {
		if (dropdownVisible) {
			removeDropdownWidget();
		}
		super.unfocus();
	}

    @Override
    public boolean keyPressed(@NonNull KeyEvent event) {
        if (!inputFieldFocused)
            return false;
        if (dropdownVisible) {
            switch (event.key()) {
                case InputConstants.KEY_DOWN -> {
                    dropdownWidget.selectNextEntry();
                    keyboardSelection = true;
                    return true;
                }
                case InputConstants.KEY_UP -> {
                    dropdownWidget.selectPreviousEntry();
                    keyboardSelection = true;
                    return true;
                }
                case InputConstants.KEY_TAB -> {
                    if (event.hasShiftDown()) {
                        dropdownWidget.selectPreviousEntry();
                    } else {
                        dropdownWidget.selectNextEntry();
                    }
                    keyboardSelection = true;
                    return true;
                }
                case InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> {
                    if (keyboardSelection && dropdownWidget.selectedIndex() >= 0 && dropdownWidget.selectedIndex() < matchingValues.size()) {
                        selectMatchingValue(dropdownWidget.selectedIndex());
                    }
                    unfocus();
                    return true;
                }
            }
        } else {
            if (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER) {
                createDropdownWidget();
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(@NonNull CharacterEvent event) {
        if (!inputFieldFocused) {
            return false;
        }
        if (!dropdownVisible) {
            createDropdownWidget();
        }
        return super.charTyped(event);
    }

	@Override
	protected int getValueColor() {
		if (inputFieldFocused) {
			if (!dropdownController.isValueValid(inputField)) {
				return 0xFFF06080;
			}
		}
		return super.getValueColor();
	}

	@Override
	public boolean modifyInput(Consumer<StringBuilder> builder) {
		boolean success = super.modifyInput(builder);
		if (success) {
			this.matchingValues = this.computeMatchingValues();
			keyboardSelection = false;
			if (dropdownWidget != null) dropdownWidget.resetForMatchingValues();
		}
		return success;
	}

	public abstract List<U> computeMatchingValues();

	public boolean matchingValue(String value) {
		return value.toLowerCase().contains(inputField.toLowerCase());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics/*? if <26.4 {*//*, int mouseX, int mouseY, float a*//*?}*/) {
		if (matchingValues == null) matchingValues = computeMatchingValues();

		super.extractRenderState(graphics/*? if <26.4 {*//*, mouseX, mouseY, a*//*?}*/);
	}

	void extractDropdownEntry(GuiGraphicsExtractor graphics, Dimension<Integer> entryDimension, int index) {
		extractDropdownEntry(graphics, entryDimension, matchingValues.get(index));
	}
	protected void extractDropdownEntry(GuiGraphicsExtractor graphics, Dimension<Integer> entryDimension, U value) {
		String entry = getString(value);
		Component text;
		if (entry.isBlank()) {
			text = Component.translatable("yacl.control.text.blank").withStyle(ChatFormatting.GRAY);
		} else {
			text = shortenString(entry);
		}
		graphics.text(
				textRenderer,
				text,
				entryDimension.xLimit() - textRenderer.width(text) - getDropdownEntryPadding(),
				getTextY(entryDimension),
				-1,
				true
		);
	}

	protected int getTextY(Dimension<Integer> dim) {
		return (int)(dim.y() + dim.height() / 2f - textRenderer.lineHeight / 2f);
	}

	@Override
	public void setDimension(Dimension<Integer> dim) {
		super.setDimension(dim);

		if (dropdownWidget != null) {
			dropdownWidget.setDimension(dropdownWidget.getDimension().withY(this.getDimension().y()));
			// checks if the popup is being partially rendered offscreen
			if (this.getDimension().y() < screen.tabArea.top() || this.getDimension().yLimit() > screen.tabArea.bottom()) {
				unfocus();
			}
		}
	}

	public abstract String getString(U object);

	void selectMatchingValue(int index) {
		inputField = getString(matchingValues.get(index));
		caretPos = getDefaultCaretPos();
		selectionLength = 0;
		matchingValues = computeMatchingValues();
	}

	public Component shortenString(String value) {
		return Component.literal(GuiUtils.shortenString(value, textRenderer, getDimension().width() - 20, "..."));
	}

	protected int getDecorationPadding() {
		return super.getXPadding();
	}

	protected int getDropdownEntryPadding() {
		return 0;
	}

	public void createDropdownWidget() {
		if (matchingValues == null) matchingValues = computeMatchingValues();
		dropdownVisible = true;
		keyboardSelection = false;
		dropdownWidget = new DropdownWidget<>(dropdownController, screen, getDimension(), this);
		screen.addPopupControllerWidget(dropdownWidget);
	}

	public DropdownWidget<T> dropdownWidget() {
		return dropdownWidget;
	}

	public boolean isDropdownVisible() {
		return dropdownVisible;
	}

	public void removeDropdownWidget() {
		ensureValidValue();
		this.dropdownVisible = false;
		this.dropdownWidget = null;
		screen.clearPopupControllerWidget();
	}
}
