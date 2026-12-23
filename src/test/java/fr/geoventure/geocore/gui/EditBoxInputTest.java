package fr.geoventure.geocore.gui;

import org.junit.jupiter.api.Test;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.components.EditBox;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EditBoxInputTest {

    @Test
    void focusedFieldsOwnInventoryAndJeiShortcutKeysButNotEscape() {
        assertTrue(EditBoxInput.consumesKey(InputConstants.KEY_E)); // E / inventory
        assertTrue(EditBoxInput.consumesKey(InputConstants.KEY_R)); // R / JEI recipe lookup
        assertTrue(EditBoxInput.consumesKey(InputConstants.KEY_U)); // U / JEI usage lookup
        assertFalse(EditBoxInput.consumesKey(InputConstants.KEY_ESCAPE)); // Escape still closes the screen
        assertFalse(EditBoxInput.consumesKey(InputConstants.KEY_TAB)); // Tab still traverses focused widgets
    }

    @Test
    void screensExposeADirectFocusedEditBoxForJeiPreKeyDetection() {
        assertTrue(Arrays.stream(CompatContainerScreen.class.getDeclaredFields())
                .anyMatch(field -> field.getType() == EditBox.class));
        assertTrue(Arrays.stream(CompatScreen.class.getDeclaredFields())
                .anyMatch(field -> field.getType() == EditBox.class));
    }
}
