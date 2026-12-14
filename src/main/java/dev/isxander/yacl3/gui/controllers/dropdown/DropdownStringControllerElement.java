package dev.isxander.yacl3.gui.controllers.dropdown;

import dev.isxander.yacl3.api.utils.Dimension;
import dev.isxander.yacl3.gui.YACLScreen;

import java.util.List;

public class DropdownStringControllerElement extends AbstractDropdownControllerElement<String, String> {
	private final DropdownStringController controller;

	public DropdownStringControllerElement(DropdownStringController control, YACLScreen screen, Dimension<Integer> dim) {
		super(control, screen, dim);
		this.controller = control;
	}

	@Override
	public List<String> computeMatchingValues() {
		String inputLowerCase = inputField.toLowerCase();
		return controller.getAllowedValues(inputField).stream()
				.filter(this::matchingValue)
				.sorted((s1, s2) -> {
					if (s1.toLowerCase().startsWith(inputLowerCase) && !s2.toLowerCase().startsWith(inputLowerCase)) return -1;
					if (!s1.toLowerCase().startsWith(inputLowerCase) && s2.toLowerCase().startsWith(inputLowerCase)) return 1;
					return s1.compareTo(s2);
				})
				.toList();
	}

	public String getString(String object) {
		return object;
	}
}
