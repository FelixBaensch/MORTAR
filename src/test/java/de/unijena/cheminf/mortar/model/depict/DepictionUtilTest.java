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

package de.unijena.cheminf.mortar.model.depict;

import de.unijena.cheminf.mortar.model.util.BasicDefinitions;

import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.openscience.cdk.interfaces.IAtomContainer;
import org.openscience.cdk.silent.SilentChemObjectBuilder;
import org.openscience.cdk.smiles.SmilesParser;

import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
import java.util.function.IntPredicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tests for {@link DepictionUtil}.
 *
 * @author Jonas Schaub
 * @version 1.0.0.0
 */
class DepictionUtilTest {
    //<editor-fold desc="Constructor">
    /**
     * Constructor that sets the default locale to British English, which is needed for the message bundle used in
     * the error images and is also set by the application on startup.
     */
    DepictionUtilTest() {
        Locale.setDefault(Locale.of("en", "GB"));
    }
    //</editor-fold>
    //
    //<editor-fold desc="Tests">
    /**
     * Illustrates the effect of each format pattern defined in {@link DepictionUtil.IntegerFormatPattern}
     * enum on selected large integer values. The patterns are applied progressively (most detail → the least detail)
     * by {@link DepictionUtil#fitIntegerDisplayToImageWidth(double, int)} until the resulting text fits the given
     * image width.
     *
     * <p>The patterns and their intended output for the example value {@code 1,234,567,890}:</p>
     * <pre>
     *   "0.000E0"  →  "1.235E9"   (three decimal places)
     *   "0.00E0"   →  "1.23E9"    (two decimal places)
     *   "0.0E0"    →  "1.2E9"     (one decimal place)
     *   "0E0"      →  "1E9"       (no decimal places, shortest)
     * </pre>
     *
     * <p>Note that rounding can cause the leading digit to increment.  For instance,
     * {@code 9,876,543} formatted with {@code "0E0"} rounds up to {@code "1E7"} rather than {@code "9E6"}.</p>
     */
    @Test
    void testFormatPatternsIntIllustration() {
        DecimalFormatSymbols tmpUsSymbols = DecimalFormatSymbols.getInstance(Locale.US);

        // --- Example 1: 1,234,567,890 ---
        int tmpValue1 = 1_234_567_890;
        String[] tmpExpected1 = {
            "1.235E9",  // 1.2345... rounded at the 4th decimal (digit = 5) → rounds up
            "1.23E9",   // 1.234...  rounded at the 3rd decimal (digit = 4) → rounds down
            "1.2E9",    // 1.23...   rounded at the 2nd decimal (digit = 3) → rounds down
            "1E9"       // 1.2...    rounded at the 1st decimal (digit = 2) → rounds down
        };
        for (int i = 0; i < DepictionUtil.IntegerFormatPattern.values().length; i++) {
            DecimalFormat tmpFmt = new DecimalFormat(DepictionUtil.IntegerFormatPattern.values()[i].getPattern(), tmpUsSymbols);
            String tmpResult = tmpFmt.format(tmpValue1);
            Assertions.assertEquals(
                    tmpExpected1[i], tmpResult,
                    "Pattern \"" + DepictionUtil.IntegerFormatPattern.values()[i].getPattern() + "\" applied to " + tmpValue1);
        }

        // --- Example 2: 9,876,543 – demonstrates carry-propagation on rounding ---
        int tmpValue2 = 9_876_543;
        String[] tmpExpected2 = {
            "9.877E6",  // 9.876543 rounded at the 4th decimal (digit = 5) → rounds up
            "9.88E6",   // 9.8765   rounded at the 3rd decimal (digit = 6) → rounds up
            "9.9E6",    // 9.876    rounded at the 2nd decimal (digit = 7) → rounds up
            "1E7"       // 9.9      rounded at the 1st decimal (digit = 9) → carry: 10 → 1×10^7
        };
        for (int i = 0; i < DepictionUtil.IntegerFormatPattern.values().length; i++) {
            DecimalFormat tmpFmt = new DecimalFormat(DepictionUtil.IntegerFormatPattern.values()[i].getPattern(), tmpUsSymbols);
            String tmpResult = tmpFmt.format(tmpValue2);
            Assertions.assertEquals(
                    tmpExpected2[i], tmpResult,
                    "Pattern \"" + DepictionUtil.IntegerFormatPattern.values()[i].getPattern() + "\" applied to " + tmpValue2);
        }

        // --- Example 3: Integer.MAX_VALUE (2,147,483,647) ---
        int tmpValue3 = Integer.MAX_VALUE;
        String[] tmpExpected3 = {
            "2.147E9",  // 2.147483... rounded at the 4th decimal (digit = 4) → rounds down
            "2.15E9",   // 2.1474...   rounded at the 3rd decimal (digit = 7) → rounds up
            "2.1E9",    // 2.147...    rounded at the 2nd decimal (digit = 4) → rounds down
            "2E9"       // 2.1...      rounded at the 1st decimal (digit = 1) → rounds down
        };
        for (int i = 0; i < DepictionUtil.IntegerFormatPattern.values().length; i++) {
            DecimalFormat tmpFmt = new DecimalFormat(DepictionUtil.IntegerFormatPattern.values()[i].getPattern(), tmpUsSymbols);
            String tmpResult = tmpFmt.format(tmpValue3);
            Assertions.assertEquals(
                    tmpExpected3[i], tmpResult,
                    "Pattern \"" + DepictionUtil.IntegerFormatPattern.values()[i].getPattern() + "\" applied to " + tmpValue3);
        }
    }
    //
    /**
     * Tests that {@link DepictionUtil#fitIntegerDisplayToImageWidth(double, int)} produces a compressed
     * (shorter) representation when the image is too narrow to display the plain integer string.
     * A width of 2 pixels is far too narrow for any text, so the method must fall back to the shortest
     * available scientific-notation format.
     */
    @Test
    void testFitIntegerDisplayToImageWidthCompressesForNarrowImage() {
        // 2 pixels is too narrow for any multi-character text → compression must kick in
        double tmpVeryNarrowImage = 2.0;
        int[] tmpLargeValues = {1_234_567_890, 9_876_543, Integer.MAX_VALUE, 100_000};
        for (int tmpValue : tmpLargeValues) {
            String tmpPlain = String.valueOf(tmpValue);
            String tmpCompressed = DepictionUtil.fitIntegerDisplayToImageWidth(tmpVeryNarrowImage, tmpValue);
            Assertions.assertNotEquals(
                    tmpPlain, tmpCompressed,
                    "Value " + tmpValue + " should be reformatted for a 2-pixel-wide image");
        }
    }
    //
    /**
     * Tests that {@link DepictionUtil#isTextNarrowerThanImage(double, String, FontMetrics)}
     * produces the same result as the no-{@link FontMetrics} overload for a representative set of
     * image widths and texts.  A shared {@link FontMetrics} is built once from a short-lived
     * {@link Graphics2D} (exactly as production code does in
     * {@link de.unijena.cheminf.mortar.gui.views.ItemizationDataTableView}) and reused across all
     * assertions.
     */
    @Test
    void testIsTextNarrowerThanImageWithCachedFontMetrics() {
        Graphics2D tmpGraphics2D = DepictionUtil.getGraphicsInstanceWithStandardFont(1, 1);
        FontMetrics tmpFontMetrics = tmpGraphics2D.getFontMetrics();
        tmpGraphics2D.dispose();

        double[] tmpWidths = {1.0, 50.0, 200.0, 1000.0};
        String[] tmpTexts = {"1", "42", "1234", "999999"};
        for (double tmpWidth : tmpWidths) {
            for (String tmpText : tmpTexts) {
                boolean tmpExpected = DepictionUtil.isTextNarrowerThanImage(tmpWidth, tmpText);
                boolean tmpActual = DepictionUtil.isTextNarrowerThanImage(tmpWidth, tmpText, tmpFontMetrics);
                Assertions.assertEquals(tmpExpected, tmpActual,
                        "isTextNarrowerThanImage mismatch for width=" + tmpWidth + ", text=\"" + tmpText + "\"");
            }
        }
    }
    //
    /**
     * Tests that {@link DepictionUtil#fitIntegerDisplayToImageWidth(double, int, FontMetrics)}
     * produces the same result as the no-{@link FontMetrics} overload for a representative set of
     * image widths and integer values.  A shared {@link FontMetrics} is built once from a short-lived
     * {@link Graphics2D} and reused across all assertions.
     */
    @Test
    void testFitIntegerDisplayToImageWidthWithCachedFontMetrics() {
        Graphics2D tmpGraphics2D = DepictionUtil.getGraphicsInstanceWithStandardFont(1, 1);
        FontMetrics tmpFontMetrics = tmpGraphics2D.getFontMetrics();
        tmpGraphics2D.dispose();

        double tmpVeryNarrowImage = 2.0;
        int[] tmpValues = {1_234_567_890, 9_876_543, Integer.MAX_VALUE, 100_000};
        for (int tmpValue : tmpValues) {
            String tmpExpected = DepictionUtil.fitIntegerDisplayToImageWidth(tmpVeryNarrowImage, tmpValue);
            String tmpActual = DepictionUtil.fitIntegerDisplayToImageWidth(tmpVeryNarrowImage, tmpValue, tmpFontMetrics);
            Assertions.assertEquals(tmpExpected, tmpActual,
                    "fitIntegerDisplayToImageWidth mismatch for width=" + tmpVeryNarrowImage
                            + ", value=" + tmpValue);
        }
    }
    //
    /**
     * Tests that depictions requested with a white background are opaque white in the background and that
     * depictions requested with a transparent background stay transparent. Guards against the CDK 2.14.1 regression
     * where the background color passed to the depiction generator is not drawn anymore. Also checks that the
     * structure itself is drawn in both cases, so that a blank image does not pass.
     *
     * @throws Exception if the SMILES cannot be parsed or the depiction cannot be generated
     */
    @Test
    void testDepictBufferedImageBackground() throws Exception {
        IAtomContainer tmpAtomContainer = new SmilesParser(SilentChemObjectBuilder.getInstance())
                .parseSmiles("c1ccccc1CC(=O)O");
        BufferedImage tmpWhiteImage = DepictionUtil.depictBufferedImage(tmpAtomContainer, 1.0, 250, 200, false, true);
        int tmpWhiteCorner = tmpWhiteImage.getRGB(1, 1);
        Assertions.assertEquals(0xFFFFFFFF, tmpWhiteCorner,
                "Expected an opaque white background but corner pixel was " + Integer.toHexString(tmpWhiteCorner));
        Assertions.assertTrue(DepictionUtilTest.containsPixel(tmpWhiteImage, aPixel -> aPixel != 0xFFFFFFFF),
                "Expected the structure to be drawn on the white background but the image is blank white");
        BufferedImage tmpTransparentImage = DepictionUtil.depictBufferedImage(tmpAtomContainer, 1.0, 250, 200, false, false);
        int tmpTransparentCorner = tmpTransparentImage.getRGB(1, 1);
        Assertions.assertEquals(0, tmpTransparentCorner >>> 24,
                "Expected a transparent background but corner pixel was " + Integer.toHexString(tmpTransparentCorner));
        Assertions.assertTrue(DepictionUtilTest.containsPixel(tmpTransparentImage, aPixel -> (aPixel >>> 24) != 0),
                "Expected the structure to be drawn on the transparent background but the image is fully transparent");
    }
    //
    /**
     * Tests that a depiction with a text label requested with a white background is opaque white both in the
     * structure area and in the text label strip below it, and that the structure and the label are drawn.
     *
     * @throws Exception if the SMILES cannot be parsed
     */
    @Test
    void testDepictImageWithTextWhiteBackground() throws Exception {
        IAtomContainer tmpAtomContainer = new SmilesParser(SilentChemObjectBuilder.getInstance())
                .parseSmiles("c1ccccc1CC(=O)O");
        Image tmpImage = DepictionUtil.depictImageWithText(tmpAtomContainer, 1.0, 250, 225, "42", false, true);
        PixelReader tmpPixelReader = tmpImage.getPixelReader();
        int tmpWidth = (int) tmpImage.getWidth();
        int tmpHeight = (int) tmpImage.getHeight();
        int tmpStructureCorner = tmpPixelReader.getArgb(1, 1);
        Assertions.assertEquals(0xFFFFFFFF, tmpStructureCorner,
                "Expected an opaque white background in the structure area but corner pixel was "
                        + Integer.toHexString(tmpStructureCorner));
        int tmpLabelStripCorner = tmpPixelReader.getArgb(1, tmpHeight - 2);
        Assertions.assertEquals(0xFFFFFFFF, tmpLabelStripCorner,
                "Expected an opaque white background in the text label strip but corner pixel was "
                        + Integer.toHexString(tmpLabelStripCorner));
        Assertions.assertTrue(
                DepictionUtilTest.containsPixel(tmpPixelReader, 0, tmpWidth, 0,
                        tmpHeight - BasicDefinitions.DEFAULT_IMAGE_TEXT_LABEL_HEIGHT, aPixel -> aPixel != 0xFFFFFFFF),
                "Expected the structure to be drawn but the structure area is blank white");
        Assertions.assertTrue(
                DepictionUtilTest.containsPixel(tmpPixelReader, 0, tmpWidth,
                        tmpHeight - BasicDefinitions.DEFAULT_IMAGE_TEXT_LABEL_HEIGHT, tmpHeight, aPixel -> aPixel != 0xFFFFFFFF),
                "Expected the text label to be drawn but the label strip is blank white");
    }
    //
    /**
     * Tests that depicting a null molecule returns an error image of the requested size instead of throwing,
     * because callers like the histogram view pass null on purpose when a SMILES code cannot be parsed.
     */
    @Test
    void testDepictNullMoleculeReturnsErrorImage() {
        Image tmpImage = DepictionUtil.depictImage(null, 1.0, 250, 200, false, true);
        Assertions.assertEquals(250, tmpImage.getWidth());
        Assertions.assertEquals(200, tmpImage.getHeight());
        Image tmpImageWithText = DepictionUtil.depictImageWithText(null, 1.0, 250, 225, "42", false, true);
        Assertions.assertEquals(250, tmpImageWithText.getWidth());
        Assertions.assertEquals(225, tmpImageWithText.getHeight());
    }
    //
    /**
     * Tests that a single structure SVG is a complete SVG document of the given size in pixels with an opaque white
     * background.
     */
    @Test
    void testDepictSvg() throws Exception {
        IAtomContainer tmpAtomContainer = new SmilesParser(SilentChemObjectBuilder.getInstance())
                .parseSmiles("c1ccccc1CC(=O)O");
        String tmpSvg = DepictionUtil.depictSvg(tmpAtomContainer, 1500, 1000);
        Assertions.assertTrue(tmpSvg.contains("<svg"));
        Assertions.assertTrue(tmpSvg.trim().endsWith("</svg>"));
        Assertions.assertTrue(tmpSvg.contains("width='1500.0px' height='1000.0px'"));
        Assertions.assertTrue(tmpSvg.contains("fill='#FFFFFF'"));
    }
    //
    /**
     * Tests the SVG grid: empty titles draw no title, an empty molecule (used for structures that cannot be depicted)
     * is accepted, ids are unique although the same molecule is depicted twice, and the given molecules do not get the
     * titles.
     */
    @Test
    void testDepictSvgGrid() throws Exception {
        SmilesParser tmpSmilesParser = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IAtomContainer tmpAcid = tmpSmilesParser.parseSmiles("c1ccccc1CC(=O)O");
        IAtomContainer tmpPiperidine = tmpSmilesParser.parseSmiles("C1CCNCC1");
        IAtomContainer tmpEmpty = SilentChemObjectBuilder.getInstance().newAtomContainer();
        //depicted once before, like a molecule whose atom container is kept, which sets CDK ids on it
        DepictionUtil.depictSvg(tmpAcid, 250, 250);
        String tmpSvg = DepictionUtil.depictSvgGrid(
                List.of(tmpAcid, tmpPiperidine, tmpEmpty, tmpAcid),
                List.of("12 (3.4%)", "", "Error", "1 (0.1%)"),
                3);
        Assertions.assertTrue(tmpSvg.contains("<svg"));
        Assertions.assertEquals(3, tmpSvg.split("class='title", -1).length - 1);
        Assertions.assertEquals(1, tmpSvg.split("id='mol1bnd1'", -1).length - 1);
        Assertions.assertNull(tmpAcid.getTitle());
        Assertions.assertNull(tmpPiperidine.getTitle());
    }
    //
    /**
     * Tests that all structures of the SVG grid are drawn with the same bond length, so that small structures like
     * cyclopropane are not blown up next to large ones. A grid cell is as wide as the widest structure of its column
     * and as high as the highest of its row, so cyclopropane shares its column with caffeine and its row with
     * ibuprofen. Compares the longest bond line of each structure; these are single bonds of the same length.
     */
    @Test
    void testDepictSvgGridSameBondLength() throws Exception {
        SmilesParser tmpSmilesParser = new SmilesParser(SilentChemObjectBuilder.getInstance());
        List<IAtomContainer> tmpMolecules = List.of(
                tmpSmilesParser.parseSmiles("C1CC1"),
                tmpSmilesParser.parseSmiles("CC(C)Cc1ccc(cc1)C(C)C(=O)O"),
                tmpSmilesParser.parseSmiles("CN1C=NC2=C1C(=O)N(C(=O)N2C)C"),
                tmpSmilesParser.parseSmiles("CCCCCCCC"));
        String tmpSvg = DepictionUtil.depictSvgGrid(tmpMolecules, List.of("1", "2", "3", "4"), 2);
        Pattern tmpLinePattern = Pattern.compile(
                "<line id='mol(\\d+)bnd\\d+' class='bond' x1='([-.\\d]+)' y1='([-.\\d]+)' x2='([-.\\d]+)' y2='([-.\\d]+)'");
        Matcher tmpMatcher = tmpLinePattern.matcher(tmpSvg);
        double[] tmpLongestBond = new double[4];
        while (tmpMatcher.find()) {
            int tmpMolIndex = Integer.parseInt(tmpMatcher.group(1)) - 1;
            double tmpLength = Math.hypot(
                    Double.parseDouble(tmpMatcher.group(4)) - Double.parseDouble(tmpMatcher.group(2)),
                    Double.parseDouble(tmpMatcher.group(5)) - Double.parseDouble(tmpMatcher.group(3)));
            tmpLongestBond[tmpMolIndex] = Math.max(tmpLongestBond[tmpMolIndex], tmpLength);
        }
        Assertions.assertTrue(tmpLongestBond[0] > 0);
        Assertions.assertEquals(tmpLongestBond[0], tmpLongestBond[1], tmpLongestBond[0] * 0.02);
        Assertions.assertEquals(tmpLongestBond[0], tmpLongestBond[3], tmpLongestBond[0] * 0.02);
    }
    //
    /**
     * Tests that the SVG grid rejects title lists that do not match the molecules.
     */
    @Test
    void testDepictSvgGridRejectsMismatchedTitles() throws Exception {
        IAtomContainer tmpAtomContainer = new SmilesParser(SilentChemObjectBuilder.getInstance()).parseSmiles("CCO");
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> DepictionUtil.depictSvgGrid(List.of(tmpAtomContainer), List.of(), 1));
    }
    //</editor-fold>
    //
    //<editor-fold desc="Private methods">
    /**
     * Checks whether the given image contains at least one pixel whose ARGB value matches the given condition.
     *
     * @param anImage BufferedImage to scan
     * @param aCondition IntPredicate on the ARGB value of a pixel, as returned by BufferedImage.getRGB(int, int)
     * @return true if at least one pixel matches the condition
     */
    private static boolean containsPixel(BufferedImage anImage, IntPredicate aCondition) {
        for (int tmpX = 0; tmpX < anImage.getWidth(); tmpX++) {
            for (int tmpY = 0; tmpY < anImage.getHeight(); tmpY++) {
                if (aCondition.test(anImage.getRGB(tmpX, tmpY))) {
                    return true;
                }
            }
        }
        return false;
    }
    //
    /**
     * Checks whether the given region of a JavaFX image contains at least one pixel whose ARGB value matches the
     * given condition.
     *
     * @param aPixelReader PixelReader of the image to scan
     * @param aMinX first x coordinate to scan (inclusive)
     * @param aMaxX last x coordinate to scan (exclusive)
     * @param aMinY first y coordinate to scan (inclusive)
     * @param aMaxY last y coordinate to scan (exclusive)
     * @param aCondition IntPredicate on the ARGB value of a pixel, as returned by PixelReader.getArgb(int, int)
     * @return true if at least one pixel in the region matches the condition
     */
    private static boolean containsPixel(
            PixelReader aPixelReader,
            int aMinX,
            int aMaxX,
            int aMinY,
            int aMaxY,
            IntPredicate aCondition) {
        for (int tmpX = aMinX; tmpX < aMaxX; tmpX++) {
            for (int tmpY = aMinY; tmpY < aMaxY; tmpY++) {
                if (aCondition.test(aPixelReader.getArgb(tmpX, tmpY))) {
                    return true;
                }
            }
        }
        return false;
    }
    //</editor-fold>
}
