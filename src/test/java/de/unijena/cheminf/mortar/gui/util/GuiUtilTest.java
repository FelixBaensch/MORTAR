/*
 * MORTAR - MOlecule fRagmenTAtion fRamework
 * Copyright (C) 2026  Felix Baensch, Jonas Schaub (felix.j.baensch@gmail.com, jonas.schaub@uni-jena.de)
 *
 * Source code is available at <https://github.com/FelixBaensch/MORTAR>
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package de.unijena.cheminf.mortar.gui.util;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;

/**
 * Tests the parts of {@link GuiUtil} that need no running JavaFX toolkit.
 */
class GuiUtilTest {
    //<editor-fold desc="Tests">
    /**
     * Tests the cases of {@link GuiUtil#appendExtensionAndConfirmOverwrite(File, String)} that show no dialog: a
     * canceled save dialog, a name that already ends with the extension (in any case), and a name without extension
     * whose file with extension does not exist yet. The overwrite question for an existing file needs the toolkit and
     * is not tested here.
     *
     * @param aTempDir temporary directory
     */
    @Test
    void testAppendExtensionAndConfirmOverwriteWithoutDialog(@TempDir Path aTempDir) {
        Assertions.assertNull(GuiUtil.appendExtensionAndConfirmOverwrite(null, ".svg"));
        File tmpWithExtension = aTempDir.resolve("page.SVG").toFile();
        Assertions.assertSame(tmpWithExtension, GuiUtil.appendExtensionAndConfirmOverwrite(tmpWithExtension, ".svg"));
        File tmpWithoutExtension = aTempDir.resolve("page").toFile();
        Assertions.assertEquals(aTempDir.resolve("page.svg").toFile().getAbsoluteFile(),
                GuiUtil.appendExtensionAndConfirmOverwrite(tmpWithoutExtension, ".svg"));
    }
    //</editor-fold>
}
