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

package de.unijena.cheminf.mortar.model.io;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import de.unijena.cheminf.mortar.controller.TabNames;
import de.unijena.cheminf.mortar.gui.util.GuiUtil;
import de.unijena.cheminf.mortar.message.Message;
import de.unijena.cheminf.mortar.model.data.FragmentDataModel;
import de.unijena.cheminf.mortar.model.data.MoleculeDataModel;
import de.unijena.cheminf.mortar.model.depict.DepictionUtil;
import de.unijena.cheminf.mortar.model.fragmentation.algorithm.IMoleculeFragmenter;
import de.unijena.cheminf.mortar.model.settings.SettingsContainer;
import de.unijena.cheminf.mortar.model.util.BasicDefinitions;
import de.unijena.cheminf.mortar.model.util.ChemUtil;
import de.unijena.cheminf.mortar.model.util.FileUtil;
import de.unijena.cheminf.mortar.model.util.IDisplayEnum;
import de.unijena.cheminf.mortar.model.util.MiscUtil;

import javafx.collections.ObservableList;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.control.ButtonType;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import org.openscience.cdk.aromaticity.Kekulization;
import org.openscience.cdk.exception.CDKException;
import org.openscience.cdk.interfaces.IAtomContainer;
import org.openscience.cdk.io.MDLV2000Writer;
import org.openscience.cdk.io.PDBWriter;
import org.openscience.cdk.io.SDFWriter;

import javax.imageio.ImageIO;

import java.awt.image.BufferedImage;
import java.io.BufferedWriter;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Exporter.
 *
 * @author Betuel Sevindik
 * @author Samuel Behr
 * @author Felix Baensch
 * @author Jonas Schaub
 * @version 1.0.0.0
 */
public class Exporter {
    //<editor-fold desc="Enum ExportTypes" defaultstate="collapsed">
    /**
     * Enum for different file types to export.
     */
    public enum ExportTypes {
        /**
         * enum value for item csv file.
         */
        ITEM_CSV_FILE,
        /**
         * enum value for item pdf file.
         */
        ITEM_PDF_FILE,
        /**
         * enum value for fragments csv file.
         */
        FRAGMENT_CSV_FILE,
        /**
         * enum value for fragments pdf file.
         */
        FRAGMENT_PDF_FILE,
        /**
         * enum value for single sd file.
         */
        FRAGMENT_SINGLE_SD_FILE,
        /**
         * enum value for sd file.
         */
        FRAGMENT_MULTIPLE_SD_FILES,
        /**
         * enum value for pdb file.
         */
        FRAGMENT_PDB_FILE,
        /**
         * enum value for molecules csv file.
         */
        MOLECULE_CSV_FILE,
        /**
         * enum value for molecules single sd file.
         */
        MOLECULE_SD_FILE,
        /**
         * enum value for histogram CSV file.
         */
        HISTOGRAM_CSV_FILE;
    }
    //</editor-fold>
    //
    /**
     * Enum for different file extension
     */
    public enum FileExtension {
        /**
         * Enum for csv extension.
         */
        CSV(".csv"),
        /**
         * Enum for pdf extension.
         */
        PDF(".pdf"),
        /**
         * Enum for sdf extension.
         */
        SDF(".sdf"),
        /**
         * Enum for pdb extension.
         */
        PDB(".pdb"),
        /**
         * Enum for png extension.
         */
        PNG(".png"),
        ;
        //
        /**
         * String value of enum
         */
        private final String extension;
        //
        /**
         * Enum for different file extension
         *
         * @param anExtension String value of extension
         */
        FileExtension (final String anExtension) {
            this.extension = anExtension;
        }
        //
        /**
         * Returns the string value of extension
         *
         * @return String value of extension
         */
        @Override
        public String toString() {
            return extension;
        }
    }
    //
    //<editor-fold desc="Enum CSVSeparator">
    /**
     * Enum for allowed CSV file export separator chars.
     */
    public enum CSVSeparator implements IDisplayEnum {
        /**
         * Comma.
         */
        COMMA(',', Message.get("Exporter.CSVSeparator.Comma.displayName"), Message.get("Exporter.CSVSeparator.Comma.tooltip")),
        /**
         * Semicolon.
         */
        SEMICOLON(';', Message.get("Exporter.CSVSeparator.Semicolon.displayName"), Message.get("Exporter.CSVSeparator.Semicolon.tooltip")),
        /**
         * Tab.
         */
        TAB('\t', Message.get("Exporter.CSVSeparator.Tab.displayName"), Message.get("Exporter.CSVSeparator.Tab.tooltip")),
        /**
         * Space.
         */
        SPACE(' ', Message.get("Exporter.CSVSeparator.Space.displayName"), Message.get("Exporter.CSVSeparator.Space.tooltip"));
        /**
         * Character representation of the wrapped separator char.
         */
        private final char separatorChar;
        /**
         * Language-specific name for display in GUI.
         */
        private final String displayName;
        /**
         * Language-specific tooltip text for display in GUI.
         */
        private final String tooltip;
        /**
         * Constructor setting the wrapped separator char, display name, and tooltip text.
         *
         * @param aSeparatorChar CSV separator character to use when this option is selected
         * @param aDisplayName display name
         * @param aTooltipText tooltip text
         */
        private CSVSeparator(char aSeparatorChar, String aDisplayName, String aTooltipText) {
            this.separatorChar = aSeparatorChar;
            this.displayName = aDisplayName;
            this.tooltip = aTooltipText;
        }
        /**
         * Returns the character representation of this separator.
         *
         * @return CSV separator char
         */
        public char getSeparatorChar() {
            return this.separatorChar;
        }
        //
        @Override
        public String getDisplayName() {
            return this.displayName;
        }
        //
        @Override
        public String getTooltipText() {
            return this.tooltip;
        }
    }
    //</editor-fold>
    //
    //<editor-fold desc="Public static final class constants">
    /**
     * Key of the property (SD file data field) under which the MORTAR ID of exported molecules and fragments is written.
     */
    public static final String ID_PROPERTY_KEY = "MORTAR_ID";
    /**
     * Property key (data field name) under which the full name of a structure is written to exported SD files if it is
     * longer than {@link #MOLFILE_TITLE_MAX_LENGTH} and is therefore cut off in the title line. It is used as name when
     * the file is re-imported, see {@link Importer}.
     */
    public static final String NAME_PROPERTY_KEY = "MORTAR_NAME";
    /**
     * Maximum length of the title line of a molfile according to the format specification. Longer titles are cut off by
     * the CDK writers.
     */
    public static final int MOLFILE_TITLE_MAX_LENGTH = 80;
    //</editor-fold>
    //
    //<editor-fold defaultstate="collapsed" desc="Private static final class constants">
    /**
     * Logger of this class.
     */
    private static final Logger LOGGER = Logger.getLogger(Exporter.class.getName());
    //
    /**
     * Name of directory generated for exporting a stream of fragment files.
     */
    private static final String FRAGMENTS_EXPORT_DIRECTORY_NAME = "MORTAR_Fragments_Export";
    //
    /**
     * File name proposal for structure exports if no proposal is given.
     */
    private static final String DEFAULT_STRUCTURE_EXPORT_FILE_NAME = "Structures";
    //
    /**
     * Font for cells in exported PDF files.
     */
    private static final Font PDF_CELL_FONT = FontFactory.getFont(FontFactory.TIMES, 12, Font.BOLD);
    //</editor-fold>
    //
    // <editor-fold defaultstate="collapsed" desc="Private final variables">
    /**
     * Container for general settings for managing, preserving, and reloading application settings.
     */
    private final SettingsContainer settingsContainer;
    //</editor-fold>
    //
    //<editor-fold desc="Private variables" defaultstate="collapsed">
    /**
     * Directory that was created by the last export into separate files (separate SD files or PDB files) of this
     * instance; null if no such export took place. Volatile because exports run in a separate thread.
     */
    private volatile File createdExportDirectory;
    //</editor-fold>
    //
    //<editor-fold desc="Constructors">
    /**
     * Constructor. Should the recent directory path provided by the container be faulty, it is set to its default
     * value as defined by the respective constant in the SettingsContainer class.
     *
     * @param aSettingsContainer the MORTAR general settings container providing a recent directory path and other
     *                           export-related settings
     * @throws NullPointerException if the settings container is null
     */
    public Exporter(SettingsContainer aSettingsContainer) throws NullPointerException {
        Objects.requireNonNull(aSettingsContainer, "Given settings container is null.");
        this.settingsContainer = aSettingsContainer;
    }
    //</editor-fold>
    //
    //<editor-fold desc="Public static methods" defaultstate="collapsed">
    /**
     * Returns the molecules of the given list that are selected (e.g. via the checkboxes in the molecules tab), in the
     * same order. Only these molecules are exported in the molecule export.
     *
     * @param aMoleculeList list of molecules; an empty list is returned if it is null
     * @return new list of the selected molecules
     */
    public static List<MoleculeDataModel> getSelectedMolecules(List<MoleculeDataModel> aMoleculeList) {
        if (aMoleculeList == null) {
            return new ArrayList<>(0);
        }
        return aMoleculeList.stream().filter(MoleculeDataModel::isSelected).collect(Collectors.toCollection(ArrayList::new));
    }
    //</editor-fold>
    //
    //<editor-fold desc="Public methods" defaultstate="collapsed">
    /**
     * Returns the actual destination of an export: the directory created by the last export into separate files
     * (separate SD files or PDB files) of this instance, which is a new subdirectory of the chosen directory, or the
     * given chosen file or directory for all other exports.
     *
     * @param aChosenFileOrDirectory the file or directory chosen by the user for the export
     * @return the file or directory the exported data was actually written to
     */
    public File getActualExportDestination(File aChosenFileOrDirectory) {
        File tmpCreatedDirectory = this.createdExportDirectory;
        return tmpCreatedDirectory != null ? tmpCreatedDirectory : aChosenFileOrDirectory;
    }
    //
    /**
     * Opens FileChooser to enable the user to choose an export destination file.
     *
     * @param aParentStage Stage
     * @param anExportType enum ExportType specifies file type
     * @param aFragmentationName String for name of fragmentation to be used as file name proposal
     * @return the chosen file (with file extension, see {@link #chooseFileWithExtension(Stage, String, FileExtension, String)})
     * or directory or null if the user chose to cancel the export in the file chooser dialog or not to replace an
     * existing file
     */
    public File openFileChooserForExportFileOrDir(Stage aParentStage, ExportTypes anExportType, String aFragmentationName){
        Objects.requireNonNull(aParentStage, "aParentStage must not be null");
        String tmpFragmentationName = aFragmentationName.replaceAll("\\s+", "_").trim();
        return switch (anExportType) {
            case ExportTypes.FRAGMENT_CSV_FILE ->
                    this.chooseFileWithExtension(aParentStage, "CSV", FileExtension.CSV, "Fragments_" + tmpFragmentationName);
            case ExportTypes.HISTOGRAM_CSV_FILE ->
                    this.chooseFileWithExtension(aParentStage, "CSV", FileExtension.CSV, "Histogram_" + tmpFragmentationName);
            case ExportTypes.FRAGMENT_PDB_FILE, ExportTypes.FRAGMENT_MULTIPLE_SD_FILES ->
                    this.chooseDirectory(aParentStage);
            case ExportTypes.FRAGMENT_PDF_FILE ->
                    this.chooseFileWithExtension(aParentStage, "PDF", FileExtension.PDF, "Fragments_" + tmpFragmentationName);
            case ExportTypes.FRAGMENT_SINGLE_SD_FILE ->
                    this.chooseFileWithExtension(aParentStage, "SD-File", FileExtension.SDF, "Fragments_Export_" + tmpFragmentationName);
            case ExportTypes.ITEM_CSV_FILE ->
                    this.chooseFileWithExtension(aParentStage, "CSV", FileExtension.CSV, "Items_" + tmpFragmentationName);
            case ExportTypes.ITEM_PDF_FILE ->
                    this.chooseFileWithExtension(aParentStage, "PDF", FileExtension.PDF, "Items_" + tmpFragmentationName);
            case ExportTypes.MOLECULE_CSV_FILE, ExportTypes.MOLECULE_SD_FILE ->
                    this.openFileChooserForStructureExportFile(aParentStage, anExportType, "Molecules_" + tmpFragmentationName);
            default ->
                    throw new UnsupportedOperationException(String.format("Unsupported export type: %s", anExportType));
        };
    }
    //
    /**
     * Opens a FileChooser to enable the user to choose an export destination file for a structure export
     * (molecules or fragments) as CSV or SD file. The appropriate file extension is appended if the user did not
     * give it (see {@link #chooseFileWithExtension(Stage, String, FileExtension, String)}).
     *
     * @param aParentStage Stage
     * @param anExportType either {@link ExportTypes#MOLECULE_CSV_FILE} or {@link ExportTypes#MOLECULE_SD_FILE}
     * @param aFileNameProposal initial file name to suggest to the user, without the file extension
     * @return the chosen file or null if the user chose to cancel the export in the file chooser dialog or not to
     * replace an existing file
     * @throws NullPointerException if the stage or export type is null
     * @throws UnsupportedOperationException if the export type is not a structure export type
     */
    public File openFileChooserForStructureExportFile(Stage aParentStage, ExportTypes anExportType, String aFileNameProposal)
            throws NullPointerException, UnsupportedOperationException {
        Objects.requireNonNull(aParentStage, "aParentStage must not be null");
        Objects.requireNonNull(anExportType, "anExportType must not be null");
        String tmpFileName = Objects.requireNonNullElse(aFileNameProposal, Exporter.DEFAULT_STRUCTURE_EXPORT_FILE_NAME).replaceAll("\\s+", "_").trim();
        FileExtension tmpExtension;
        String tmpDescription;
        switch (anExportType) {
            case ExportTypes.MOLECULE_CSV_FILE -> {
                tmpExtension = FileExtension.CSV;
                tmpDescription = "CSV";
            }
            case ExportTypes.MOLECULE_SD_FILE -> {
                tmpExtension = FileExtension.SDF;
                tmpDescription = "SD-File";
            }
            default ->
                    throw new UnsupportedOperationException(String.format("Unsupported export type: %s", anExportType));
        }
        return this.chooseFileWithExtension(aParentStage, tmpDescription, tmpExtension, tmpFileName);
    }
    //
    /**
     * Exports the given structures (molecules or fragments) to a CSV file containing their SMILES codes, names, and
     * MORTAR IDs (columns in this order). Fragments are written with their ID as name, see
     * {@link #getNameForExport(MoleculeDataModel)}.
     * If frequencies should be exported, the molecule frequency and molecule percentage of all given fragments are
     * added as further columns (left empty for structures that are no fragments). In the names, the given separator
     * character is replaced by a placeholder character ('_').
     * <br>NOTE: MORTAR holds all structures as SMILES codes only, so no 3D or other information of the imported file
     * beyond the SMILES code and name is exported.
     * Returns a list containing SMILES of the structures that caused an error when exported.
     *
     * @param aFile the file to export to; method returns null if the file is null
     * @param aStructureList list of molecules and/or fragments to export
     * @param aSeparator the separator for the csv file
     * @param anIsFrequencyExported whether the molecule frequency and molecule percentage of fragments should be exported
     * @return List {@literal <}String {@literal >} SMILES codes of the structures that caused an error
     * @throws IOException if the given file cannot be found or an error occurs while writing to it
     */
    public List<String> exportStructuresAsCsvFile(File aFile,
                                                  List<? extends MoleculeDataModel> aStructureList,
                                                  char aSeparator,
                                                  boolean anIsFrequencyExported) throws IOException {
        return this.exportStructuresAsCsvFile(aFile, aStructureList, aSeparator, anIsFrequencyExported, true);
    }
    //
    /**
     * Exports the given structures (molecules or fragments) to a CSV file containing their SMILES codes, optionally
     * their names, and their MORTAR IDs. See {@link #exportStructuresAsCsvFile(File, List, char, boolean)} for details.
     * The name column can be omitted, e.g. if only fragments are exported whose names equal their IDs. Then, the ID is
     * written in the second column, so that it is used as name when the file is re-imported.
     *
     * @param aFile the file to export to; method returns null if the file is null
     * @param aStructureList list of molecules and/or fragments to export
     * @param aSeparator the separator for the csv file
     * @param anIsFrequencyExported whether the molecule frequency and molecule percentage of fragments should be exported
     * @param anIsNameExported whether the name column should be exported
     * @return List {@literal <}String {@literal >} SMILES codes of the structures that caused an error
     * @throws IOException if the given file cannot be found or an error occurs while writing to it
     */
    public List<String> exportStructuresAsCsvFile(File aFile,
                                                  List<? extends MoleculeDataModel> aStructureList,
                                                  char aSeparator,
                                                  boolean anIsFrequencyExported,
                                                  boolean anIsNameExported) throws IOException {
        if (aFile == null || aStructureList == null) {
            return null;
        }
        List<String> tmpFailedExportStructures = new LinkedList<>();
        //the character used to replace all occurrences of the given separator char in the exported strings
        final char tmpReplacementChar = '_';
        //note: no PrintWriter, because it would swallow IOExceptions (e.g. disk full); the lines are created inside and
        // written outside the try block, so that IOExceptions are not mistaken for problems of a single structure
        try (BufferedWriter tmpWriter = Exporter.newReplacingUtf8BufferedWriter(aFile.toPath())) {
            StringBuilder tmpCsvHeader = new StringBuilder();
            tmpCsvHeader.append(Message.get("Exporter.structures.csvHeader.smiles"));
            if (anIsNameExported) {
                tmpCsvHeader.append(aSeparator).append(Message.get("Exporter.structures.csvHeader.name"));
            }
            tmpCsvHeader.append(aSeparator).append(Message.get("Exporter.structures.csvHeader.id"));
            if (anIsFrequencyExported) {
                tmpCsvHeader.append(aSeparator).append(Message.get("Exporter.fragmentationTab.csvHeader.moleculeFrequency"))
                        .append(aSeparator).append(Message.get("Exporter.fragmentationTab.csvHeader.moleculePercentage"));
            }
            tmpWriter.write(tmpCsvHeader.toString());
            for (MoleculeDataModel tmpStructure : aStructureList) {
                if (Thread.currentThread().isInterrupted()) {
                    return null;
                }
                StringBuilder tmpStructureLine = new StringBuilder();
                try {
                    //note to developers: make sure no chars are offered as separator char options that can
                    // also occur in SMILES strings!
                    tmpStructureLine.append(String.format("%n%s", tmpStructure.getUniqueSmiles()));
                    if (anIsNameExported) {
                        tmpStructureLine.append(aSeparator).append(Exporter.getNameForExport(tmpStructure).replace(aSeparator, tmpReplacementChar));
                    }
                    tmpStructureLine.append(aSeparator).append(Objects.requireNonNullElse(tmpStructure.getId(), ""));
                    if (anIsFrequencyExported) {
                        if (tmpStructure instanceof FragmentDataModel tmpFragment) {
                            tmpStructureLine.append(String.format(Locale.ROOT, "%s%d%s%.4f",
                                    aSeparator, tmpFragment.getMoleculeFrequency(),
                                    aSeparator, tmpFragment.getMoleculePercentage()));
                        } else {
                            tmpStructureLine.append(aSeparator).append(aSeparator);
                        }
                    }
                } catch (Exception anException) {
                    Exporter.LOGGER.log(Level.SEVERE, String.format("%s molecule name: %s", anException.toString(), tmpStructure.getName()), anException);
                    tmpFailedExportStructures.add(tmpStructure.getUniqueSmiles());
                    continue;
                }
                tmpWriter.write(tmpStructureLine.toString());
            }
            return tmpFailedExportStructures;
        }
    }
    //
    /**
     * Exports the given structures (molecules or fragments) into a single MDL SD file. Since MORTAR holds all
     * structures as SMILES codes only, the atom containers are re-created from the SMILES codes and, optionally, 2D atom
     * coordinates are generated for layout purposes (otherwise, all atom coordinates are 0); no 3D information of the
     * originally imported file is retained. The structure
     * name (for fragments, their ID, see {@link #getNameForExport(MoleculeDataModel)}) is used as title of the
     * respective record and the MORTAR ID is written to the data field {@link #ID_PROPERTY_KEY}. Names that are too
     * long for the title are additionally written to the data field {@link #NAME_PROPERTY_KEY}. Further data fields of
     * imported molecules are kept, except for the MORTAR-internal name field {@link Importer#MOLECULE_NAME_PROPERTY_KEY},
     * which would only duplicate the title; fragments do not get the data fields of their parent molecules. Whether the
     * MDL V3000 format is always used depends on the alwaysMDLV3000FormatAtExportSetting of the instance's
     * settingsContainer. If a structure could not be exported in the first place, a second attempt with a kekulized
     * clone is made.
     * Returns a list containing SMILES of the structures that caused an error when exported.
     *
     * @param aFile the file to export to; method returns null if the file is null
     * @param aStructureList list of molecules and/or fragments to export
     * @param aGenerate2dAtomCoordinates whether 2D atom coordinates should be generated; if false or if the generation
     *                                   fails for a structure, all its atom coordinates are 0
     * @return List {@literal <}String {@literal >} SMILES codes of the structures that caused an error
     * @throws IOException if sth goes wrong
     */
    public List<String> exportStructuresAsSDFile(File aFile, List<? extends MoleculeDataModel> aStructureList,
                                                 boolean aGenerate2dAtomCoordinates) throws IOException {
        if (aFile == null || aStructureList == null) {
            return null;
        }
        List<String> tmpFailedExportStructures = new LinkedList<>();
        int tmpExportedStructuresCounter = 0;
        //note: no PrintWriter in between, because it would swallow IOExceptions (e.g. disk full) and the export would
        // then be reported as successful
        try (
                BufferedWriter tmpBufferedWriter = Exporter.newReplacingUtf8BufferedWriter(aFile.toPath());
                SDFWriter tmpSDFWriter = new SDFWriter(tmpBufferedWriter);
        ) {
            tmpSDFWriter.setAlwaysV3000(this.settingsContainer.getAlwaysMDLV3000FormatAtExportSetting());
            try {
                tmpSDFWriter.getSetting(MDLV2000Writer.OptWriteAromaticBondTypes).setSetting("true");
            } catch (CDKException anException) {
                Exporter.LOGGER.log(Level.WARNING, "Exporting structures with aromatic bond types not possible", anException);
            }
            for (MoleculeDataModel tmpStructure : aStructureList) {
                if (Thread.currentThread().isInterrupted()) {
                    return null;
                }
                try {
                    //cloned to not alter a possibly cached atom container of the data model
                    IAtomContainer tmpAtomContainer = tmpStructure.getAtomContainer().clone();
                    this.setNameAndID(tmpAtomContainer, tmpStructure);
                    if (aGenerate2dAtomCoordinates) {
                        try {
                            ChemUtil.generate2DCoordinates(tmpAtomContainer);
                        } catch (CDKException anException) {
                            //exported without atom coordinates (all set to 0)
                            Exporter.LOGGER.log(Level.WARNING, String.format("%s molecule name: %s", anException.toString(), tmpStructure.getName()), anException);
                        }
                    }
                    try {
                        tmpSDFWriter.write(tmpAtomContainer);
                    } catch (CDKException anException) {
                        //an I/O error is not a problem of the structure's chemistry, so retrying makes no sense
                        Exporter.rethrowIfCausedByIOException(anException);
                        //retrying with a kekulized clone - going to main catch block if sth goes wrong
                        IAtomContainer tmpKekulizedClone = tmpAtomContainer.clone();
                        Kekulization.kekulize(tmpKekulizedClone);
                        tmpSDFWriter.write(tmpKekulizedClone);
                    }
                    tmpExportedStructuresCounter++;
                } catch (CDKException | CloneNotSupportedException anException) {
                    //an I/O error (e.g. disk full) aborts the export instead of being blamed on this structure
                    Exporter.rethrowIfCausedByIOException(anException);
                    Exporter.LOGGER.log(Level.SEVERE, String.format("%s molecule name: %s", anException.toString(), tmpStructure.getName()), anException);
                    tmpFailedExportStructures.add(tmpStructure.getUniqueSmiles());
                    //continue;
                }
            }
            int tmpFinalExportedStructuresCounter = tmpExportedStructuresCounter;
            Exporter.LOGGER.log(Level.INFO, () -> String.format("Exported %d structures as single SD file " +
                            "(export of %d structures failed). File name: %s", tmpFinalExportedStructuresCounter,
                    tmpFailedExportStructures.size(), aFile.getName()));
            return tmpFailedExportStructures;
        }
    }
    //
    /**
     * Exports the fragmentation results as displayed on the Itemisation tab or
     * on the Fragments tab, depending on aTabName, to a CSV file.
     * Returns a list containing SMILES of the molecules that cause an error when exported.
     *
     * @param aFile                  the file to export to; method returns null if the file is null
     * @param aMoleculeDataModelList a list of MoleculeDataModel instances to export along with their fragments
     * @param aFragmentationName     fragmentation name to retrieve the specific set of fragments from the molecule data models
     * @param aSeparator             the separator for the csv file
     * @param aTabName               TabName to identify type of tab
     * @return List {@literal <}String {@literal >} SMILES codes of the molecules that caused an error
     * @throws IOException if the given file cannot be found or an error occurs while writing to it
     */
    public List<String> exportCsvFile(File aFile,
                                      List<? extends MoleculeDataModel> aMoleculeDataModelList,
                                      String aFragmentationName,
                                      char aSeparator,
                                      TabNames aTabName)
            throws IOException {
        if (aFile == null) {
            return null;
        }
        if (aTabName.equals(TabNames.FRAGMENTS)) {
            //can throw IOException, gets handled in setOnFailed()
            return this.createFragmentsTabCsvFile(aFile, aMoleculeDataModelList, aSeparator);
        } else if (aTabName.equals(TabNames.ITEMIZATION)) {
            //can throw IOException, gets handled in setOnFailed()
            return this.createItemizationTabCsvFile(aFile, aMoleculeDataModelList, aFragmentationName, aSeparator);
        }
        return new ArrayList<>(0);
    }
    /**
     * Exports the histogram data as a CSV file.
     *
     * @param aFile the CSV file to create
     * @param aSmilesList the full (non-abbreviated) SMILES codes of the fragments currently displayed in the histogram
     * @param aFrequencyList the displayed frequency list
     * @param aSeparator the separator for the CSV file
     * @param anIsAbsoluteFrequencyHeader true if the frequency column header for the absolute fragment frequency should
     *                                    be used, false for the header of the molecule frequency
     * @throws NullPointerException if the file, the SMILES list, or the frequency list is null
     * @throws IllegalArgumentException if the SMILES list and the frequency list differ in size
     * @throws IOException if given file cannot be found or an error occurs while writing to it
     */
    public void exportHistogramCsvFile(File aFile,
                                       List<String> aSmilesList,
                                       List<Integer> aFrequencyList,
                                       char aSeparator,
                                       boolean anIsAbsoluteFrequencyHeader)
            throws NullPointerException, IllegalArgumentException, IOException {
        Objects.requireNonNull(aFile, "aFile must not be null.");
        Objects.requireNonNull(aSmilesList, "aSmilesList must not be null.");
        Objects.requireNonNull(aFrequencyList, "aFrequencyList must not be null.");
        if (aSmilesList.size() != aFrequencyList.size()) {
            throw new IllegalArgumentException(
                    "aSmilesList and aFrequencyList must have the same size, but were "
                            + aSmilesList.size() + " and " + aFrequencyList.size() + "."
            );
        }
        this.createHistogramCsvFile(aFile, aSmilesList, aFrequencyList, aSeparator, anIsAbsoluteFrequencyHeader);
    }
    //
    /**
     * Exports depending on aTabName the fragmentation results as displayed on the Itemisation tab or on the Fragments tab as a CSV file.
     * Returns a list containing SMILES of the molecules that caused an error when exported.
     *
     * @param aFile                  the file to export to
     * @param aFragmentDataModelList a list of FragmentDataModel instances to export
     * @param aMoleculeDataModelList a list MoleculeDataModel to export items
     * @param aFragmentationName     fragmentation name to be displayed in the header of the PDF file
     * @param anImportedFileName name of the input file whose molecules were fragmented
     * @param aTabName               TabName to identify type of tab
     * @return List {@literal <}String {@literal >} SMILES codes of the molecules that caused an error
     * @throws FileNotFoundException if the given file cannot be found
     */
    public List<String> exportPdfFile(File aFile,
                                      List<FragmentDataModel> aFragmentDataModelList,
                                      ObservableList<MoleculeDataModel> aMoleculeDataModelList,
                                      String aFragmentationName,
                                      String anImportedFileName,
                                      TabNames aTabName) throws FileNotFoundException {
        if (aFile == null) {
            return null;
        }
        if (aTabName.equals(TabNames.FRAGMENTS)) {
            //throws FileNotFoundException, gets handled in setOnFailed()
            return this.createFragmentsTabPdfFile(aFile, aFragmentDataModelList, aMoleculeDataModelList.size(), aFragmentationName, anImportedFileName);
        } else if (aTabName.equals(TabNames.ITEMIZATION)) {
            //throws FileNotFoundException, gets handled in setOnFailed()
            return this.createItemizationTabPdfFile(aFile, aFragmentDataModelList.size(), aMoleculeDataModelList, aFragmentationName, anImportedFileName);
        }
        return null;
    }
    //
    /**
     * Exports depending on aFragmentationName the results as displayed on the Itemisation tab or on the Fragments tab
     * as a chemical file.
     * Returns a list containing SMILES of the molecules that caused an error when exported. The fragments are exported
     * into separate files (single export is set to false).
     *
     * @param aFile the file/directory to export to
     * @param aFragmentDataModelList list of FragmentDataModel instances
     * @param aChemFileType ChemFileTypes specifies which file type should be exported
     * @param aGenerate2dAtomCoordinates boolean value whether to generate 2D coordinates
     * @return List {@literal <}String {@literal >} SMILES codes of the molecules that caused an error
     * @throws IOException if sth goes wrong
     */
    public List<String> exportFragmentsAsChemicalFile(File aFile,
                                                      List<FragmentDataModel> aFragmentDataModelList,
                                                      ChemFileTypes aChemFileType,
                                                      boolean aGenerate2dAtomCoordinates)
            throws IOException {
        return this.exportFragmentsAsChemicalFile(aFile,
                aFragmentDataModelList,
                aChemFileType,
                aGenerate2dAtomCoordinates,
                false);
    }
    //
    /**
     * Exports in a new thread the results as displayed on the Itemisation tab or on the Fragments tab as a chemical file.
     * Returns a list containing SMILES of the molecules that caused an error when exported.
     *
     * @param aFile the file/directory to export to
     * @param aFragmentDataModelList list of FragmentDataModel instances
     * @param aChemFileType ChemFileTypes specifies which file type should be exported
     * @param aGenerate2dAtomCoordinates boolean value whether to generate 2D coordinates
     * @param anIsSingleExport true if fragments should be exported into one single file; false if separated, one file for each fragment
     * @return List {@literal <}String {@literal >} SMILES codes of the molecules that caused an error
     * @throws IOException if sth goes wrong
     */
    public List<String> exportFragmentsAsChemicalFile(File aFile,
                                                      List<FragmentDataModel> aFragmentDataModelList,
                                                      ChemFileTypes aChemFileType,
                                                      boolean aGenerate2dAtomCoordinates,
                                                      boolean anIsSingleExport) throws IOException {
        if (aFile == null) {
            return null;
        }
        List<String> tmpReturnedList;
        if (aChemFileType == ChemFileTypes.SDF && anIsSingleExport) {
            tmpReturnedList = this.createFragmentationTabSingleSDFile(aFile, aFragmentDataModelList, aGenerate2dAtomCoordinates, this.settingsContainer.getAlwaysMDLV3000FormatAtExportSetting());
        } else if (aChemFileType == ChemFileTypes.SDF) {
            tmpReturnedList = this.createFragmentationTabSeparateSDFiles(aFile, aFragmentDataModelList, aGenerate2dAtomCoordinates, this.settingsContainer.getAlwaysMDLV3000FormatAtExportSetting());
        } else if (aChemFileType == ChemFileTypes.PDB) {
            tmpReturnedList = this.createFragmentationTabPDBFiles(aFile, aFragmentDataModelList, aGenerate2dAtomCoordinates);
        } else {
            tmpReturnedList = null;
        }
        return tmpReturnedList;
    }
    //</editor-fold>
    //
    //<editor-fold desc="Private methods" defaultstate="collapsed">
    /**
     * Exports the fragmentation results as they are displayed on the itemization tab as a CSV file. In the molecule names,
     * the given separator character is replaced by a placeholder character ('_').
     *
     * @param aMoleculeDataModelList a list of MoleculeDataModel instances to export along with their fragments
     * @param aFragmentationName     fragmentation name to retrieve the specific set of fragments from the molecule data models
     * @param aSeparator             the separator for the csv file
     * @return List {@literal <}String {@literal >} SMILES codes of the molecules that caused an error
     * @throws IOException if given file cannot be found or an error occurs while writing to it
     * @author Betül Sevindik
     */
    private List<String> createItemizationTabCsvFile(File aCsvFile,
                                             List<? extends MoleculeDataModel> aMoleculeDataModelList,
                                             String aFragmentationName,
                                             char aSeparator) throws IOException {
        if (aCsvFile == null || aMoleculeDataModelList == null || aFragmentationName == null) {
            return null;
        }
        List<String> tmpFailedExportFragments = new LinkedList<>();
        //the character used to replace all occurrences of the given separator char in the exported strings
        final char tmpReplacementChar = '_';
        //note: no PrintWriter, because it would swallow IOExceptions (e.g. disk full) and the export would then be
        // reported as successful; the lines are therefore created first and written outside the try blocks below, so
        // that IOExceptions are not mistaken for problems of a single molecule
        try (BufferedWriter tmpWriter = Exporter.newReplacingUtf8BufferedWriter(aCsvFile.toPath())) {
            String tmpCsvHeader = Message.get("Exporter.itemsTab.csvHeader.moleculeName") + aSeparator +
                    Message.get("Exporter.itemsTab.csvHeader.smilesOfStructure") + aSeparator +
                    Message.get("Exporter.itemsTab.csvHeader.idOfStructure") + aSeparator +
                    Message.get("Exporter.itemsTab.csvHeader.smilesOfFragment") + aSeparator +
                    Message.get("Exporter.itemsTab.csvHeader.idOfFragment") + aSeparator +
                    Message.get("Exporter.itemsTab.csvHeader.frequencyOfFragment");
            tmpWriter.write(tmpCsvHeader);
            for (MoleculeDataModel tmpMoleculeDataModel : aMoleculeDataModelList) {
                if (Thread.currentThread().isInterrupted()) {
                    return null;
                }
                String tmpMoleculeLine;
                try {
                    tmpMoleculeLine = String.format("%n%s%s%s%s%s",
                            Exporter.toSingleLine(tmpMoleculeDataModel.getName()).replace(aSeparator, tmpReplacementChar),
                            aSeparator,
                            //note to developers: make sure no chars are offered as separator char options that can
                            // also occur in SMILES strings!
                            tmpMoleculeDataModel.getUniqueSmiles(),
                            aSeparator,
                            Objects.requireNonNullElse(tmpMoleculeDataModel.getId(), ""));
                } catch (Exception anException) {
                    Logger.getLogger(MoleculeDataModel.class.getName()).log(Level.SEVERE, String.format("%s molecule name: %s", anException.toString(), tmpMoleculeDataModel.getName()), anException);
                    tmpFailedExportFragments.add(tmpMoleculeDataModel.getUniqueSmiles());
                    continue;
                }
                tmpWriter.write(tmpMoleculeLine);
                if (!tmpMoleculeDataModel.hasMoleculeUndergoneSpecificFragmentation(aFragmentationName)) {
                    continue;
                }
                List<FragmentDataModel> tmpFragmentList = tmpMoleculeDataModel.getFragmentsOfSpecificFragmentation(aFragmentationName);
                for (FragmentDataModel tmpFragmentDataModel : tmpFragmentList) {
                    if (Thread.currentThread().isInterrupted()) {
                        return null;
                    }
                    tmpWriter.write(aSeparator);
                    String tmpFragmentEntry;
                    try {
                        tmpFragmentEntry = String.format("%s%s%s%s%s",
                                tmpFragmentDataModel.getUniqueSmiles(),
                                aSeparator,
                                Objects.requireNonNullElse(tmpFragmentDataModel.getId(), ""),
                                aSeparator,
                                tmpMoleculeDataModel.getFragmentFrequencyOfSpecificFragmentation(aFragmentationName).get(tmpFragmentDataModel.getUniqueSmiles()).toString());
                    } catch (Exception anException) {
                        Logger.getLogger(MoleculeDataModel.class.getName()).log(Level.SEVERE, String.format("%s molecule name: %s", anException.toString(), tmpFragmentDataModel.getName()), anException);
                        tmpFailedExportFragments.add(tmpFragmentDataModel.getUniqueSmiles());
                        continue;
                    }
                    tmpWriter.write(tmpFragmentEntry);
                }
            }
            return tmpFailedExportFragments;
        }
    }
    //
    /**
     * Exports the fragmentation results as they are displayed on the fragments tab as a CSV file.
     *
     * @param aList a list of FragmentDataModel instances to export
     * @param aSeparator the separator for the csv file
     * @return List {@literal <}String {@literal >} SMILES codes of the molecules that caused an error
     * @throws IOException if given file cannot be found or an error occurs while writing to it
     * @author Betül Sevindik
     */
    private List<String> createFragmentsTabCsvFile(File aCsvFile, List<? extends MoleculeDataModel> aList, char aSeparator)
            throws IOException {
        if (aCsvFile == null || aList == null) {
            return null;
        }
        List<String> tmpFailedExportFragments = new LinkedList<>();
        //note: no PrintWriter, because it would swallow IOExceptions (e.g. disk full); the lines are created inside and
        // written outside the try block, so that IOExceptions are not mistaken for problems of a single fragment
        try (BufferedWriter tmpWriter = Exporter.newReplacingUtf8BufferedWriter(aCsvFile.toPath())) {
            String tmpFragmentationCsvHeader = Message.get("Exporter.fragmentationTab.csvHeader.smiles") + aSeparator +
                    Message.get("Exporter.fragmentationTab.csvHeader.id") + aSeparator +
                    Message.get("Exporter.fragmentationTab.csvHeader.frequency") + aSeparator +
                    Message.get("Exporter.fragmentationTab.csvHeader.percentage") + aSeparator +
                    Message.get("Exporter.fragmentationTab.csvHeader.moleculeFrequency") + aSeparator +
                    Message.get("Exporter.fragmentationTab.csvHeader.moleculePercentage");
            tmpWriter.write(tmpFragmentationCsvHeader);
            for (MoleculeDataModel tmpMoleculeDataModel : aList) {
                if (Thread.currentThread().isInterrupted()) {
                    return null;
                }
                String tmpFragmentLine;
                try {
                    FragmentDataModel tmpFragmentDataModel = (FragmentDataModel) tmpMoleculeDataModel;
                    //the ID is written in the second column, so that it is used as name when the file is re-imported;
                    // Locale.ROOT ensures '.' as decimal separator, independent of the default locale
                    tmpFragmentLine = String.format(Locale.ROOT, "%n%s%s%s%s%d%s%.4f%s%d%s%.4f",
                            tmpFragmentDataModel.getUniqueSmiles(), aSeparator,
                            Objects.requireNonNullElse(tmpFragmentDataModel.getId(), ""), aSeparator,
                            tmpFragmentDataModel.getAbsoluteFrequency(), aSeparator,
                            tmpFragmentDataModel.getAbsolutePercentage(), aSeparator,
                            tmpFragmentDataModel.getMoleculeFrequency(), aSeparator,
                            tmpFragmentDataModel.getMoleculePercentage());
                } catch (Exception anException) {
                    Logger.getLogger(MoleculeDataModel.class.getName()).log(Level.SEVERE, String.format("%s molecule name: %s", anException.toString(), tmpMoleculeDataModel.getName()), anException);
                    tmpFailedExportFragments.add(tmpMoleculeDataModel.getUniqueSmiles());
                    continue;
                }
                tmpWriter.write(tmpFragmentLine);
            }
            return tmpFailedExportFragments;
        }
    }
    /**
     * Exports the histogram data as displayed in the histogram view as a CSV file.
     *
     * @param aCsvFile the CSV file to create
     * @param aSmilesList the full (non-abbreviated) SMILES codes of the fragments currently displayed in the histogram
     * @param aFrequencyList the list of displayed frequencies
     * @param aSeparator the separator for the CSV file
     * @param anIsAbsoluteFrequencyHeader true if the frequency column header for the absolute fragment frequency should
     *                                    be used, false for the header of the molecule frequency
     * @throws IOException if given file cannot be found or an error occurs while writing to it
     */
    private void createHistogramCsvFile(File aCsvFile,
                                        List<String> aSmilesList,
                                        List<Integer> aFrequencyList,
                                        char aSeparator,
                                        boolean anIsAbsoluteFrequencyHeader)
            throws IOException {
        //note: no PrintWriter, because it would swallow IOExceptions (e.g. disk full)
        try (BufferedWriter tmpWriter = Exporter.newReplacingUtf8BufferedWriter(aCsvFile.toPath())) {
            String tmpFrequencyHeader = Message.get(anIsAbsoluteFrequencyHeader ? "Exporter.fragmentationTab.csvHeader.frequency" : "Exporter.fragmentationTab.csvHeader.moleculeFrequency");
            String tmpHistogramCsvHeader = Message.get("Exporter.fragmentationTab.csvHeader.smiles") + aSeparator + tmpFrequencyHeader;
            tmpWriter.write(tmpHistogramCsvHeader);
            for (int i = 0; i < aSmilesList.size(); i++) {
                tmpWriter.write(String.format("%n%s%s%d", aSmilesList.get(i), aSeparator, aFrequencyList.get(i)));
            }
        }
    }
    //
    /**
     * Opens a buffered UTF-8 writer for the given path that, unlike a PrintWriter, propagates IOExceptions (e.g. disk
     * full) but, unlike Files.newBufferedWriter(), replaces characters that cannot be encoded (e.g. unpaired
     * surrogates in molecule names) instead of throwing. The latter would leave the undecodable characters in the
     * buffer of the BufferedWriter and make every subsequent write fail.
     *
     * @param aPath the path of the file to write to; it is created or truncated
     * @return a buffered writer for the given file
     * @throws IOException if the file cannot be opened for writing
     */
    private static BufferedWriter newReplacingUtf8BufferedWriter(Path aPath) throws IOException {
        return new BufferedWriter(new OutputStreamWriter(Files.newOutputStream(aPath), StandardCharsets.UTF_8));
    }
    //
    /**
     * Throws the IOException in the cause chain of the given exception, if there is one. CDK writers wrap
     * IOExceptions of the underlying writer (e.g. disk full) into CDKExceptions. Such an error is not specific to the
     * fragment that is currently written and the output stream may already contain a partial record, so the export
     * must be aborted instead of retrying the fragment or continuing with the next one.
     *
     * @param anException the exception to inspect
     * @throws IOException the IOException that caused the given exception, if any
     */
    private static void rethrowIfCausedByIOException(Throwable anException) throws IOException {
        Throwable tmpCause = anException.getCause();
        while (tmpCause != null && tmpCause != anException) {
            if (tmpCause instanceof IOException tmpIOException) {
                throw tmpIOException;
            }
            tmpCause = tmpCause.getCause();
        }
    }
    //
    /**
     * Exports the fragmentation results as they are displayed on the fragments tab as a PDF file. Opens a file chooser
     * dialog for the user to determine a directory and file for the exported data.
     *
     * @param aFragmentDataModelList a list of FragmentDataModel instances to export
     * @param aMoleculeDataModelListSize size of imported molecule list to display in the PDF document header
     * @param aFragmentationName fragmentation name to be displayed in the header of the PDF file
     * @param anImportedFileName name of the input file whose molecules were fragmented
     * @return List {@literal <}String {@literal >} SMILES codes of the molecules that caused an error
     * @throws FileNotFoundException if given file cannot be found
     * @throws DocumentException if something goes wrong writing the document
     * @author Betül Sevindik
     */
    private List<String> createFragmentsTabPdfFile(File aPdfFile,
                                                   List<FragmentDataModel> aFragmentDataModelList,
                                                   int aMoleculeDataModelListSize,
                                                   String aFragmentationName,
                                                   String anImportedFileName) throws FileNotFoundException, DocumentException {
        if (aPdfFile == null || aFragmentDataModelList == null || aMoleculeDataModelListSize == 0 ||
                aFragmentationName == null || anImportedFileName == null) {
            return null;
        }
        try (Document tmpPDFDocument = new Document(PageSize.A4)) {
            List<String> tmpFailedExportFragments = new LinkedList<>();
            tmpPDFDocument.setPageSize(tmpPDFDocument.getPageSize().rotate());
            PdfWriter.getInstance(tmpPDFDocument, new FileOutputStream(aPdfFile.getPath()));
            tmpPDFDocument.open();
            float[] tmpCellLength = {70f, 120f, 50f, 50f, 55f, 55f}; // relative sizes, magic numbers
            PdfPTable tmpFragmentationTable = new PdfPTable(tmpCellLength);
            PdfPCell tmpSmilesStringCell = new PdfPCell(new Paragraph(Message.get("Exporter.fragmentationTab.pdfCellHeader.smiles"), Exporter.PDF_CELL_FONT));
            PdfPCell tmpFrequencyCell = new PdfPCell(new Paragraph(Message.get("Exporter.fragmentationTab.pdfCellHeader.frequency"), Exporter.PDF_CELL_FONT));
            PdfPCell tmpPercentageCell = new PdfPCell(new Paragraph(Message.get("Exporter.fragmentationTab.pdfCellHeader.percentage"), Exporter.PDF_CELL_FONT));
            PdfPCell tmpMolFrequencyCell = new PdfPCell(new Paragraph(Message.get("Exporter.fragmentationTab.pdfCellHeader.moleculeFrequency"), Exporter.PDF_CELL_FONT));
            PdfPCell tmpMolPercentageCell = new PdfPCell(new Paragraph(Message.get("Exporter.fragmentationTab.pdfCellHeader.moleculePercentage"), Exporter.PDF_CELL_FONT));
            PdfPCell tmpFragmentCell = new PdfPCell(new Paragraph(Message.get("Exporter.fragmentationTab.pdfCellHeader.fragment"), Exporter.PDF_CELL_FONT));
            Chunk tmpHeader = new Chunk(Message.get("Exporter.fragmentationTab.pdfCellHeader.header"),
                    FontFactory.getFont(FontFactory.TIMES_ROMAN, 18, Font.UNDERLINE));
            Paragraph tmpSpace = new Paragraph(" ");
            tmpFragmentationTable.addCell(tmpSmilesStringCell);
            tmpFragmentationTable.addCell(tmpFragmentCell);
            tmpFragmentationTable.addCell(tmpFrequencyCell);
            tmpFragmentationTable.addCell(tmpPercentageCell);
            tmpFragmentationTable.addCell(tmpMolFrequencyCell);
            tmpFragmentationTable.addCell(tmpMolPercentageCell);
            DecimalFormat tmpPercentageForm = new DecimalFormat("#.##%");
            for (FragmentDataModel tmpFragmentDataModel : aFragmentDataModelList) {
                if (Thread.currentThread().isInterrupted()) {
                    return null;
                }
                int tmpAbsoluteFrequency = tmpFragmentDataModel.getAbsoluteFrequency();
                String tmpStringAbsoluteFrequency = String.format("%d", tmpAbsoluteFrequency);
                double tmpAbsolutePercentage = tmpFragmentDataModel.getAbsolutePercentage();
                int tmpMoleculeFrequency = tmpFragmentDataModel.getMoleculeFrequency();
                String tmpStringMoleculeFrequency = String.format("%d", tmpMoleculeFrequency);
                String tmpStringAbsolutePercentage = tmpPercentageForm.format(tmpAbsolutePercentage);
                double tmpMoleculePercentage = tmpFragmentDataModel.getMoleculePercentage();
                String tmpStringMoleculePercentage = tmpPercentageForm.format(tmpMoleculePercentage);
                //creates an image of the fragment
                PdfPCell tmpImageFragmentCell = new PdfPCell();
                tmpImageFragmentCell.setFixedHeight(85f);
                IAtomContainer tmpStructureOfFragment;
                try {
                    tmpStructureOfFragment = tmpFragmentDataModel.getAtomContainer();
                } catch (CDKException anException) {
                    Logger.getLogger(MoleculeDataModel.class.getName()).log(Level.SEVERE, String.format("%s molecule name: %s", anException.toString(), tmpFragmentDataModel.getName()), anException);
                    tmpFailedExportFragments.add(tmpFragmentDataModel.getUniqueSmiles());
                    continue;
                }
                //cannot be imported because com.lowagie.text.Image is already imported
                javafx.scene.image.Image tmpImageStructureOfFragment = DepictionUtil.depictImageWithDefaultWidthDefaultHeightNoFillToFitAndTransparentBackground(tmpStructureOfFragment, 4.0);
                BufferedImage tmpBufferedImageFragment = SwingFXUtils.fromFXImage(tmpImageStructureOfFragment, null);
                Image tmpImageFragment = this.convertToITextImage(tmpBufferedImageFragment);
                //inserts the data into the table
                PdfPCell tmpCellOfFrequency = new PdfPCell(new Paragraph(tmpStringAbsoluteFrequency));
                tmpCellOfFrequency.setHorizontalAlignment(Element.ALIGN_RIGHT);
                PdfPCell tmpCellOfPercentage = new PdfPCell(new Paragraph(tmpStringAbsolutePercentage));
                tmpCellOfPercentage.setHorizontalAlignment(Element.ALIGN_RIGHT);
                PdfPCell tmpCellOfMolFrequency = new PdfPCell(new Paragraph(tmpStringMoleculeFrequency));
                tmpCellOfMolFrequency.setHorizontalAlignment(Element.ALIGN_RIGHT);
                PdfPCell tmpCellOfMolPercentage = new PdfPCell(new Paragraph(tmpStringMoleculePercentage));
                tmpCellOfMolPercentage.setHorizontalAlignment(Element.ALIGN_RIGHT);
                tmpImageFragmentCell.addElement(tmpImageFragment);
                tmpFragmentationTable.addCell(tmpFragmentDataModel.getUniqueSmiles());
                tmpFragmentationTable.addCell(tmpImageFragmentCell);
                tmpFragmentationTable.addCell(tmpCellOfFrequency);
                tmpFragmentationTable.addCell(tmpCellOfPercentage);
                tmpFragmentationTable.addCell(tmpCellOfMolFrequency);
                tmpFragmentationTable.addCell(tmpCellOfMolPercentage);
            }
            tmpPDFDocument.add(tmpHeader);
            tmpPDFDocument.add(tmpSpace);
            tmpPDFDocument.add(this.createHeaderTable(aFragmentDataModelList.size(), aMoleculeDataModelListSize, aFragmentationName, anImportedFileName));
            tmpPDFDocument.add(tmpSpace);
            tmpPDFDocument.add(tmpFragmentationTable);
            return tmpFailedExportFragments;
        }
    }
    //
    /**
     * Exports the fragmentation results as they are displayed on the itemization tab as a PDF file. Opens a file chooser
     * dialog for the user to determine a directory and file for the exported data.
     *
     * @param aFragmentDataModelListSize size of list of FragmentDataModel instances to export
     * @param aMoleculeDataModelList     a list MoleculeDataModel needed for the fragmentation report at the head of the exported document
     * @param aFragmentationName         fragmentation name to retrieve the specific set of fragments from the molecule data models
     * @param anImportedFileName name of the input file whose molecules were fragmented
     * @return List {@literal <}String {@literal >} SMILES codes of the molecules that caused an error
     * @throws FileNotFoundException if given file cannot be found
     * @throws DocumentException if something goes wrong writing the document
     * @author Betül Sevindik
     */
    private List<String> createItemizationTabPdfFile(File aPdfFile,
                                             int aFragmentDataModelListSize,
                                             ObservableList<MoleculeDataModel> aMoleculeDataModelList,
                                             String aFragmentationName,
                                             String anImportedFileName) throws FileNotFoundException, DocumentException {
        if (aPdfFile == null || aFragmentDataModelListSize == 0 ||
                aMoleculeDataModelList == null || aMoleculeDataModelList.isEmpty() ||
                aFragmentationName == null || aFragmentationName.isEmpty() ||
                anImportedFileName == null || anImportedFileName.isEmpty()) {
            return null;
        }
        try (Document tmpPDFDocument = new Document(PageSize.A4)) {
            List<String> tmpFailedExportFragments = new LinkedList<>();
            PdfWriter.getInstance(tmpPDFDocument, new FileOutputStream(aPdfFile.getPath()));
            tmpPDFDocument.open();
            // creates the pdf table
            Chunk tmpItemizationTabHeader = new Chunk(Message.get("Exporter.itemsTab.pdfCellHeader.header"),
                    FontFactory.getFont(FontFactory.TIMES_ROMAN, 18, Font.UNDERLINE));
            Paragraph tmpSpace = new Paragraph(" ");
            tmpPDFDocument.add(tmpItemizationTabHeader);
            tmpPDFDocument.add(tmpSpace);
            tmpPDFDocument.add(this.createHeaderTable(aFragmentDataModelListSize, aMoleculeDataModelList.size(), aFragmentationName, anImportedFileName));
            tmpPDFDocument.add(tmpSpace);
            for (MoleculeDataModel tmpMoleculeDataModel : aMoleculeDataModelList) {
                if (Thread.currentThread().isInterrupted()) {
                    return null;
                }
                PdfPTable tmpTable = new PdfPTable(2);
                PdfPTable tmpFragmentTable = new PdfPTable(1);
                tmpTable.setWidths(new int[]{40, 80});
                PdfPCell tmpNameCell = new PdfPCell(new Paragraph(Message.get("Exporter.itemsTab.pdfCellHeader.name"), Exporter.PDF_CELL_FONT));
                tmpNameCell.setFixedHeight(55f);
                PdfPCell tmpStructureCell = new PdfPCell(new Paragraph(Message.get("Exporter.itemsTab.pdfCellHeader.structure"), Exporter.PDF_CELL_FONT));
                tmpStructureCell.setFixedHeight(120f);
                tmpTable.addCell(tmpNameCell);
                String tmpName = tmpMoleculeDataModel.getName();
                tmpTable.addCell(tmpName);
                tmpTable.addCell(tmpStructureCell);
                // Image of molecule
                IAtomContainer tmpMoleculeStructure;
                try {
                    tmpMoleculeStructure = tmpMoleculeDataModel.getAtomContainer();
                } catch (CDKException anException) {
                    Logger.getLogger(MoleculeDataModel.class.getName()).log(Level.SEVERE, String.format("%s molecule name: %s", anException.toString(), tmpMoleculeDataModel.getName()), anException);
                    tmpFailedExportFragments.add(tmpMoleculeDataModel.getUniqueSmiles());
                    continue;
                }
                PdfPCell tmpMoleculeStructureCell = new PdfPCell();
                tmpMoleculeStructureCell.setFixedHeight(120f);
                //cannot be imported because com.lowagie.text.Image is already imported
                javafx.scene.image.Image tmpMoleculeImage = DepictionUtil.depictImageWithDefaultWidthDefaultHeightNoFillToFitAndTransparentBackground(tmpMoleculeStructure, 3.0);
                BufferedImage tmpBufferedImageOfMolecule = SwingFXUtils.fromFXImage(tmpMoleculeImage, null);
                Image tmpMolecule = this.convertToITextImage(tmpBufferedImageOfMolecule);
                tmpMoleculeStructureCell.addElement(tmpMolecule);
                tmpTable.addCell(tmpMoleculeStructureCell);
                PdfPCell tmpCellOfFragment = new PdfPCell(new Paragraph(Message.get("Exporter.itemsTab.pdfCellHeader.fragments"), Exporter.PDF_CELL_FONT));
                tmpCellOfFragment.setHorizontalAlignment(Element.ALIGN_CENTER);
                tmpFragmentTable.addCell(tmpCellOfFragment);
                tmpPDFDocument.add(tmpTable);
                tmpPDFDocument.add(tmpFragmentTable);
                if (!tmpMoleculeDataModel.hasMoleculeUndergoneSpecificFragmentation(aFragmentationName)) {
                    continue;
                }
                List<FragmentDataModel> tmpFragmentList = tmpMoleculeDataModel.getFragmentsOfSpecificFragmentation(aFragmentationName);
                int tmpFragmentsPerLine = 3; //magic number
                PdfPTable tmpFragmentationTable2 = new PdfPTable(tmpFragmentsPerLine);
                for (int tmpFragmentNumber = 0; tmpFragmentNumber < tmpFragmentList.size(); ) {
                    if (Thread.currentThread().isInterrupted()) {
                        return null;
                    }
                    ArrayList<PdfPCell> tmpCell = new ArrayList<>(3);
                    int tmpImagesNumbers = 0;
                    for (; tmpImagesNumbers < tmpFragmentsPerLine; tmpImagesNumbers++) {
                        if (Thread.currentThread().isInterrupted()) {
                            return null;
                        }
                        if (tmpFragmentNumber >= tmpFragmentList.size()) {
                            break;
                        }
                        FragmentDataModel tmpFragmentDatModel = tmpFragmentList.get(tmpFragmentNumber);
                        IAtomContainer tmpFragmentStructure;
                        try {
                            tmpFragmentStructure = tmpFragmentDatModel.getAtomContainer();
                        } catch (CDKException anException) {
                            Logger.getLogger(MoleculeDataModel.class.getName()).log(Level.SEVERE, String.format("%s molecule name: %s", anException.toString(), tmpMoleculeDataModel.getName()), anException);
                            tmpFailedExportFragments.add(tmpFragmentDatModel.getUniqueSmiles());
                            continue;
                        }
                        if (!tmpMoleculeDataModel.hasMoleculeUndergoneSpecificFragmentation(aFragmentationName)) {
                            continue;
                        }
                        String tmpFrequency = tmpMoleculeDataModel.getFragmentFrequencyOfSpecificFragmentation(aFragmentationName).get(tmpFragmentDatModel.getUniqueSmiles()).toString();
                        javafx.scene.image.Image tmpFragmentImage = DepictionUtil.depictImageWithTextNoFillToFitAndTransparentBackground(
                                tmpFragmentStructure,
                                3.0,
                                BasicDefinitions.DEFAULT_IMAGE_WIDTH_DEFAULT,
                                BasicDefinitions.DEFAULT_IMAGE_HEIGHT_DEFAULT,
                                tmpFrequency);
                        BufferedImage tmpBufferedImageOfFragment = SwingFXUtils.fromFXImage(tmpFragmentImage, null);
                        Image tmpFragment = this.convertToITextImage(tmpBufferedImageOfFragment);
                        PdfPCell cell = new PdfPCell();
                        cell.addElement(tmpFragment);
                        tmpCell.add(cell);
                        tmpFragmentNumber++;
                    }
                    for (int tmpCellIterator = 0; tmpCellIterator < tmpFragmentsPerLine; tmpCellIterator++) {
                        if(Thread.currentThread().isInterrupted()){
                            return null;
                        }
                        if (tmpCellIterator < tmpImagesNumbers) {
                            tmpFragmentationTable2.addCell(tmpCell.get(tmpCellIterator));
                        } else {
                            tmpFragmentationTable2.addCell(new Paragraph(""));
                        }
                    }
                }
                tmpPDFDocument.add(tmpFragmentationTable2);
                tmpPDFDocument.newPage();
            }
            return tmpFailedExportFragments;
        }
    }
    //
    /**
     * Exports the chemical data of the given fragments as a single MDL SD file to the chosen
     * destination. Whether the fragments are written using the MDL V3000 format instead of the MDL V2000 format depends
     * on the current status of the alwaysMDLV3000FormatAtExportSetting of the instance's settingsContainer or whether a
     * fragment exceeds an atom count of 999 atoms. The option for writing aromatic bond types is enabled. If a fragment
     * could not be exported in the first place, a second attempt with a kekulized clone of the fragment's atom container
     * is made.
     * In case no 3D information are being held in a fragment atom container, the specific fragments are exported
     * using 2D information equally setting each z coordinate to 0. If no 2D information are available, it can be
     * chosen to either generate (pseudo-) 2D atom coordinates (originally intended for layout
     * purposes) or to export without specifying the atom coordinates (x, y, z = 0) via the last parameter.
     *
     * @param aFile                  File to save fragments
     * @param aFragmentDataModelList list of FragmentDataModel instances
     * @param generate2DCoordinates  boolean value whether to generate 2D coordinates
     * @param alwaysMDLV3000 whether to generate v3000 MOL/SD files as default
     * @return List {@literal <}String {@literal >} SMILES codes of the molecules that caused an error
     * @throws IOException if sth goes wrong
     * @author Samuel Behr
     */
    private List<String> createFragmentationTabSingleSDFile(File aFile,
                                                            List<FragmentDataModel> aFragmentDataModelList,
                                                            boolean generate2DCoordinates,
                                                            boolean alwaysMDLV3000) throws IOException {
        if (aFile == null || aFragmentDataModelList == null) {
            return null;
        }
        List<String> tmpFailedExportFragments = new LinkedList<>();
        int tmpExportedFragmentsCounter = 0;
        int tmpFailedFragmentExportCounter = 0;
        //note: no PrintWriter in between, because it would swallow IOExceptions (e.g. disk full) and the export would
        // then be reported as successful
        try (
                BufferedWriter tmpBufferedWriter = Exporter.newReplacingUtf8BufferedWriter(aFile.toPath());
                SDFWriter tmpSDFWriter = new SDFWriter(tmpBufferedWriter);
        ) {
            //specifying format of export
            //setting whether to always use MDL V3000 format
            tmpSDFWriter.setAlwaysV3000(alwaysMDLV3000);
            //accessing the WriteAromaticBondType setting
            try {
                tmpSDFWriter.getSetting(MDLV2000Writer.OptWriteAromaticBondTypes).setSetting("true");
            } catch (CDKException anException) {
                Exporter.LOGGER.log(Level.WARNING, "Exporting fragments with aromatic bond types not possible", anException);
            }
            //iterating through the fragments held by the list of fragments
            for (MoleculeDataModel tmpFragmentDataModel : aFragmentDataModelList) {
                if (Thread.currentThread().isInterrupted()) {
                    return null;
                }
                IAtomContainer tmpFragment;
                try {
                    //cloned to not alter a possibly cached atom container of the data model
                    tmpFragment = tmpFragmentDataModel.getAtomContainer().clone();
                    this.setNameAndID(tmpFragment, tmpFragmentDataModel);
                    IAtomContainer tmpFragmentClone = null;
                    boolean tmpPoint3dAvailable = ChemUtil.has3DCoordinates(tmpFragmentDataModel);
                    boolean tmpPoint2dAvailable = ChemUtil.has2DCoordinates(tmpFragmentDataModel);
                    if (!tmpPoint3dAvailable) {
                        tmpFragmentClone = this.handleFragmentWithNo3dInformationAvailable(tmpFragment,
                                tmpPoint2dAvailable, generate2DCoordinates);
                    } //else: given 3D info is used
                    //writing to file
                    try {
                        if (tmpPoint3dAvailable) {
                            tmpSDFWriter.write(tmpFragment);
                        } else {
                            tmpSDFWriter.write(tmpFragmentClone);
                        }
                        tmpExportedFragmentsCounter++;
                    } catch (CDKException anException) {
                        //an I/O error is not a problem of the fragment's chemistry, so retrying makes no sense
                        Exporter.rethrowIfCausedByIOException(anException);
                        //retrying with a kekulized clone of the fragment - going to main catch block if sth goes wrong
                        if (tmpPoint3dAvailable) {
                            tmpFragmentClone = tmpFragment.clone();
                        }
                        Kekulization.kekulize(tmpFragmentClone);
                        tmpSDFWriter.write(tmpFragmentClone);
                        tmpExportedFragmentsCounter++;
                    }
                } catch (CDKException | CloneNotSupportedException anException) {
                    //an I/O error (e.g. disk full) aborts the export instead of being blamed on this fragment
                    Exporter.rethrowIfCausedByIOException(anException);
                    Exporter.LOGGER.log(Level.SEVERE, String.format("%s molecule name: %s", anException.toString(), tmpFragmentDataModel.getName()), anException);
                    tmpFailedExportFragments.add(tmpFragmentDataModel.getUniqueSmiles());
                    tmpFailedFragmentExportCounter++;
                    //continue;
                }
            }
            int finalTmpExportedFragmentsCounter = tmpExportedFragmentsCounter;
            int finalTmpFailedFragmentExportCounter = tmpFailedFragmentExportCounter;
            Exporter.LOGGER.log(Level.INFO, () -> String.format("Exported %d fragments as single SD file " +
                            "(export of %d fragments failed). File name: %s", finalTmpExportedFragmentsCounter,
                    finalTmpFailedFragmentExportCounter, aFile.getName()));
            return tmpFailedExportFragments;
        }
    }
    //
    /**
     * Exports the chemical data of the given fragments as separate MDL SD files to an
     * empty folder generated at the chosen path. The ID of each fragment is used as name for each respective file (the
     * molecular formula if the fragment has no ID, see {@link #getFileNameForFragment(MoleculeDataModel, IAtomContainer)}).
     * Whether the fragments are written using the MDL V3000 format instead of the MDL V2000 format
     * depends on the current status of the alwaysMDLV3000FormatAtExportSetting of the instance's settingsContainer or
     * whether a fragment exceeds an atom count of 999 atoms. The option for writing aromatic bond types is enabled. If
     * a fragment could not be exported in the first place, a second attempt with a kekulized clone of the fragment's atom
     * container is made.
     * In case no 3D information are being held in a fragment atom container, the specific fragments are exported
     * using 2D information equally setting each z coordinate to 0. If no 2D information are available, it can be
     * chosen to either generate (pseudo-) 2D atom coordinates (originally intended for layout
     * purposes) or to export without specifying the atom coordinates (x, y, z = 0) via the last parameter.
     *
     * @param aDirectory             directory to save fragments
     * @param aFragmentDataModelList list of FragmentDataModel instances
     * @param generate2DCoordinates  boolean value whether to generate 2D coordinates
     * @param isAlwaysV3000MOLfile whether to use v3000 MOL files as default
     * @return List {@literal <}String {@literal >} SMILES codes of the molecules that caused an error
     * @throws IOException if sth goes wrong
     * @author Samuel Behr
     */
    private List<String> createFragmentationTabSeparateSDFiles(File aDirectory,
                                                               List<FragmentDataModel> aFragmentDataModelList,
                                                               boolean generate2DCoordinates,
                                                               boolean isAlwaysV3000MOLfile) throws IOException {
        if (aDirectory == null || !aDirectory.isDirectory() || aFragmentDataModelList == null) {
            return null;
        }
        List<String> tmpFailedExportFragments = new LinkedList<>();
        String tmpSDFFilesDirectoryPathName = aDirectory
                + File.separator
                + Exporter.FRAGMENTS_EXPORT_DIRECTORY_NAME + "_" + FileUtil.getTimeStampFileNameExtension();
        // this is not how this FileUtil method should be used, but I'll allow it
        String tmpFinalSDFilesDirectoryPathName = FileUtil.getNonExistingFilePath(tmpSDFFilesDirectoryPathName, File.separator);
        File tmpSDFilesDirectory = Files.createDirectory(Paths.get(tmpFinalSDFilesDirectoryPathName)).toFile();
        this.createdExportDirectory = tmpSDFilesDirectory;
        int tmpExportedFragmentsCounter = 0;
        int tmpFailedFragmentExportCounter = 0;
        //iterating through the fragments held by the list of fragments
        for (MoleculeDataModel tmpFragmentDataModel : aFragmentDataModelList) {
            if (Thread.currentThread().isInterrupted()) {
                return null;
            }
            IAtomContainer tmpFragment;
            try {
                //cloned to not alter a possibly cached atom container of the data model
                tmpFragment = tmpFragmentDataModel.getAtomContainer().clone();
                this.setNameAndID(tmpFragment, tmpFragmentDataModel);
                IAtomContainer tmpFragmentClone = null;
                boolean tmpPoint3dAvailable = ChemUtil.has3DCoordinates(tmpFragmentDataModel);
                boolean tmpPoint2dAvailable = ChemUtil.has2DCoordinates(tmpFragmentDataModel);
                //checking whether 3D information are available
                if (!tmpPoint3dAvailable) {
                    tmpFragmentClone = this.handleFragmentWithNo3dInformationAvailable(tmpFragment,
                            tmpPoint2dAvailable, generate2DCoordinates);
                } //else: given 3D info is used
                //generating file
                String tmpSDFilePathName = FileUtil.getNonExistingFilePath(tmpSDFilesDirectory
                        + File.separator + this.getFileNameForFragment(tmpFragmentDataModel, tmpFragment), ".sdf");
                File tmpSDFile = new File(tmpSDFilePathName);
                //writing to file; no PrintWriter in between, because it would swallow IOExceptions (e.g. disk full)
                try (
                        BufferedWriter tmpBufferedWriter = Exporter.newReplacingUtf8BufferedWriter(tmpSDFile.toPath());
                        SDFWriter tmpSDFWriter = new SDFWriter(tmpBufferedWriter);
                ) {
                    //specifying format of export
                    //setting whether to always use MDL V3000 format
                    tmpSDFWriter.setAlwaysV3000(isAlwaysV3000MOLfile);
                    //accessing the WriteAromaticBondType setting
                    try {
                        tmpSDFWriter.getSetting(MDLV2000Writer.OptWriteAromaticBondTypes).setSetting("true");
                    } catch (CDKException anException) {
                        Exporter.LOGGER.log(Level.WARNING, "Exporting fragments with aromatic bond types not possible", anException);
                    }
                    try {
                        if (tmpPoint3dAvailable) {
                            tmpSDFWriter.write(tmpFragment);
                        } else {
                            tmpSDFWriter.write(tmpFragmentClone);
                        }
                        tmpExportedFragmentsCounter++;
                    } catch (CDKException anException) {
                        //an I/O error is not a problem of the fragment's chemistry, so retrying makes no sense
                        Exporter.rethrowIfCausedByIOException(anException);
                        //retrying with a kekulized clone of the fragment - going to main catch block if sth goes wrong
                        if (tmpPoint3dAvailable) {
                            tmpFragmentClone = tmpFragment.clone();
                        }
                        Kekulization.kekulize(tmpFragmentClone);
                        tmpSDFWriter.write(tmpFragmentClone);
                        tmpExportedFragmentsCounter++;
                    }
                }
            } catch (CDKException | CloneNotSupportedException anException) {
                //an I/O error (e.g. disk full) aborts the export instead of being blamed on this fragment
                Exporter.rethrowIfCausedByIOException(anException);
                Exporter.LOGGER.log(Level.SEVERE, String.format("%s molecule name: %s", anException.toString(), tmpFragmentDataModel.getName()), anException);
                tmpFailedExportFragments.add(tmpFragmentDataModel.getUniqueSmiles());
                tmpFailedFragmentExportCounter++;
                //continue;
            }
        }
        int finalTmpExportedFragmentsCounter = tmpExportedFragmentsCounter;
        int finalTmpFailedFragmentExportCounter = tmpFailedFragmentExportCounter;
        Exporter.LOGGER.log(Level.INFO, () -> String.format("Exported %d fragments as separate SD files " +
                        "(export of %d fragments failed). Folder name: %s", finalTmpExportedFragmentsCounter,
                finalTmpFailedFragmentExportCounter, tmpSDFilesDirectory.getName()));
        return tmpFailedExportFragments;
    }
    //
    /**
     * Opens a directory chooser and exports the chemical data of the given fragments as PDB files to an empty folder
     * generated at the chosen path. The ID of each fragment is used as name for the associated file (the molecular
     * formula if the fragment has no ID, see {@link #getFileNameForFragment(MoleculeDataModel, IAtomContainer)}). In
     * case no 3D information are being held in a fragment atom container, the respective PDB files are created using 2D
     * information equally setting each z coordinate to 0. If no 2D information are available, it can be chosen to
     * either generate (pseudo-) 2D atom coordinates (originally intended for layout
     * purposes) or to export without specifying the atom coordinates (x, y, z = 0) via the last parameter.
     *
     * @param aDirectory             directory to save fragments
     * @param aFragmentDataModelList list of FragmentDataModel instances
     * @param generate2DCoordinates  boolean value whether to generate 2D coordinates
     * @return List {@literal <}String {@literal >} SMILES codes of the molecules that caused an error
     * @throws IOException if sth goes wrong
     * @author Samuel Behr
     */
    private List<String> createFragmentationTabPDBFiles(File aDirectory,
                                                        List<FragmentDataModel> aFragmentDataModelList,
                                                        boolean generate2DCoordinates) throws IOException {
        if (aDirectory == null || !aDirectory.isDirectory() || aFragmentDataModelList == null) {
            return null;
        }
        List<String> tmpFailedExportFragments = new LinkedList<>();
        String tmpPDBFilesDirectoryPathName = aDirectory
                + File.separator
                + Exporter.FRAGMENTS_EXPORT_DIRECTORY_NAME + "_" + FileUtil.getTimeStampFileNameExtension();
        // this is not how this FileUtil method should be used, but I'll allow it
        String tmpFinalPDBFilesDirectoryPathName = FileUtil.getNonExistingFilePath(tmpPDBFilesDirectoryPathName, File.separator);
        File tmpPDBFilesDirectory = Files.createDirectory(Paths.get(tmpFinalPDBFilesDirectoryPathName)).toFile();
        this.createdExportDirectory = tmpPDBFilesDirectory;
        int tmpExportedFragmentsCounter = 0;
        int tmpFailedFragmentExportCounter = 0;
        //iterating through the fragments held by the list of fragments
        for (MoleculeDataModel tmpFragmentDataModel : aFragmentDataModelList) {
            if (Thread.currentThread().isInterrupted()) {
                return null;
            }
            IAtomContainer tmpFragment;
            try {
                //cloned to not alter a possibly cached atom container of the data model
                tmpFragment = tmpFragmentDataModel.getAtomContainer().clone();
                this.setNameAndID(tmpFragment, tmpFragmentDataModel);
                IAtomContainer tmpFragmentClone = null;
                boolean tmpPoint3dAvailable = ChemUtil.has3DCoordinates(tmpFragmentDataModel);
                boolean tmpPoint2dAvailable = ChemUtil.has2DCoordinates(tmpFragmentDataModel);
                //checking whether 3D information are available
                if (!tmpPoint3dAvailable) {
                    tmpFragmentClone = this.handleFragmentWithNo3dInformationAvailable(tmpFragment,
                            tmpPoint2dAvailable, generate2DCoordinates);
                } //else: given 3D info is used
                //generating file
                String tmpPDBFilePathName = FileUtil.getNonExistingFilePath(tmpPDBFilesDirectory
                        + File.separator + this.getFileNameForFragment(tmpFragmentDataModel, tmpFragment), ".pdb");
                File tmpPDBFile = new File(tmpPDBFilePathName);
                //writing to file
                try (
                        PDBWriter tmpPDBWriter = new PDBWriter(new FileOutputStream(tmpPDBFile));
                ) {
                    try {
                        if (tmpPoint3dAvailable) {
                            tmpPDBWriter.writeMolecule(tmpFragment);
                        } else {
                            tmpPDBWriter.writeMolecule(tmpFragmentClone);
                        }
                        tmpExportedFragmentsCounter++;
                    } catch (CDKException anException) {
                        //an I/O error is not a problem of the fragment's chemistry, so retrying makes no sense
                        Exporter.rethrowIfCausedByIOException(anException);
                        //retrying with a kekulized clone of the fragment - going to main catch block if sth goes wrong
                        if (tmpPoint3dAvailable) {
                            tmpFragmentClone = tmpFragment.clone();
                        }
                        Kekulization.kekulize(tmpFragmentClone);
                        tmpPDBWriter.write(tmpFragmentClone);
                        tmpExportedFragmentsCounter++;
                    }
                }
            } catch (CDKException | CloneNotSupportedException anException) {
                //an I/O error (e.g. disk full) aborts the export instead of being blamed on this fragment
                Exporter.rethrowIfCausedByIOException(anException);
                Exporter.LOGGER.log(Level.SEVERE, String.format("%s molecule name: %s", anException.toString(), tmpFragmentDataModel.getName()), anException);
                tmpFailedExportFragments.add(tmpFragmentDataModel.getUniqueSmiles());
                tmpFailedFragmentExportCounter++;
                //continue;
            }
        }
        int finalTmpFailedFragmentExportCounter = tmpFailedFragmentExportCounter;
        int finalTmpExportedFragmentsCounter = tmpExportedFragmentsCounter;
        Exporter.LOGGER.log(Level.INFO, () -> String.format("Exported %d fragments as PDB files " +
                        "(export of %d fragments failed). Folder name: %s", finalTmpExportedFragmentsCounter,
                finalTmpFailedFragmentExportCounter, tmpPDBFilesDirectory.getName()));
        return tmpFailedExportFragments;
    }
    //
    /**
     * Returns the file name (without extension) for the export of a fragment into a separate file: the ID of the
     * fragment, which only contains characters that are valid in file names on all platforms, or its molecular formula
     * if it has no ID.
     *
     * @param aFragmentDataModel data model of the fragment
     * @param aFragment atom container of the fragment, used to generate the molecular formula if needed
     * @return file name without extension
     */
    private String getFileNameForFragment(MoleculeDataModel aFragmentDataModel, IAtomContainer aFragment) {
        String tmpID = aFragmentDataModel.getId();
        return (tmpID == null || tmpID.isBlank()) ? ChemUtil.generateMolecularFormula(aFragment) : tmpID;
    }
    //
    /**
     * Returns the name under which the given structure is exported: for fragments their ID, since a fragmenter may
     * give a fragment the name of its parent molecule (e.g. the Sugar Removal Utility), which would then become the
     * name of the fragment when the exported file is re-imported; for molecules and fragments without ID their name.
     * Line breaks in names are replaced, see {@link #toSingleLine(String)}.
     *
     * @param aStructure molecule or fragment to export
     * @return name to export
     */
    private static String getNameForExport(MoleculeDataModel aStructure) {
        String tmpID = aStructure.getId();
        if (aStructure instanceof FragmentDataModel && tmpID != null && !tmpID.isBlank()) {
            return tmpID;
        }
        return Exporter.toSingleLine(aStructure.getName());
    }
    //
    /**
     * Replaces all line breaks in the given name by a space. Names can contain line breaks, e.g. if they were imported
     * from a data field with multiple lines. In the exported files, they would corrupt the header of an SD file record
     * or split the row of a CSV file.
     *
     * @param aName name of a structure
     * @return name without line breaks
     */
    static String toSingleLine(String aName) {
        return aName.replaceAll("\\R+", " ").strip();
    }
    //
    /**
     * Sets the name of the given data model (for fragments, their ID, see {@link #getNameForExport(MoleculeDataModel)})
     * as title of the given atom container and its MORTAR ID, if available, as property under the key
     * {@link #ID_PROPERTY_KEY}, so that both are written to exported chemical files. A name that is too long for the
     * title line is additionally set as property under the key {@link #NAME_PROPERTY_KEY}. The MORTAR-internal name field
     * {@link Importer#MOLECULE_NAME_PROPERTY_KEY} is removed, since it would only duplicate the title.
     * <br>Fragments can have the properties of one of their parent molecules (e.g. its CAS number) because some
     * fragmenters build them from the parent molecule. These do not apply to the fragment, so all properties of
     * fragments are removed, except for their category assigned by the fragmenter
     * ({@link IMoleculeFragmenter#FRAGMENT_CATEGORY_PROPERTY_KEY}).
     * <br>NOTE: The given atom container is changed, so it must be a copy and not a possibly cached atom container
     * of the data model.
     *
     * @param anAtomContainer copy of the atom container to be exported
     * @param aDataModel data model the atom container was created from
     */
    private void setNameAndID(IAtomContainer anAtomContainer, MoleculeDataModel aDataModel) {
        if (aDataModel instanceof FragmentDataModel) {
            Object tmpFragmentCategory = anAtomContainer.getProperty(IMoleculeFragmenter.FRAGMENT_CATEGORY_PROPERTY_KEY);
            anAtomContainer.setProperties(new HashMap<>());
            if (tmpFragmentCategory != null) {
                anAtomContainer.setProperty(IMoleculeFragmenter.FRAGMENT_CATEGORY_PROPERTY_KEY, tmpFragmentCategory);
            }
        }
        String tmpName = Exporter.getNameForExport(aDataModel);
        anAtomContainer.setTitle(tmpName);
        if (tmpName.length() > Exporter.MOLFILE_TITLE_MAX_LENGTH) {
            anAtomContainer.setProperty(Exporter.NAME_PROPERTY_KEY, tmpName);
        } else {
            //may be present if the molecule was imported from a file exported by MORTAR
            anAtomContainer.removeProperty(Exporter.NAME_PROPERTY_KEY);
        }
        if (aDataModel.getId() != null) {
            anAtomContainer.setProperty(Exporter.ID_PROPERTY_KEY, aDataModel.getId());
        }
        anAtomContainer.removeProperty(Importer.MOLECULE_NAME_PROPERTY_KEY);
    }
    //
    /**
     * Converts a buffered image into a com.lowagie.text.Image (necessary for pdf export with iText) and returns it.
     *
     * @param aBufferedImage buffered image to be converted
     * @return com.lowagie.text.Image
     */
    private Image convertToITextImage(BufferedImage aBufferedImage) {
        try {
            ByteArrayOutputStream tmpByteArrayOS = new ByteArrayOutputStream();
            ImageIO.write(aBufferedImage, "png", tmpByteArrayOS);
            byte[] bytes = tmpByteArrayOS.toByteArray();
            return Image.getInstance(bytes);
        } catch (IOException anException) {
            Exporter.LOGGER.log(Level.SEVERE, anException.toString(), anException);
            return null;
        }
    }
    //
    /**
     * Creates a header with general information for the PDf files.
     *
     * @param aFragmentDataModelListSize size of list of fragments
     * @param aMoleculeDataModelListSize size of list of molecules
     * @param aFragmentationName name of the fragmentation task to display in the header
     * @param anImportedFileName name of the input file whose molecules were fragmented
     * @return fragmentation report table for a PDF file header
     * @author Betül Sevindik
     */
    private PdfPTable createHeaderTable(
            int aFragmentDataModelListSize,
            int aMoleculeDataModelListSize,
            String aFragmentationName,
            String anImportedFileName) {
        //creates the header
        float[] tmpCellLengthIntro = {60f, 60f}; // relative sizes
        PdfPTable tmpTableIntro = new PdfPTable(tmpCellLengthIntro);
        PdfPCell tmpIntroCell1 = new PdfPCell(new Paragraph(Message.get("Exporter.pdfHeader.fragmentationName"), Exporter.PDF_CELL_FONT));
        PdfPCell tmpIntroCell2 = new PdfPCell(new Paragraph(aFragmentationName));
        PdfPCell tmpIntroCell3 = new PdfPCell(new Paragraph(Message.get("Exporter.pdfHeader.numberOfMolecules"), Exporter.PDF_CELL_FONT));
        PdfPCell tmpIntroCell4 = new PdfPCell(new Paragraph(String.valueOf(aMoleculeDataModelListSize)));
        PdfPCell tmpIntroCell5 = new PdfPCell(new Paragraph(Message.get("Exporter.pdfHeader.numberOfFragments"), Exporter.PDF_CELL_FONT));
        PdfPCell tmpIntroCell6 = new PdfPCell(new Paragraph(String.valueOf(aFragmentDataModelListSize)));
        PdfPCell tmpIntroCell7 = new PdfPCell(new Paragraph(Message.get("Exporter.pdfHeader.fileName"), Exporter.PDF_CELL_FONT));
        PdfPCell tmpIntroCell8 = new PdfPCell(new Paragraph(anImportedFileName));
        PdfPCell tmpIntroCell9 = new PdfPCell(new Paragraph(Message.get("Exporter.pdfHeader.timeStamp"), Exporter.PDF_CELL_FONT));
        PdfPCell tmpIntroCell10 = new PdfPCell(new Paragraph(MiscUtil.getTimestampInStandardFormat()));
        tmpTableIntro.addCell(tmpIntroCell1);
        tmpTableIntro.addCell(tmpIntroCell2);
        tmpTableIntro.addCell(tmpIntroCell3);
        tmpTableIntro.addCell(tmpIntroCell4);
        tmpTableIntro.addCell(tmpIntroCell5);
        tmpTableIntro.addCell(tmpIntroCell6);
        tmpTableIntro.addCell(tmpIntroCell7);
        tmpTableIntro.addCell(tmpIntroCell8);
        tmpTableIntro.addCell(tmpIntroCell9);
        tmpTableIntro.addCell(tmpIntroCell10);
        return tmpTableIntro;
    }
    //
    /**
     * Opens a FileChooser to be able to save a file. Returns null if the user cancelled the dialog.
     *
     * @param aParentStage Stage where the FileChooser should be shown
     * @param aDescription file type description to be used in the dialog (not the file extension), e.g. "CSV"
     * @param anExtension  file extension for extension filter of the file chooser dialog, e.g. ".csv"
     * @param aFileName    initial file name to suggest to the user in the dialog, without(!)
     *                     the file extension already appended, e.g. "Fragments_Export"; illegal OS file name
     *                     characters will be replaced and a nr. appended if the file already exists
     * @return the selected file or null if no file has been selected
     * @throws NullPointerException if the given stage is null
     * @author Betül Sevindik, Jonas Schaub
     */
    private File chooseFile(Stage aParentStage, String aDescription, String anExtension, String aFileName) throws NullPointerException {
        Objects.requireNonNull(aParentStage, "aParentStage (instance of Stage) is null");
        FileChooser tmpFileChooser = new FileChooser();
        tmpFileChooser.setTitle((Message.get("Exporter.fileChooser.title")));
        FileChooser.ExtensionFilter tmpExtensionFilter = new FileChooser.ExtensionFilter(aDescription, "*" + anExtension);
        tmpFileChooser.getExtensionFilters().addAll(tmpExtensionFilter);
        String tmpInitialFileName = aFileName;
        if (FileUtil.containsIllegalFileNameCharacters(tmpInitialFileName)) {
            tmpInitialFileName = FileUtil.replaceIllegalFileNameCharacters(tmpInitialFileName, "_");
        }
        File tmpRecentDirectory = new File(this.settingsContainer.getRecentDirectoryPathSetting());
        if (!tmpRecentDirectory.isDirectory()) {
            tmpRecentDirectory = new File(SettingsContainer.RECENT_DIRECTORY_PATH_SETTING_DEFAULT);
            this.settingsContainer.setRecentDirectoryPathSetting(SettingsContainer.RECENT_DIRECTORY_PATH_SETTING_DEFAULT);
            Exporter.LOGGER.log(Level.INFO, "Recent directory could not be read, resetting to default.");
        }
        tmpFileChooser.setInitialDirectory(tmpRecentDirectory);
        String tmpNonExistingFilePath = FileUtil.getNonExistingFilePath(
                tmpRecentDirectory + File.separator + tmpInitialFileName,
                anExtension);
        tmpFileChooser.setInitialFileName(tmpNonExistingFilePath.substring(
                tmpNonExistingFilePath.lastIndexOf(File.separator) + 1));
        File tmpFile = tmpFileChooser.showSaveDialog(aParentStage);
        if (tmpFile != null) {
            this.settingsContainer.setRecentDirectoryPathSetting(tmpFile.getParent() + File.separator);
        }
        return tmpFile;
    }
    //
    /**
     * Opens a FileChooser to be able to save a file of the given type (see
     * {@link #chooseFile(Stage, String, String, String)}) and returns the chosen file with the given file extension,
     * see {@link #getFileWithExtension(File, String)}. The save dialog only asks whether to replace an existing file
     * for the file it returns itself. If the name was changed here (extension appended or duplicated extension
     * removed) and a file with the changed name already exists, the user is therefore asked whether to replace it.
     *
     * @param aParentStage Stage where the FileChooser should be shown
     * @param aDescription file type description to be used in the dialog (not the file extension), e.g. "CSV"
     * @param anExtension  file extension of the export file
     * @param aFileName    initial file name to suggest to the user in the dialog, without the file extension
     * @return the chosen file with the given extension or null if the user cancelled the dialog or chose not to
     * replace an existing file
     * @throws NullPointerException if the given stage or extension is null
     */
    private File chooseFileWithExtension(Stage aParentStage, String aDescription, FileExtension anExtension, String aFileName)
            throws NullPointerException {
        Objects.requireNonNull(anExtension, "anExtension (instance of FileExtension) is null");
        File tmpChosenFile = this.chooseFile(aParentStage, aDescription, anExtension.toString(), aFileName);
        if (tmpChosenFile == null) {
            return null;
        }
        File tmpFile = Exporter.getFileWithExtension(tmpChosenFile, anExtension.toString());
        if (Exporter.isReplaceConfirmationNeeded(tmpChosenFile, tmpFile)
                && GuiUtil.guiConfirmationAlert(
                        Message.get("Exporter.ReplaceFileConfirmation.title"),
                        Message.get("Exporter.ReplaceFileConfirmation.header"),
                        String.format(Message.get("Exporter.ReplaceFileConfirmation.text"), tmpFile.getName())) != ButtonType.OK) {
            return null;
        }
        return tmpFile;
    }
    //
    /**
     * Returns the given file with the given file extension: a duplicated extension, which the native save dialog may
     * append although the name already has it (observed on macOS), is removed (see
     * {@link #removeDuplicatedFileExtension(File, String)}), and the extension is appended if the name does not end
     * with it. The comparison ignores the case.
     *
     * @param aFile file chosen in the save dialog
     * @param anExtension file extension including the dot, e.g. ".sdf"
     * @return the file with the extension; the given file if its name already ends with the extension only once
     * @throws NullPointerException if a parameter is null
     */
    static File getFileWithExtension(File aFile, String anExtension) throws NullPointerException {
        Objects.requireNonNull(aFile, "aFile (instance of File) is null");
        Objects.requireNonNull(anExtension, "anExtension (instance of String) is null");
        File tmpFile = Exporter.removeDuplicatedFileExtension(aFile, anExtension);
        if (!tmpFile.getName().toLowerCase(Locale.ROOT).endsWith(anExtension.toLowerCase(Locale.ROOT))) {
            tmpFile = new File(tmpFile.getParentFile(), tmpFile.getName() + anExtension);
        }
        return tmpFile;
    }
    //
    /**
     * Returns whether the user must be asked to replace the file to export to: the save dialog has checked the chosen
     * file only, so a confirmation is needed if the file to export to differs from it (name changed by
     * {@link #getFileWithExtension(File, String)}) and already exists.
     *
     * @param aChosenFile file returned by the save dialog
     * @param anExportFile file the data will be exported to
     * @return true if the export file differs from the chosen file and already exists
     * @throws NullPointerException if a parameter is null
     */
    static boolean isReplaceConfirmationNeeded(File aChosenFile, File anExportFile) throws NullPointerException {
        Objects.requireNonNull(aChosenFile, "aChosenFile (instance of File) is null");
        Objects.requireNonNull(anExportFile, "anExportFile (instance of File) is null");
        return !anExportFile.equals(aChosenFile) && anExportFile.exists();
    }
    //
    /**
     * Removes a duplicated file extension from the name of the given file, e.g. "Export.sdf.sdf" becomes
     * "Export.sdf". The comparison ignores the case. Other names, e.g. "Export.csv.sdf", are not changed.
     *
     * @param aFile file whose name should be checked
     * @param anExtension file extension including the dot, e.g. ".sdf"
     * @return the file without duplicated extension or the given file if its name does not end with a duplicated extension
     */
    static File removeDuplicatedFileExtension(File aFile, String anExtension) {
        if (aFile == null || anExtension == null || anExtension.isEmpty()) {
            return aFile;
        }
        String tmpName = aFile.getName();
        String tmpDuplicatedExtension = (anExtension + anExtension).toLowerCase(Locale.ROOT);
        while (tmpName.toLowerCase(Locale.ROOT).endsWith(tmpDuplicatedExtension)) {
            tmpName = tmpName.substring(0, tmpName.length() - anExtension.length());
        }
        return tmpName.equals(aFile.getName()) ? aFile : new File(aFile.getParentFile(), tmpName);
    }
    //
    /**
     * Opens a DirectoryChooser to choose a directory. Returns null if no directory has been selected.
     *
     * @param aParentStage Stage to show the DirectoryChooser
     * @return the selected directory or null if no directory has been selected
     * @throws NullPointerException if the given stage is null
     * @author Samuel Behr
     */
    private File chooseDirectory(Stage aParentStage) throws NullPointerException {
        Objects.requireNonNull(aParentStage, "aParentStage (instance of Stage) is null");
        DirectoryChooser tmpDirectoryChooser = new DirectoryChooser();
        tmpDirectoryChooser.setTitle(Message.get("Exporter.directoryChooser.title"));
        File tmpRecentDirectory = new File(this.settingsContainer.getRecentDirectoryPathSetting());
        if (!tmpRecentDirectory.isDirectory()) {
            tmpRecentDirectory = new File(SettingsContainer.RECENT_DIRECTORY_PATH_SETTING_DEFAULT);
            this.settingsContainer.setRecentDirectoryPathSetting(SettingsContainer.RECENT_DIRECTORY_PATH_SETTING_DEFAULT);
            Exporter.LOGGER.log(Level.INFO, "Recent directory could not be read, resetting to default.");
        }
        tmpDirectoryChooser.setInitialDirectory(tmpRecentDirectory);
        File tmpDirectory = tmpDirectoryChooser.showDialog(aParentStage);
        if (tmpDirectory != null) {
            this.settingsContainer.setRecentDirectoryPathSetting(tmpDirectory.getPath());
        }
        return tmpDirectory;
    }
    //
    /**
     * Optionally completes 2D coordinates of a given fragment by setting all z-coordinates to 0 or generates new
     * pseudo-3D-coordinates for it using a structure diagram generator. As a third option, all coordinates of the given
     * atoms can be set to 0 (or if an exception occurs at coordinate generation). Which option is applied depends on the
     * given parameters. Initially, the given fragment is cloned but if this fails, the original, given atom container
     * is processed and the exception logged.
     *
     * @param aFragment                  atom container of a fragment to handle
     * @param aPoint2dAvailable          whether 2D atom coordinates are available; this is not checked by this method!
     * @param aGenerate2dAtomCoordinates whether 2D atom coordinates should be generated (if the first parameter is true,
     *                                   this parameter does not matter)
     * @return a clone of the given fragment with 3D atom coordinates created according to the given parameters
     * @author Samuel Behr
     */
    private IAtomContainer handleFragmentWithNo3dInformationAvailable(
            IAtomContainer aFragment,
            boolean aPoint2dAvailable,
            boolean aGenerate2dAtomCoordinates) {
        //generating a clone of the fragment
        IAtomContainer tmpFragmentClone;
        try {
            tmpFragmentClone = aFragment.clone();
        } catch (CloneNotSupportedException anException) {
            tmpFragmentClone = aFragment;
            Exporter.LOGGER.log(Level.SEVERE, anException.toString(), anException);
        }
        //generating 2D atom coordinates if needed
        boolean tmpErrorAtGenerating2dAtomCoordinates = false;
        if (!aPoint2dAvailable && aGenerate2dAtomCoordinates) {
            //2D coords are not available but they should be generated
            try {
                ChemUtil.generate2DCoordinates(tmpFragmentClone);
            } catch (CDKException anException) {
                Exporter.LOGGER.log(Level.SEVERE, anException.toString(), anException);
                tmpErrorAtGenerating2dAtomCoordinates = true;
            }
        }
        if (aPoint2dAvailable || (aGenerate2dAtomCoordinates && !tmpErrorAtGenerating2dAtomCoordinates)) {
            //2D coords are available or were successfully generated
            //transfer of 2D coordinates to 3D coordinates with z = 0
            ChemUtil.generatePseudo3Dfrom2DCoordinates(tmpFragmentClone);
        } else {
            //2D coords are not available and should not be generated or there was an error doing this
            //setting all atom coordinates to 0
            ChemUtil.generateZero3DCoordinates(tmpFragmentClone);
        }
        return tmpFragmentClone;
    }
    //</editor-fold>
}
