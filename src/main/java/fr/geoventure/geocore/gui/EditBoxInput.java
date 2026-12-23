package fr.geoventure.geocore.gui;

import com.mojang.blaze3d.platform.InputConstants;

/** Keyboard ownership policy for a focused text widget. */
final class EditBoxInput {

    private EditBoxInput() {}

    static boolean consumesKey(int key) {
        return key != InputConstants.KEY_ESCAPE && key != InputConstants.KEY_TAB;
    }
}
