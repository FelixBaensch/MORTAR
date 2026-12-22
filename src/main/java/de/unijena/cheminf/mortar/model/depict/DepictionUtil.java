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

import de.unijena.cheminf.mortar.message.Message;
import de.unijena.cheminf.mortar.model.util.BasicDefinitions;

import javafx.embed.swing.SwingFXUtils;
import javafx.scene.image.Image;

import org.openscience.cdk.CDKConstants;
import org.openscience.cdk.depict.Depiction;
import org.openscience.cdk.depict.DepictionGenerator;
import org.openscience.cdk.exception.CDKException;
import org.openscience.cdk.interfaces.IAtomContainer;
import org.openscience.cdk.renderer.elements.MarkedElement;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Util class for depiction.
 *
 * @author Felix Baensch
 * @author Jonas Schaub
 * @version 1.0.0.0
 */
public class DepictionUtil {
    //<editor-fold desc="Decimal format patterns enum">
    /**
     * Progressively shorter scientific-notation {@link DecimalFormat} patterns used by
     * {@link #fitIntegerDisplayToImageWidth(double, int)} to shrink an integer label until it fits
     * within the target image width.
     * <br>The constants are ordered from most precise to least precise; iteration over
     * {@link #values()} therefore tries the most detailed representation first.
     * <br>To avoid sharing mutable and non-thread-safe {@link DecimalFormat} instances across
     * threads, only the pattern strings are stored here.
     */
    public enum IntegerFormatPattern {
        /** Three decimal places in scientific notation, e.g. {@code 1.235E3}. */
        THREE_DECIMALS_SCIENTIFIC("0.000E0"),
        /** Two decimal places in scientific notation, e.g. {@code 1.24E3}. */
        TWO_DECIMALS_SCIENTIFIC("0.00E0"),
        /** One decimal place in scientific notation, e.g. {@code 1.2E3}. */
        ONE_DECIMAL_SCIENTIFIC("0.0E0"),
        /** No decimal places in scientific notation, e.g. {@code 1E3}. */
        ZERO_DECIMALS_SCIENTIFIC("0E0");

        /** The {@link DecimalFormat} pattern string represented by this constant. */
        private final String pattern;

        /**
         * Creates the constant with the given pattern string.
         *
         * @param aPattern the {@link DecimalFormat} pattern string
         */
        IntegerFormatPattern(String aPattern) {
            this.pattern = aPattern;
        }

        /**
         * Returns the {@link DecimalFormat} pattern string.
         *
         * @return pattern string, never {@code null}
         */
        public String getPattern() {
            return this.pattern;
        }
    }
    //</editor-fold>
    //
    //<editor-fold desc="private static final class variables" defaultstate="collapsed">
    /**
     * Logger of this class.
     */
    private static final Logger LOGGER = Logger.getLogger(DepictionUtil.class.getName());
    //
    /**
     * Standard font name for depicting structure images with text.
     */
    private static final String FONT_NAME_FOR_IMAGE_WITH_TEXT = "Calibri";
    //
    /**
     * Standard font size for depicting structure images with text.
     */
    private static final int FONT_SIZE_FOR_IMAGE_WITH_TEXT = 20;
    //
    /**
     * Standard font style for depicting structure images with text.
     */
    private static final int FONT_STYLE_FOR_IMAGE_WITH_TEXT = Font.BOLD;
    //
    /**
     * Margin around SVG depictions as fraction of the smaller side of the image (or grid cell); the CDK default margin
     * lets fill to fit depictions touch the image border.
     */
    private static final double SVG_MARGIN_FRACTION = 0.05;
    //</editor-fold>
    //
    //<editor-fold desc="private constructor">
    /**
     * Private parameter-less constructor.
     * Introduced because Javadoc build complained about classes without declared default constructor.
     */
    private DepictionUtil() {
    }
    //</editor-fold>
    //
    //<editor-fold desc="public static methods" defaultstate="collapsed">
    /**
     * Creates and returns an Image of the given AtomContainer with given height and width.
     * The zoom factor will be 1.0 (meaning no zoom, the structure size is taken as is).
     * Background will be transparent and fill to fit will be off.
     *
     * @param anAtomContainer IAtomContainer; the molecule to depict
     * @param aWidth double for image width
     * @param aHeight  double for image height
     * @return Image of 2D structure of IAtomContainer
     */
    public static Image depictImageWithNoZoomNoFillToFitAndTransparentBackground(
            IAtomContainer anAtomContainer,
            double aWidth,
            double aHeight
    ) {
        return DepictionUtil.depictImage(
                anAtomContainer,
                1.0,
                aWidth,
                aHeight,
                false,
                false);
    }
    //
    /**
     * Creates and returns an Image of the AtomContainer with given height and default width
     * ({@value BasicDefinitions#DEFAULT_IMAGE_WIDTH_DEFAULT}).
     * The zoom factor will be 1.0 (meaning no zoom, the structure size is taken as is).
     * Background will be transparent and fill to fit will be off.
     *
     * @param anAtomContainer IAtomContainer; the molecule to depict
     * @param aHeight double for image height
     * @return Image of 2D structure of IAtomContainer
     */
    public static Image depictImageWithDefaultWidthNoZoomNoFillToFitAndTransparentBackground(
            IAtomContainer anAtomContainer,
            double aHeight
    ) {
        return DepictionUtil.depictImage(
                anAtomContainer,
                1.0,
                BasicDefinitions.DEFAULT_IMAGE_WIDTH_DEFAULT,
                aHeight,
                false,
                false);
    }
    //
    /**
     * Creates and returns an Image of the AtomContainer with given width and default height
     * ({@value BasicDefinitions#DEFAULT_IMAGE_HEIGHT_DEFAULT}).
     * The zoom factor will be 1.0 (meaning no zoom, the structure size is taken as is).
     * Background will be transparent and fill to fit will be off.
     *
     * @param anAtomContainer IAtomContainer; the molecule to depict
     * @param aWidth double for image width
     * @return Image of 2D structure of IAtomContainer
     */
    public static Image depictImageWithDefaultHeightNoZoomNoFillToFitAndTransparentBackground(
            IAtomContainer anAtomContainer,
            double aWidth
    ) {
        return DepictionUtil.depictImage(
                anAtomContainer,
                1.0,
                aWidth,
                BasicDefinitions.DEFAULT_IMAGE_HEIGHT_DEFAULT,
                false,
                false);
    }
    //
    /**
     * Creates and returns an Image of the AtomContainer with the given zoom factor and default width
     * ({@value BasicDefinitions#DEFAULT_IMAGE_WIDTH_DEFAULT}) and default height
     * ({@value BasicDefinitions#DEFAULT_IMAGE_HEIGHT_DEFAULT}).
     * Background will be transparent and fill to fit will be off.
     *
     * @param anAtomContainer IAtomContainer; the molecule to depict
     * @param aZoom double; the zoom is a scaling factor, specifying a zoom of 2 is double size, 0.5 half size, etc.
     * @return Image of 2D structure of IAtomContainer
     */
    public static Image depictImageWithDefaultWidthDefaultHeightNoFillToFitAndTransparentBackground(
            IAtomContainer anAtomContainer,
            double aZoom) {
        return DepictionUtil.depictImage(
                anAtomContainer,
                aZoom,
                BasicDefinitions.DEFAULT_IMAGE_WIDTH_DEFAULT,
                BasicDefinitions.DEFAULT_IMAGE_HEIGHT_DEFAULT,
                false,
                false);
    }
    /**
     * Creates and returns an Image of the AtomContainer with the given zoom factor and given width and height.
     * Background will be transparent and fill to fit will be off.
     *
     * @param anAtomContainer IAtomContainer; the molecule to depict
     * @param aZoom double; the zoom is a scaling factor, specifying a zoom of 2 is double size, 0.5 half size, etc.
     * @param aWidth double for image width
     * @param aHeight double for image height
     * @return Image of 2D structure of IAtomContainer
     */
    public static Image depictImageWithNoFillToFitAndTransparentBackground(
            IAtomContainer anAtomContainer,
            double aZoom,
            double aWidth,
            double aHeight) {
        return DepictionUtil.depictImage(
                anAtomContainer,
                aZoom,
                aWidth,
                aHeight,
                false,
                false);
    }
    //
    /**
     * Creates and returns an Image of the AtomContainer with the given zoom factor and given width and height
     * and fill to fit. Background will be transparent.
     *
     * @param anAtomContainer IAtomContainer; the molecule to depict
     * @param aZoom double; the zoom is a scaling factor, specifying a zoom of 2 is double size, 0.5 half size, etc.
     * @param aWidth double for image width
     * @param aHeight double for image height
     * @param aFillToFit boolean; if true, resizes depictions to fill all available space (only if a size is specified)
     * @return Image of 2D structure of IAtomContainer
     */
    public static Image depictImageWithTransparentBackground(
            IAtomContainer anAtomContainer,
            double aZoom,
            double aWidth,
            double aHeight,
            boolean aFillToFit) {
        return DepictionUtil.depictImage(
                anAtomContainer,
                aZoom,
                aWidth,
                aHeight,
                aFillToFit,
                false);
    }
    //
    /**
     * Creates and returns an Image of the AtomContainer with the given zoom factor and given width and height
     * and fill to fit and a white or transparent background.
     *
     * @param anAtomContainer IAtomContainer; the molecule to depict
     * @param aZoom double; the zoom is a scaling factor, specifying a zoom of 2 is double size, 0.5 half size, etc.
     * @param aWidth double for image width
     * @param aHeight double for image height
     * @param aFillToFit boolean; if true, resizes depictions to fill all available space (only if a size is specified)
     * @param isBackgroundWhite true if the image should have an opaque white background; false if the background
     *                          should be transparent
     * @return Image of 2D structure of IAtomContainer
     */
    public static Image depictImage(
            IAtomContainer anAtomContainer,
            double aZoom,
            double aWidth,
            double aHeight,
            boolean aFillToFit,
            boolean isBackgroundWhite
    ) {
        if (Objects.isNull(anAtomContainer)) {
            return DepictionUtil.depictNullMoleculeErrorImage(aWidth, aHeight);
        }
        try {
            BufferedImage tmpBufferedImage = DepictionUtil.depictBufferedImage(
                    anAtomContainer,
                    aZoom,
                    aWidth,
                    aHeight,
                    aFillToFit,
                    isBackgroundWhite);
            return SwingFXUtils.toFXImage(tmpBufferedImage, null);
        } catch (CDKException | NullPointerException anException) {
            DepictionUtil.LOGGER.log(Level.SEVERE, anException.toString(), anException);
            return DepictionUtil.depictErrorImage(
                    DepictionUtil.getErrorImageMessage(anException),
                    aWidth > 0 ? (int) aWidth : (int) BasicDefinitions.DEFAULT_IMAGE_WIDTH_DEFAULT,
                    aHeight > 0 ? (int) aHeight : (int) BasicDefinitions.DEFAULT_IMAGE_HEIGHT_DEFAULT);
        }
    }
    //
    /**
     * Creates and returns an image of the given error message.
     *
     * @param aMessage String; the error message to depict
     * @param aWidth int for image width
     * @param aHeight int for image height
     * @return Image of given String
     */
    public static Image depictErrorImage(String aMessage, int aWidth, int aHeight) {
        String tmpMessage = aMessage;
        if (Objects.isNull(tmpMessage) || tmpMessage.isBlank()) {
            tmpMessage = Message.get("DepictionUtil.ErrorImage.defaultMessage");
        }
        if (aWidth <= 0 || aHeight <= 0) {
            aWidth = (int) BasicDefinitions.DEFAULT_IMAGE_WIDTH_DEFAULT;
            aHeight = (int) BasicDefinitions.DEFAULT_IMAGE_HEIGHT_DEFAULT;
        }
        BufferedImage tmpBufferedImage = new BufferedImage(aWidth, aHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D tmpGraphic = tmpBufferedImage.createGraphics();
        DepictionUtil.configureGraphics2D(tmpGraphic);
        tmpGraphic.setColor(Color.BLACK);
        Font tmpFont = new Font(DepictionUtil.FONT_NAME_FOR_IMAGE_WITH_TEXT,
                DepictionUtil.FONT_STYLE_FOR_IMAGE_WITH_TEXT,
                DepictionUtil.FONT_SIZE_FOR_IMAGE_WITH_TEXT);
        tmpGraphic.setFont(tmpFont);
        FontMetrics tmpFontMetrics = tmpGraphic.getFontMetrics();
        int tmpTextWidth = tmpFontMetrics.stringWidth(tmpMessage);
        int tmpTextPositionX = (aWidth - tmpTextWidth) / 2;
        int tmpTextPositionY = ((aHeight - tmpFontMetrics.getHeight()) / 2) + tmpFontMetrics.getAscent();
        tmpGraphic.drawString(tmpMessage, tmpTextPositionX, tmpTextPositionY);
        tmpGraphic.dispose();
        return SwingFXUtils.toFXImage(tmpBufferedImage, null);
    }
    //
    /**
     * Creates and returns a {@link Graphics2D} instance backed by a {@link BufferedImage} of the given dimensions,
     * configured with the MORTAR standard rendering hints (see {@link #configureGraphics2D(Graphics2D)}) and the
     * standard text font ({@value #FONT_NAME_FOR_IMAGE_WITH_TEXT}, {@value #FONT_STYLE_FOR_IMAGE_WITH_TEXT},
     * {@value #FONT_SIZE_FOR_IMAGE_WITH_TEXT} pt).
     * <p>
     * This method is intended for use in scenarios where many images with fitted text labels need to be created, so the
     * Graphics2D and FontMetrics instances can be reused.
     * </p>
     * <p>
     * <b>The caller is responsible for disposing the returned instance</b> by calling
     * {@link Graphics2D#dispose()} when it is no longer needed.
     * </p>
     *
     * @param anImageWidth  width in pixels of the backing image; must be &gt; 0
     * @param anImageHeight height in pixels of the backing image; must be &gt; 0
     * @return a fully configured {@link Graphics2D} with the standard MORTAR text font set
     */
    public static Graphics2D getGraphicsInstanceWithStandardFont(int anImageWidth, int anImageHeight) {
        if (anImageWidth <= 0 || anImageHeight <= 0) {
            throw new IllegalArgumentException("image width and height need to be positive and larger than 0!");
        }
        BufferedImage tmpBufferedImage = new BufferedImage(anImageWidth, anImageHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D tmpGraphics2d = tmpBufferedImage.createGraphics();
        DepictionUtil.configureGraphics2D(tmpGraphics2d);
        Font tmpFont = new Font(
                DepictionUtil.FONT_NAME_FOR_IMAGE_WITH_TEXT,
                DepictionUtil.FONT_STYLE_FOR_IMAGE_WITH_TEXT,
                DepictionUtil.FONT_SIZE_FOR_IMAGE_WITH_TEXT);
        tmpGraphics2d.setFont(tmpFont);
        return tmpGraphics2d;
    }
    //
    /**
     * Checks whether the given text would be narrower than the image if both are used with depictImageWithText().
     * Uses a pre-created {@link FontMetrics} instance to avoid allocating a {@link BufferedImage}/{@link Graphics2D}
     * on every call. Prefer this overload when the method is invoked repeatedly (e.g. inside a table cell factory)
     * and you can share a single {@link FontMetrics} across all calls.
     * Obtain a suitable instance via
     * {@link #getGraphicsInstanceWithStandardFont(int, int)} followed by {@link Graphics2D#getFontMetrics()}.
     *
     * @param anImageWidth the width of the image that is intended to be generated
     * @param aText the text that is supposed to be included in the image
     * @param aFontMetrics a {@link FontMetrics} instance configured with the standard MORTAR text font;
     *                     must not be {@code null}
     * @return true if the text would be narrower than the image; false otherwise
     */
    public static boolean isTextNarrowerThanImage(double anImageWidth, String aText, FontMetrics aFontMetrics) {
        int tmpTextWidth = aFontMetrics.stringWidth(aText);
        //not using <= here because a text that has no padding to the image sides looks crammed
        return tmpTextWidth < anImageWidth;
    }
    //
    /**
     * Checks whether the given text would be narrower than the image if both are used with depictImageWithText().
     * Allocates a temporary {@link BufferedImage} and {@link Graphics2D} internally.
     * When this method is called repeatedly (e.g. in a table cell factory), consider using
     * {@link #isTextNarrowerThanImage(double, String, FontMetrics)} with a shared {@link FontMetrics} instance
     * to avoid per-call allocations.
     *
     * @param anImageWidth the width of the image that is intended to be generated
     * @param aText the text that is supposed to be included in the image
     * @return true if the text would be narrower than the image; false otherwise
     */
    public static boolean isTextNarrowerThanImage(double anImageWidth, String aText) {
        Graphics2D tmpGraphics2d = null;
        try {
            //the image is only created to obtain the Graphics2D instance; its width does not matter
            tmpGraphics2d = DepictionUtil.getGraphicsInstanceWithStandardFont(1, 1);
            return DepictionUtil.isTextNarrowerThanImage(anImageWidth, aText, tmpGraphics2d.getFontMetrics());
        } finally {
            if (tmpGraphics2d != null) {
                tmpGraphics2d.dispose();
            }
        }
    }
    //
    /**
     * Formats the given integer value using progressively shorter decimal formats until the resulting text is narrower
     * than the given image width (using the default text font). If all formats are too wide, scientific notation
     * with no decimals will be used as a last resort. Note that no initial check is performed whether the given value
     * in standard String notation is actually wider than the given image width. This must be done by the calling code!
     * Uses a pre-created {@link FontMetrics} instance to avoid allocating a {@link BufferedImage}/{@link Graphics2D}
     * on every call. Prefer this overload when the method is invoked repeatedly (e.g. inside a table cell factory)
     * and you can share a single {@link FontMetrics} across all calls.
     * Obtain a suitable instance via
     * {@link #getGraphicsInstanceWithStandardFont(int, int)} followed by {@link Graphics2D#getFontMetrics()}.
     *
     * @param anImageWidth the width of the image that is intended to be generated
     * @param aValue the value that is supposed to be included in the image
     * @param aFontMetrics a {@link FontMetrics} instance configured with the standard MORTAR text font;
     *                     must not be {@code null}
     * @return a String representation of the given value that is narrower than the given image width when using the
     * default text font
     */
    public static String fitIntegerDisplayToImageWidth(double anImageWidth, int aValue, FontMetrics aFontMetrics) {
        String tmpResult = String.valueOf(aValue);
        Locale tmpDefaultLocale = Locale.getDefault();
        DecimalFormatSymbols tmpSymbols = new DecimalFormatSymbols(tmpDefaultLocale);
        for (IntegerFormatPattern tmpFormatPattern : IntegerFormatPattern.values()) {
            DecimalFormat tmpDecimalFormat = new DecimalFormat(tmpFormatPattern.getPattern(), tmpSymbols);
            tmpResult = tmpDecimalFormat.format(aValue);
            int tmpTextWidth = aFontMetrics.stringWidth(tmpResult);
            if (tmpTextWidth < anImageWidth) {
                return tmpResult;
            }
        }
        // Last resort: return the formatted string produced last, since it is the shortest one possible
        return tmpResult;
    }
    //
    /**
     * Formats the given integer value using progressively shorter decimal formats until the resulting text is narrower
     * than the given image width (using the default text font). If all formats are too wide, scientific notation
     * with no decimals will be used as a last resort. Note that no initial check is performed whether the given value
     * in standard String notation is actually wider than the given image width. This must be done by the calling code!
     * Allocates a temporary {@link BufferedImage} and {@link Graphics2D} internally.
     * When this method is called repeatedly (e.g. in a table cell factory), consider using
     * {@link #fitIntegerDisplayToImageWidth(double, int, FontMetrics)} with a shared {@link FontMetrics} instance
     * to avoid per-call allocations.
     *
     * @param anImageWidth the width of the image that is intended to be generated
     * @param aValue the value that is supposed to be included in the image
     * @return a String representation of the given value that is narrower than the given image width when using the
     * default text font
     */
    public static String fitIntegerDisplayToImageWidth(double anImageWidth, int aValue) {
        Graphics2D tmpGraphics2d = null;
        try {
            //the image is only created to obtain the Graphics2D instance; its width does not matter
            tmpGraphics2d = DepictionUtil.getGraphicsInstanceWithStandardFont(1, 1);
            return DepictionUtil.fitIntegerDisplayToImageWidth(anImageWidth, aValue, tmpGraphics2d.getFontMetrics());
        } finally {
            if (tmpGraphics2d != null) {
                tmpGraphics2d.dispose();
            }
        }
    }
    //
    /**
     * Depicts and returns an image of the AtomContainer with the given text below it.
     * Background will be transparent and fill to fit turned off.
     *
     * @param anAtomContainer IAtomContainer; the molecule to depict
     * @param aZoom double; the zoom is a scaling factor, specifying a zoom of 2 is double size, 0.5 half size, etc.
     * @param aWidth double for image width
     * @param aHeight double for image height
     * @param aString String; the text label below the structure
     * @return Image of 2D structure of IAtomContainer with given String below
     */
    public static Image depictImageWithTextNoFillToFitAndTransparentBackground(
            IAtomContainer anAtomContainer,
            double aZoom,
            double aWidth,
            double aHeight,
            String aString
    ) {
        return DepictionUtil.depictImageWithText(
                anAtomContainer,
                aZoom,
                aWidth,
                aHeight,
                aString,
                false,
                false);
    }
    //
    /**
     * Depicts and returns an image of the AtomContainer with the given text below it.
     *
     * @param anAtomContainer the molecule to depict
     * @param aZoom double; the zoom is a scaling factor, specifying a zoom of 2 is double size, 0.5 half size, etc.
     * @param aWidth double for image width
     * @param aHeight double for image height
     * @param aText text label below the structure
     * @param aFillToFit if true, resize depictions to fill all available space
     * @param anIsBackgroundWhite true if the image should have an opaque white background; false if the background
     *                            should be transparent
     * @return Image of 2D structure of IAtomContainer with given text below
     */
    public static Image depictImageWithText(
            IAtomContainer anAtomContainer,
            double aZoom,
            double aWidth,
            double aHeight,
            String aText,
            boolean aFillToFit,
            boolean anIsBackgroundWhite
    ) {
        if (Objects.isNull(anAtomContainer)) {
            return DepictionUtil.depictNullMoleculeErrorImage(aWidth, aHeight);
        }
        if (aHeight < BasicDefinitions.DEFAULT_IMAGE_TEXT_LABEL_HEIGHT) {
            DepictionUtil.LOGGER.log(Level.WARNING,
                    "Given image height is smaller than the required text label height");
            return DepictionUtil.depictErrorImage(
                    Message.get("DepictionUtil.ErrorImage.imageHeightSmallerThanTextLabelHeight"),
                    aWidth > 0 ? (int) aWidth : (int) BasicDefinitions.DEFAULT_IMAGE_WIDTH_DEFAULT,
                    aHeight > 0 ? (int) aHeight : (int) BasicDefinitions.DEFAULT_IMAGE_HEIGHT_DEFAULT);
        }
        try {
            BufferedImage tmpMolBufferedImage = DepictionUtil.depictBufferedImage(
                    anAtomContainer,
                    aZoom,
                    aWidth,
                    aHeight - BasicDefinitions.DEFAULT_IMAGE_TEXT_LABEL_HEIGHT,
                    aFillToFit,
                    anIsBackgroundWhite);
            BufferedImage tmpBufferedImage = new BufferedImage(
                    tmpMolBufferedImage.getWidth(),
                    tmpMolBufferedImage.getHeight() + BasicDefinitions.DEFAULT_IMAGE_TEXT_LABEL_HEIGHT,
                    anIsBackgroundWhite ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB);
            Graphics2D tmpGraphics2d = tmpBufferedImage.createGraphics();
            try {
                DepictionUtil.configureGraphics2D(tmpGraphics2d);
                if (anIsBackgroundWhite) {
                    //this fill is independent of the CDK background workaround in depictBufferedImage() and must stay
                    // when that workaround is removed, because it also covers the text label strip below the structure
                    tmpGraphics2d.setColor(Color.WHITE);
                    tmpGraphics2d.fillRect(0, 0, tmpBufferedImage.getWidth(), tmpBufferedImage.getHeight());
                }
                tmpGraphics2d.drawImage(tmpMolBufferedImage, 0, 0,null);
                tmpGraphics2d.setColor(Color.BLACK);
                tmpGraphics2d.setFont(new Font(DepictionUtil.FONT_NAME_FOR_IMAGE_WITH_TEXT,
                        DepictionUtil.FONT_STYLE_FOR_IMAGE_WITH_TEXT,
                        DepictionUtil.FONT_SIZE_FOR_IMAGE_WITH_TEXT));
                FontMetrics tmpFontMetric = tmpGraphics2d.getFontMetrics();
                int tmpTextWidth = tmpFontMetric.stringWidth(aText);
                tmpGraphics2d.drawString(
                        aText,
                        (tmpBufferedImage.getWidth() / 2) - tmpTextWidth / 2,
                        tmpBufferedImage.getHeight() - tmpFontMetric.getDescent());
            } finally {
                tmpGraphics2d.dispose();
            }
            return SwingFXUtils.toFXImage(tmpBufferedImage, null);
        } catch (CDKException | NullPointerException anException) {
            DepictionUtil.LOGGER.log(Level.SEVERE, anException.toString(), anException);
            return DepictionUtil.depictErrorImage(
                    DepictionUtil.getErrorImageMessage(anException),
                    aWidth > 0 ? (int) aWidth : (int) BasicDefinitions.DEFAULT_IMAGE_WIDTH_DEFAULT,
                    aHeight > 0 ? (int) aHeight : (int) BasicDefinitions.DEFAULT_IMAGE_HEIGHT_DEFAULT);
        }
    }
    //
    /**
     * Creates and returns an SVG document of the given AtomContainer with the given width and height (in pixels),
     * fill to fit and an opaque white background, i.e. the vector counterpart of the structure images copied to the
     * clipboard.
     *
     * @param anAtomContainer IAtomContainer; the molecule to depict
     * @param aWidth double for image width
     * @param aHeight double for image height
     * @return SVG document of the 2D structure as string
     * @throws CDKException if a depiction cannot be generated
     */
    public static String depictSvg(IAtomContainer anAtomContainer, double aWidth, double aHeight) throws CDKException {
        Objects.requireNonNull(anAtomContainer, "anAtomContainer (instance of IAtomContainer) is null.");
        return DepictionUtil.createDepictionGenerator(1.0, aWidth, aHeight, true, true)
                .withMargin(DepictionUtil.SVG_MARGIN_FRACTION * Math.min(aWidth, aHeight))
                .depict(anAtomContainer).toSvgStr(Depiction.UNITS_PX);
    }
    //
    /**
     * Creates and returns an SVG document of the given AtomContainers drawn as a grid with the given number of
     * columns, an opaque white background and the same bond length in all structures. The number of rows follows
     * from the number of structures. Each structure gets the title at the same position in the given title list
     * below it; an empty title draws no title. The given AtomContainers are not changed, titles are set on clones.
     *
     * @param anAtomContainerList IAtomContainer list; the molecules to depict
     * @param aTitleList titles of the molecules, same size as anAtomContainerList
     * @param aColumnCount number of grid columns, at least 1
     * @param aCellWidth width of one grid cell in pixels
     * @param aCellHeight height of one grid cell in pixels
     * @return SVG document of the grid as string
     * @throws CDKException if a depiction cannot be generated
     */
    public static String depictSvgGrid(
            List<IAtomContainer> anAtomContainerList,
            List<String> aTitleList,
            int aColumnCount,
            double aCellWidth,
            double aCellHeight
    ) throws CDKException {
        Objects.requireNonNull(anAtomContainerList, "anAtomContainerList is null.");
        Objects.requireNonNull(aTitleList, "aTitleList is null.");
        if (anAtomContainerList.isEmpty() || anAtomContainerList.size() != aTitleList.size() || aColumnCount < 1) {
            throw new IllegalArgumentException("The molecule list must not be empty and must have the same size as the "
                    + "title list, and the column count must be at least 1.");
        }
        int tmpColumnCount = Math.min(aColumnCount, anAtomContainerList.size());
        int tmpRowCount = (anAtomContainerList.size() + tmpColumnCount - 1) / tmpColumnCount;
        List<IAtomContainer> tmpTitledAtomContainerList = new ArrayList<>(anAtomContainerList.size());
        boolean tmpHasTitles = false;
        for (int i = 0; i < anAtomContainerList.size(); i++) {
            IAtomContainer tmpClone;
            try {
                tmpClone = anAtomContainerList.get(i).clone();
            } catch (CloneNotSupportedException anException) {
                throw new CDKException("Molecule could not be cloned for depiction.", anException);
            }
            //CDK writes the ids set by earlier depictions of the molecule into the SVG; removed so that the ids of
            // the grid are unique even if the same molecule is depicted twice or was depicted before
            tmpClone.removeProperty(MarkedElement.ID_KEY);
            tmpClone.atoms().forEach(anAtom -> anAtom.removeProperty(MarkedElement.ID_KEY));
            tmpClone.bonds().forEach(aBond -> aBond.removeProperty(MarkedElement.ID_KEY));
            String tmpTitle = aTitleList.get(i) == null ? "" : aTitleList.get(i);
            tmpClone.setProperty(CDKConstants.TITLE, tmpTitle);
            tmpHasTitles |= !tmpTitle.isEmpty();
            tmpTitledAtomContainerList.add(tmpClone);
        }
        //fill to fit scales the whole grid, so all structures keep the same bond length
        DepictionGenerator tmpGenerator = DepictionUtil.createDepictionGenerator(
                1.0, aCellWidth * tmpColumnCount, aCellHeight * tmpRowCount, true, true)
                .withMargin(DepictionUtil.SVG_MARGIN_FRACTION * Math.min(aCellWidth, aCellHeight));
        if (tmpHasTitles) {
            //CDK draws titles in red by default; black like the frequency labels in the overview
            tmpGenerator = tmpGenerator.withMolTitle().withTitleColor(Color.BLACK);
        }
        return tmpGenerator.depict(tmpTitledAtomContainerList, tmpRowCount, tmpColumnCount).toSvgStr(Depiction.UNITS_PX);
    }
    //</editor-fold>
    //
    //<editor-fold desc="package-private static methods" defaultstate="collapsed">
    /**
     * Creates and returns a BufferedImage of given IAtomContainer. Package-private to be accessible in tests.
     *
     * @param anAtomContainer IAtomContainer; the molecule to depict
     * @param aZoom double; the zoom is a scaling factor, specifying a zoom of 2 is double size, 0.5 half size, etc.
     * @param aWidth double for image width
     * @param aHeight double for image height
     * @param aFillToFit boolean; if true, resizes depictions to fill all available space (only if a size is specified)
     * @param isBackgroundWhite true if the image should have an opaque white background; false if the background
     *                          should be transparent
     * @return BufferedImage of given IAtomContainer
     * @throws CDKException if a depiction cannot be generated
     */
    static BufferedImage depictBufferedImage(
            IAtomContainer anAtomContainer,
            double aZoom,
            double aWidth,
            double aHeight,
            boolean aFillToFit,
            boolean isBackgroundWhite
    ) throws CDKException {
        BufferedImage tmpDepiction = DepictionUtil.createDepictionGenerator(aZoom, aWidth, aHeight, aFillToFit, isBackgroundWhite)
                .depict(anAtomContainer).toImg();
        if (!isBackgroundWhite) {
            return tmpDepiction;
        }
        //workaround: since CDK 2.14, toImg() does not draw the background color (the background rectangle gets a
        // negative height under the y-flip transform of the AWTDrawVisitor and is not filled), so the image stays
        // transparent; therefore, the depiction is drawn onto an opaque white image here
        //TODO: remove this workaround again (return the toImg() result directly) when updating to the next CDK release
        // after 2.14.1; the root issue is already fixed upstream by CDK commit 6f487ba388 (2026-11-13), which makes
        // the depiction classes pass a negative height that the y-flip turns into a positive one
        BufferedImage tmpWhiteBackgroundImage = new BufferedImage(
                tmpDepiction.getWidth(),
                tmpDepiction.getHeight(),
                BufferedImage.TYPE_INT_RGB);
        Graphics2D tmpGraphics2d = tmpWhiteBackgroundImage.createGraphics();
        try {
            tmpGraphics2d.setColor(Color.WHITE);
            tmpGraphics2d.fillRect(0, 0, tmpWhiteBackgroundImage.getWidth(), tmpWhiteBackgroundImage.getHeight());
            tmpGraphics2d.drawImage(tmpDepiction, 0, 0, null);
        } finally {
            tmpGraphics2d.dispose();
        }
        return tmpWhiteBackgroundImage;
    }
    //</editor-fold>
    //
    //<editor-fold desc="private static methods" defaultstate="collapsed">
    /**
     * Creates the CDK depiction generator with the MORTAR standard settings used for all structure depictions.
     *
     * @param aZoom double; the zoom is a scaling factor, specifying a zoom of 2 is double size, 0.5 half size, etc.
     * @param aWidth double for image width
     * @param aHeight double for image height
     * @param aFillToFit boolean; if true, resizes depictions to fill all available space (only if a size is specified)
     * @param isBackgroundWhite true for an opaque white background; false for a transparent background
     * @return configured depiction generator
     */
    private static DepictionGenerator createDepictionGenerator(
            double aZoom,
            double aWidth,
            double aHeight,
            boolean aFillToFit,
            boolean isBackgroundWhite
    ) {
        DepictionGenerator tmpGenerator = new DepictionGenerator()
                .withAtomColors()
                .withAromaticDisplay()
                .withSize(aWidth, aHeight)
                .withZoom(aZoom)
                //color is white by sRGB values and fourth param alpha decides over opaque (1.0f) and transparent (0.0f)
                .withBackgroundColor(new Color(1.0f, 1.0f, 1.0f, isBackgroundWhite? 1.0f : 0.0f));
        if (aFillToFit) {
            tmpGenerator = tmpGenerator.withFillToFit();
        }
        return tmpGenerator;
    }
    //
    /**
     * Returns the message to show in an error image for the given exception caught during depiction. CDK exception
     * messages are shown as they are; other exceptions (e.g. unexpected NullPointerExceptions) only get a generic
     * message, because their JVM-generated messages are not meaningful to users. The full exception is logged by the
     * caller anyway. A null molecule is checked for before depiction and does not get here,
     * see {@link #depictNullMoleculeErrorImage(double, double)}.
     *
     * @param anException the exception caught during depiction
     * @return message for the error image; may be null, which depictErrorImage() replaces with a generic message
     */
    private static String getErrorImageMessage(Exception anException) {
        if (anException instanceof CDKException) {
            return anException.getMessage();
        }
        return Message.get("DepictionUtil.ErrorImage.depictionFailed");
    }
    //
    /**
     * Returns the error image for a null molecule. Some callers pass null on purpose, e.g. the histogram view when
     * the SMILES code of a fragment cannot be parsed, and rely on this error image.
     *
     * @param aWidth double for image width; the default width is used if it is not positive
     * @param aHeight double for image height; the default height is used if it is not positive
     * @return error image stating that no molecule was given
     */
    private static Image depictNullMoleculeErrorImage(double aWidth, double aHeight) {
        DepictionUtil.LOGGER.log(Level.WARNING, "Null molecule provided for depiction, returning an error image");
        return DepictionUtil.depictErrorImage(
                Message.get("DepictionUtil.ErrorImage.nullMolecule"),
                aWidth > 0 ? (int) aWidth : (int) BasicDefinitions.DEFAULT_IMAGE_WIDTH_DEFAULT,
                aHeight > 0 ? (int) aHeight : (int) BasicDefinitions.DEFAULT_IMAGE_HEIGHT_DEFAULT);
    }
    //
    /**
     * Configures the given Graphics2D instance according to the MORTAR standard.
     *
     * @param aGraphics2d Graphics2D instance
     */
    private static void configureGraphics2D(Graphics2D aGraphics2d) {
        aGraphics2d.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
        aGraphics2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        aGraphics2d.setRenderingHint(RenderingHints.KEY_COLOR_RENDERING, RenderingHints.VALUE_COLOR_RENDER_QUALITY);
        aGraphics2d.setRenderingHint(RenderingHints.KEY_DITHERING, RenderingHints.VALUE_DITHER_ENABLE);
        aGraphics2d.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        aGraphics2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        aGraphics2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        aGraphics2d.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        aGraphics2d.addRenderingHints(new RenderingHints(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON));
    }
    //</editor-fold>
}
