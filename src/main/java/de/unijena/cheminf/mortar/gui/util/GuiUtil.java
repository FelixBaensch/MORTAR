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

import de.unijena.cheminf.mortar.configuration.Configuration;
import de.unijena.cheminf.mortar.configuration.IConfiguration;
import de.unijena.cheminf.mortar.gui.controls.CustomPaginationSkin;
import de.unijena.cheminf.mortar.gui.views.FragmentsDataTableView;
import de.unijena.cheminf.mortar.gui.views.IDataTableView;
import de.unijena.cheminf.mortar.gui.views.ItemizationDataTableView;
import de.unijena.cheminf.mortar.message.Message;
import de.unijena.cheminf.mortar.model.data.FragmentDataModel;
import de.unijena.cheminf.mortar.model.data.MoleculeDataModel;
import de.unijena.cheminf.mortar.model.depict.DepictionUtil;
import de.unijena.cheminf.mortar.model.settings.SettingsContainer;
import de.unijena.cheminf.mortar.model.util.CollectionUtil;
import de.unijena.cheminf.mortar.model.util.FileUtil;
import de.unijena.cheminf.mortar.model.util.LogUtil;

import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Control;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Pagination;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.SortEvent;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TablePosition;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.Tooltip;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.ContextMenuEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;
import javafx.util.StringConverter;

import org.openscience.cdk.exception.CDKException;
import org.openscience.cdk.interfaces.IAtomContainer;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.UnaryOperator;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * GUI utility.
 *
 * @author Jonas Schaub
 * @author Felix Baensch
 * @version 1.0.0.0
 */
public class GuiUtil {
    //<editor-fold defaultstate="collapsed" desc="Public static final class constants">
    /**
     * Logger of this class.
     */
    private static final Logger LOGGER = Logger.getLogger(GuiUtil.class.getName());
    //
    /**
     * Configuration class to read resource file paths from.
     */
    private static final IConfiguration CONFIGURATION;
    static {
        try {
            CONFIGURATION = Configuration.getInstance();
        } catch (IOException anIOException) {
            //when MORTAR is run via MainApp.start(), the correct initialization of Configuration is checked there before
            // GuiUtil is accessed and this static initializer called
            throw new NullPointerException("Configuration could not be initialized");
        }
    }
    //</editor-fold>
    //
    //<editor-fold desc="public records">
    /**
     * Small utility type to return the result of a gui confirmation dialogue with a checkbox and the button type
     * that was pressed.
     *
     * @param checkboxChecked true if the checkbox is checked upon closing the window.
     * @param buttonType the button type that was pressed by the user
     */
    public record CheckboxAndButtonResult(boolean checkboxChecked, ButtonType buttonType) {}
    //</editor-fold>
    //
    //<editor-fold desc="Private constructor">
    /**
     * Private parameter-less constructor.
     * Introduced because javadoc build complained about classes without declared default constructor.
     */
    private GuiUtil() {
    }
    //</editor-fold>
    //
    //<editor-fold desc="private static methods" defaultstate="collapsed">
    /**
     * Creates an alert of the given type with the given title and header text, a dialog pane of the standard alert
     * width whose height fits its content, and the application icon. The fixed width makes all alerts look
     * consistent, header and content text are wrapped at it. The content of the alert is not set, this is left to the
     * calling method. The alert is not shown yet; call {@link Alert#showAndWait()} or {@link Alert#show()} to display
     * it.
     *
     * @param anAlertType the type of the alert that determines its default styling and buttons
     * @param aTitle the text displayed in the title bar of the alert window
     * @param aHeaderText the header text displayed above the content area of the alert
     * @return the created alert
     * @see GuiDefinitions#GUI_ALERT_WIDTH
     */
    private static Alert createAlert(Alert.AlertType anAlertType, String aTitle, String aHeaderText) {
        Alert tmpAlert = new Alert(anAlertType);
        tmpAlert.setTitle(aTitle);
        tmpAlert.setHeaderText(aHeaderText);
        tmpAlert.getDialogPane().setPrefWidth(GuiDefinitions.GUI_ALERT_WIDTH);
        tmpAlert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        tmpAlert.getDialogPane().setMinWidth(Region.USE_PREF_SIZE);
        Stage tmpAlertStage = (Stage) tmpAlert.getDialogPane().getScene().getWindow();
        GuiUtil.addLogoIcon(tmpAlertStage);
        return tmpAlert;
    }
    //
    /**
     * Creates a horizontal box with the GUI's standard padding and spacing and the given alignment that holds the
     * given buttons.
     *
     * @param anAlignment the alignment of the buttons in the box
     * @param aButtonArray the buttons to place in the box, in the given order
     * @return new HBox instance containing the given buttons
     */
    private static HBox createButtonBox(Pos anAlignment, Button[] aButtonArray) {
        HBox tmpBox = new HBox(GuiDefinitions.GUI_SPACING_VALUE, aButtonArray);
        tmpBox.setPadding(new Insets(GuiDefinitions.GUI_INSETS_VALUE));
        tmpBox.setAlignment(anAlignment);
        return tmpBox;
    }
    //
    //</editor-fold>
    //
    //<editor-fold desc="public static methods" defaultstate="collapsed">
    /**
     * Creates and shows an alert with arbitrary alert type.
     *
     * @param anAlertType  - pre-built alert type of the alert message that the Alert class can use to pre-populate
     *                     various properties, chosen of an enumeration containing the available
     * @param aTitle       Title of the alert message
     * @param aHeaderText  Header of the alert message
     * @param aContentText Text that the alert message contains
     * @return ButtonType selected by user, options depend on the given alert type (INFORMATION, WARNING, ERROR -> OK,
     * CONFIRMATION -> OK / CANCEL)
     */
    public static Optional<ButtonType> guiMessageAlert(
            Alert.AlertType anAlertType,
            String aTitle,
            String aHeaderText,
            String aContentText
    ) {
        Alert tmpAlert = GuiUtil.createAlert(anAlertType, aTitle, aHeaderText);
        tmpAlert.setContentText(aContentText);
        return tmpAlert.showAndWait();
    }
    //
    /**
     * Creates and shows an alert with arbitrary alert type and the given hyperlink in the content section.
     *
     * @param anAlertType - pre-built alert type of the alert message that the Alert class can use to pre-populate
     *                    various properties, chosen of an enumeration containing the available
     * @param aTitle      Title of the alert message
     * @param aHeaderText Header of the alert message
     * @param aHyperlink  Hyperlink that the alert message contains
     * @return ButtonType selected by user, options depend on the given alert type (INFORMATION, WARNING, ERROR -> OK,
     * CONFIRMATION -> OK / CANCEL)
     */
    public static Optional<ButtonType> guiMessageAlertWithHyperlink(Alert.AlertType anAlertType,
                                                                    String aTitle,
                                                                    String aHeaderText,
                                                                    Hyperlink aHyperlink) {
        Alert tmpAlert = GuiUtil.createAlert(anAlertType, aTitle, aHeaderText);
        tmpAlert.getDialogPane().setContent(aHyperlink);
        return tmpAlert.showAndWait();
    }
    //
    /**
     * Creates and shows confirmation type alert and returns the button selected by user as ButtonType.
     * Two buttons are possible - ButtonType.OK and ButtonType.CANCEL.
     *
     * @param aTitle Title of the confirmation alert
     * @param aHeaderText Header of the confirmation alert
     * @param aContentText Text that the confirmation alert contains
     * @return ButtonType selected by user - ButtonType.OK or ButtonType.CANCEL
     */
    public static ButtonType guiConfirmationAlert(String aTitle, String aHeaderText, String aContentText) {
        Alert tmpAlert = GuiUtil.createAlert(Alert.AlertType.CONFIRMATION, aTitle, aHeaderText);
        tmpAlert.setContentText(aContentText);
        return tmpAlert.showAndWait().orElse(ButtonType.CANCEL);
    }
    //
    /**
     * Creates and shows confirmation type alert and returns the button selected by user as ButtonType with
     * an additional checkbox.
     *
     * @param aTitle Title of the confirmation alert
     * @param aHeaderText Header of the confirmation alert
     * @param aContentText Text that the confirmation alert contains
     * @param aCheckboxText Explanation to display on the right side of the checkbox
     * @return a {@link CheckboxAndButtonResult} containing a boolean specifying if the checkbox was marked
     * and the button type selected by user - ButtonType.OK or ButtonType.CANCEL
     */
    public static CheckboxAndButtonResult guiConfirmationAlertWithCheckbox(
            String aTitle,
            String aHeaderText,
            String aContentText,
            String aCheckboxText
    ) {
        Alert tmpAlert = GuiUtil.createAlert(Alert.AlertType.CONFIRMATION, aTitle, aHeaderText);
        Label tmpContentLabel = new Label(aContentText);
        tmpContentLabel.setWrapText(true);
        tmpContentLabel.maxWidthProperty().bind(tmpAlert.getDialogPane().widthProperty().subtract(40));
        VBox.setVgrow(tmpContentLabel, Priority.ALWAYS);
        CheckBox tmpCheckBox = new CheckBox(aCheckboxText);
        VBox tmpContentBox = new VBox(GuiDefinitions.GUI_SPACING_VALUE, tmpContentLabel, tmpCheckBox);
        tmpContentBox.setFillWidth(true);
        tmpAlert.getDialogPane().setContent(tmpContentBox);
        Optional<ButtonType> tmpResult = tmpAlert.showAndWait();
        return new CheckboxAndButtonResult(tmpCheckBox.isSelected(), tmpResult.orElse(ButtonType.CANCEL));
    }
    //
    /**
     * Creates and shows an information alert telling the user that an export was finished successfully. The given
     * export destination is shown as a hyperlink that opens its location in the explorer equivalent of the OS (see
     * {@link #openFilePathInExplorerInBackground(File)}). The hyperlink text is wrapped, so that a long path does not
     * widen the alert.
     *
     * @param anExportDestination file or directory the exported data was written to
     * @throws NullPointerException if the given export destination is null
     */
    public static void guiExportFinishedAlert(File anExportDestination) throws NullPointerException {
        Objects.requireNonNull(anExportDestination, "anExportDestination (instance of File) is null");
        Hyperlink tmpHyperlink = new Hyperlink(anExportDestination.getAbsolutePath());
        tmpHyperlink.setTooltip(GuiUtil.createTooltip(Message.get("Exporter.ExportFinished.linkTooltip")));
        tmpHyperlink.setWrapText(true);
        tmpHyperlink.setPrefWidth(GuiDefinitions.GUI_ALERT_CONTENT_WIDTH_VALUE);
        tmpHyperlink.setOnAction(anActionEvent -> GuiUtil.openFilePathInExplorerInBackground(anExportDestination));
        GuiUtil.guiMessageAlertWithHyperlink(
                Alert.AlertType.INFORMATION,
                Message.get("Exporter.ExportFinished.title"),
                Message.get("Exporter.ExportFinished.header"),
                tmpHyperlink);
    }
    //
    /**
     * Opens the location of the given file or directory in the file explorer of the operating system (see
     * {@link FileUtil#openFilePathInExplorer(File)}) in a background thread, because the {@link java.awt.Desktop} API
     * used for it may block the JavaFX application thread. If the location cannot be opened, an exception alert is
     * shown on the JavaFX application thread.
     *
     * @param aFileOrDirectory file or directory whose location should be opened
     * @throws NullPointerException if the given file is null
     */
    public static void openFilePathInExplorerInBackground(File aFileOrDirectory) throws NullPointerException {
        Objects.requireNonNull(aFileOrDirectory, "aFileOrDirectory (instance of File) is null");
        Thread tmpThread = new Thread(() -> {
            try {
                FileUtil.openFilePathInExplorer(aFileOrDirectory);
            } catch (IllegalArgumentException | SecurityException anException) {
                GuiUtil.LOGGER.log(Level.WARNING, anException.toString(), anException);
                Platform.runLater(() -> GuiUtil.guiExceptionAlert(
                        Message.get("Error.ExceptionAlert.Title"),
                        Message.get("GuiUtil.openInExplorer.error.header"),
                        aFileOrDirectory.getAbsolutePath(),
                        anException));
            }
        }, "MORTAR-OpenInExplorer");
        tmpThread.setDaemon(true);
        tmpThread.setUncaughtExceptionHandler(LogUtil.getUncaughtExceptionHandler());
        tmpThread.start();
    }
    //
    /**
     * Creates and shows an information alert telling the user that there is no data available to export.
     */
    public static void guiNoDataToExportAlert() {
        GuiUtil.guiMessageAlert(
                Alert.AlertType.INFORMATION,
                Message.get("Exporter.MessageAlert.NoDataAvailable.title"),
                Message.get("Exporter.MessageAlert.NoDataAvailable.header"),
                null);
    }
    //
    /**
     * Creates and shows a confirmation alert before a structure export (molecules and/or fragments) that informs the
     * user about the exported data, e.g. that MORTAR holds all structures as SMILES codes only. It is shown before the
     * destination is chosen. For exports with atom coordinates (SD and PDB files), the alert contains a check box to
     * choose whether 2D atom coordinates are generated for layout purposes (preselected as set in the settings);
     * otherwise, all atom coordinates are set to 0. A note below the check box says that stereochemistry is lost
     * without coordinates.
     * <br>The alert also contains a check box to not show it again. If it is selected and the alert is confirmed, the
     * alert is turned off in the given settings, and the choice on the 2D atom coordinates is kept there for future
     * exports. If the alert is turned off, it is not shown and the choice kept in the settings is returned.
     *
     * @param aTitle title of the alert
     * @param aHeaderText header of the alert
     * @param aContentText text of the alert, e.g. composed of the texts of
     *                     {@link #getStructureExportConfirmationText(boolean, boolean, String)}
     * @param anIsCoordinateOptionShown true to show the check box for the generation of 2D atom coordinates
     * @param aSettingsContainer settings that define whether the alert is shown and whether 2D atom coordinates are
     *                           generated by default; changed if the user chooses to not show the alert again
     * @return empty if the user cancelled the export; otherwise, whether 2D atom coordinates should be generated
     * (always false if this option is not given)
     * @throws NullPointerException if the given settings container is null
     */
    public static Optional<Boolean> guiStructureExportConfirmationAlert(String aTitle, String aHeaderText, String aContentText,
                                                                        boolean anIsCoordinateOptionShown,
                                                                        SettingsContainer aSettingsContainer)
            throws NullPointerException {
        Objects.requireNonNull(aSettingsContainer, "aSettingsContainer (instance of SettingsContainer) is null");
        if (!aSettingsContainer.getShowStructureExportConfirmationSetting()) {
            return Optional.of(anIsCoordinateOptionShown && aSettingsContainer.getGenerate2DCoordinatesAtExportSetting());
        }
        Alert tmpAlert = GuiUtil.createAlert(Alert.AlertType.CONFIRMATION, aTitle, aHeaderText);
        Label tmpTextLabel = new Label(aContentText);
        tmpTextLabel.setWrapText(true);
        tmpTextLabel.setPrefWidth(GuiDefinitions.GUI_ALERT_CONTENT_WIDTH_VALUE);
        VBox tmpContentBox = new VBox(GuiDefinitions.GUI_INSETS_VALUE, tmpTextLabel);
        CheckBox tmpCoordinatesCheckBox = new CheckBox(Message.get("Exporter.ConfirmationAlert.StructureExport.coordinatesCheckBox.text"));
        tmpCoordinatesCheckBox.setTooltip(GuiUtil.createTooltip(Message.get("Exporter.ConfirmationAlert.StructureExport.coordinatesCheckBox.tooltip")));
        tmpCoordinatesCheckBox.setWrapText(true);
        tmpCoordinatesCheckBox.setPrefWidth(GuiDefinitions.GUI_ALERT_CONTENT_WIDTH_VALUE);
        tmpCoordinatesCheckBox.setSelected(aSettingsContainer.getGenerate2DCoordinatesAtExportSetting());
        if (anIsCoordinateOptionShown) {
            Label tmpStereochemistryLabel = new Label(Message.get("Exporter.ConfirmationAlert.StructureExport.coordinatesCheckBox.stereochemistryNote"));
            tmpStereochemistryLabel.setWrapText(true);
            tmpStereochemistryLabel.setPrefWidth(GuiDefinitions.GUI_ALERT_CONTENT_WIDTH_VALUE);
            tmpContentBox.getChildren().addAll(tmpCoordinatesCheckBox, tmpStereochemistryLabel);
        }
        CheckBox tmpDoNotShowAgainCheckBox = new CheckBox(Message.get("Exporter.ConfirmationAlert.StructureExport.doNotShowAgainCheckBox.text"));
        tmpDoNotShowAgainCheckBox.setTooltip(GuiUtil.createTooltip(Message.get("Exporter.ConfirmationAlert.StructureExport.doNotShowAgainCheckBox.tooltip")));
        tmpContentBox.getChildren().add(tmpDoNotShowAgainCheckBox);
        tmpAlert.getDialogPane().setContent(tmpContentBox);
        if (tmpAlert.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return Optional.empty();
        }
        if (tmpDoNotShowAgainCheckBox.isSelected()) {
            //NOTE: the alert can only be turned on again via the global settings
            aSettingsContainer.setShowStructureExportConfirmationSetting(false);
            if (anIsCoordinateOptionShown) {
                aSettingsContainer.setGenerate2DCoordinatesAtExportSetting(tmpCoordinatesCheckBox.isSelected());
            }
        }
        return Optional.of(anIsCoordinateOptionShown && tmpCoordinatesCheckBox.isSelected());
    }
    //
    /**
     * Returns the text of the confirmation alert before a structure export, see
     * {@link #guiStructureExportConfirmationAlert(String, String, String, boolean, SettingsContainer)}: for molecules, that MORTAR holds
     * all structures as SMILES codes only (so no 3D structures and possibly no stereochemistry are exported) and,
     * optionally, that only the molecules but not their fragments are exported; for fragments only, that they are
     * held as SMILES codes without atom coordinates. The given additional text and the final question follow.
     *
     * @param anIsMoleculeExport true if molecules are exported (possibly with fragments), false if only fragments
     * @param anIsItemsHintShown true to add the hint that the molecules are exported without their fragments, for
     *                           which the items tab export should be used; only used for molecule exports
     * @param anAdditionalText optional text shown before the final question, e.g. on which molecules are exported; may be null
     * @return text of the confirmation alert
     */
    public static String getStructureExportConfirmationText(boolean anIsMoleculeExport, boolean anIsItemsHintShown, String anAdditionalText) {
        StringBuilder tmpText = new StringBuilder();
        if (anIsMoleculeExport) {
            tmpText.append(Message.get("Exporter.ConfirmationAlert.MoleculeExport.smilesText")).append("\n\n");
            if (anIsItemsHintShown) {
                tmpText.append(Message.get("Exporter.ConfirmationAlert.MoleculeExport.itemsText")).append("\n\n");
            }
        } else {
            tmpText.append(Message.get("Exporter.ConfirmationAlert.FragmentExport.text")).append("\n\n");
        }
        if (anAdditionalText != null && !anAdditionalText.isBlank()) {
            tmpText.append(anAdditionalText).append("\n\n");
        }
        tmpText.append(Message.get("Exporter.ConfirmationAlert.StructureExport.question"));
        return tmpText.toString();
    }
    //
    /**
     * Creates and shows an alert dialog to report an exception that occurred. The stack trace of the exception is also
     * given.
     *
     * @param aTitle title of the alert dialog
     * @param aHeaderText header of the alert dialog
     * @param aContentText Text of the alert dialog
     * @param anException exception to report, may be null
     */
    public static void guiExceptionAlert(
            String aTitle,
            String aHeaderText,
            String aContentText,
            Exception anException
    ) {
        String tmpExceptionString;
        if (Objects.isNull(anException)) {
            tmpExceptionString = "Exception is null.";
        } else {
            StringWriter tmpStringWriter = new StringWriter();
            PrintWriter tmpPrintWriter = new PrintWriter(tmpStringWriter);
            anException.printStackTrace(tmpPrintWriter);
            tmpExceptionString = tmpStringWriter.toString();
        }
        GuiUtil.guiExpandableAlert(aTitle, aHeaderText, aContentText, Message.get("Error.ExceptionAlert.Label"), tmpExceptionString);
    }
    //
    /**
     * Creates and shows an alert explicit for exceptions, which contains the stack trace of the given exception in
     * an expandable pane.
     *
     * @param aTitle Title of the exception alert
     * @param aHeaderText Header of the exception alert
     * @param aContentText Text that the exception alert contains
     * @param aLabelText Text to show above expandable area
     * @param anExpandableString Text to show in expandable area
     */
    public static void guiExpandableAlert(
            String aTitle,
            String aHeaderText,
            String aContentText,
            String aLabelText,
            String anExpandableString
    ) {
        GuiUtil.guiExpandableAlert(Alert.AlertType.ERROR, aTitle, aHeaderText, aContentText, aLabelText, anExpandableString);
    }
    //
    /**
     * Creates and shows an alert of the given type, which contains the given text in an expandable pane. The alert is
     * wider than the other alerts so that long lines in the expandable pane stay readable; expanding it only
     * increases its height.
     *
     * @param anAlertType Type of the alert, e.g. warning or error
     * @param aTitle Title of the alert
     * @param aHeaderText Header of the alert
     * @param aContentText Text that the alert contains
     * @param aLabelText Text to show above expandable area
     * @param anExpandableString Text to show in expandable area
     */
    public static void guiExpandableAlert(
            Alert.AlertType anAlertType,
            String aTitle,
            String aHeaderText,
            String aContentText,
            String aLabelText,
            String anExpandableString
    ) {
        try {
            Alert tmpAlert = GuiUtil.createAlert(anAlertType, aTitle, aHeaderText);
            tmpAlert.getDialogPane().setPrefWidth(GuiDefinitions.GUI_EXPANDABLE_ALERT_WIDTH);
            tmpAlert.setContentText(aContentText);
            Label tmpLabel = new Label(aLabelText);
            TextArea tmpExpandableTextArea = new TextArea(anExpandableString);
            tmpExpandableTextArea.setEditable(false);
            tmpExpandableTextArea.setWrapText(true);
            tmpExpandableTextArea.setMaxWidth(Double.MAX_VALUE);
            tmpExpandableTextArea.setMaxHeight(Double.MAX_VALUE);
            GridPane.setVgrow(tmpExpandableTextArea, Priority.ALWAYS);
            GridPane.setHgrow(tmpExpandableTextArea, Priority.ALWAYS);
            GridPane tmpGridPane = new GridPane();
            tmpGridPane.setMaxWidth(Double.MAX_VALUE);
            tmpGridPane.add(tmpLabel, 0, 0);
            tmpGridPane.add(tmpExpandableTextArea, 0, 1);
            //Add expandable text to the dialog/alert pane
            tmpAlert.getDialogPane().setExpandableContent(tmpGridPane);
            //Show and wait alert
            tmpAlert.showAndWait();
        } catch(Exception aNewThrownException) {
            GuiUtil.LOGGER.log(Level.SEVERE, aNewThrownException.toString(), aNewThrownException);
            GuiUtil.guiMessageAlert(Alert.AlertType.ERROR,
                    Message.get("Error.ExceptionAlert.Title"),
                    Message.get("Error.ExceptionAlert.Header"),
                    aNewThrownException.toString());
        }
    }
    //
    /**
     * Sorts the items of the TableView over all pages of the pagination and adds.
     *
     * @param anEvent SortEvent {@literal <}TableView {@literal >}
     * @param tmpPagination Pagination
     * @param tmpRowsPerPage int
     */
    public static void sortTableViewGlobally(SortEvent<TableView> anEvent, Pagination tmpPagination, int tmpRowsPerPage) {
        if (anEvent == null || anEvent.getSource().getSortOrder().isEmpty()) {
            return;
        }
        String tmpSortProp = ((PropertyValueFactory)((TableColumn) anEvent.getSource().getSortOrder().getFirst()).cellValueFactoryProperty().getValue()).getProperty().toString();
        TableColumn.SortType tmpSortType = ((TableColumn) anEvent.getSource().getSortOrder().getFirst()).getSortType();
        CollectionUtil.sortGivenFragmentListByPropertyAndSortType(((IDataTableView)anEvent.getSource()).getItemsList(), tmpSortProp, tmpSortType == TableColumn.SortType.ASCENDING);
        int fromIndex = tmpPagination.getCurrentPageIndex() * tmpRowsPerPage;
        int toIndex = Math.min(fromIndex + tmpRowsPerPage, ((IDataTableView)anEvent.getSource()).getItemsList().size());
        anEvent.getSource().getItems().clear();
        anEvent.getSource().getItems().addAll(((IDataTableView)anEvent.getSource()).getItemsList().subList(fromIndex,toIndex));
    }
    //
    /**
     * Binds height and width property of the child control to the parent pane properties.
     *
     * @param aParentPane Pane
     * @param aChildControl Control
     */
    public static void guiBindControlSizeToParentPane(Pane aParentPane, Control aChildControl) {
        aChildControl.prefHeightProperty().bind(aParentPane.heightProperty());
        aChildControl.prefWidthProperty().bind(aParentPane.widthProperty());
    }
    //
    /**
     * Returns an input pattern for integer values. "-" may be the first sign, the first number may not be 0.
     *
     * @return GUI input pattern for integer values
     */
    public static Pattern getIntegerPattern() {
        return Pattern.compile("-?(([1-9][0-9]*)|0)?");
    }
    //
    /**
     * Returns an input pattern for positive integer values, including 0.
     *
     * @return GUI input pattern for positive integer values
     */
    public static Pattern getPositiveIntegerInclZeroPattern() {
        return Pattern.compile("[0-9]*");
    }
    //
    /**
     * Returns an input pattern for double values. "-" may be the first sign, the first number may not be 0.
     *
     * @return GUI input pattern for double values
     */
    public static Pattern getDoublePattern() {
        return Pattern.compile("-?(([1-9][0-9]*)|0)?(\\.[0-9]*)?");
    }
    //
    /**
     * Returns an input pattern for positive double values, including 0.0 and equal notations of zero.
     *
     * @return GUI input pattern for positive double values
     */
    public static Pattern getPositiveDoublePattern() {
        return Pattern.compile("(([1-9][0-9]*)|0)?(\\.[0-9]*)?");
    }
    //
    /**
     * Returns an input filter for integer values. "-" may be the first sign, the first number may not be 0.
     *
     * @return GUI input filter for integer values
     */
    public static UnaryOperator<TextFormatter.Change> getIntegerFilter() {
        return c -> {
            String tmpText = c.getControlNewText();
            if (GuiUtil.getIntegerPattern().matcher(tmpText).matches()) {
                return c;
            } else {
                return null;
            }
        };
    }
    //
    /**
     * Method that creates an Integer filter to prevent the entry of unwanted
     * characters such as Strings or special characters and also 0 for first entry if specified.
     * If zero is not allowed, leading zeros are removed from the text, e.g. "05" turns into "5" when the first digit of
     * "105" is deleted, and entering only zeros, e.g. "0" or "00", is rejected. Zeros that are left after a deletion are
     * kept, though, e.g. "0" when the first digit of "10" is deleted, so that round numbers can be edited from the front.
     * Since the text can therefore be 0 temporarily, and since an emptied text field turns into "0" when its value is
     * committed, a 0 has to be handled where the value of the text field is used.
     *
     * @param anIsZeroIncluded true if zero should be allowed as value (text: "0")
     * @return GUI input filter for positive integer values
     */
    public static UnaryOperator<TextFormatter.Change> getPositiveIntegerFilter(boolean anIsZeroIncluded) {
        return c -> {
            if (!c.isContentChange()) {
                //only the caret or the selection is changed
                return c;
            }
            String tmpText = c.getControlNewText();
            if (!GuiUtil.getPositiveIntegerInclZeroPattern().matcher(tmpText).matches()) {
                return null;
            }
            if (anIsZeroIncluded || !tmpText.startsWith("0")) {
                return c;
            }
            String tmpTextWithoutLeadingZeros = tmpText.replaceFirst("^0+", "");
            if (tmpTextWithoutLeadingZeros.isEmpty()) {
                boolean tmpIsDeletionOnly = c.isDeleted() && !c.isAdded();
                return tmpIsDeletionOnly ? c : null;
            }
            //replacing the whole text and moving the caret and selection along with the remaining digits
            int tmpNumberOfLeadingZeros = tmpText.length() - tmpTextWithoutLeadingZeros.length();
            int tmpAnchor = Math.max(0, c.getAnchor() - tmpNumberOfLeadingZeros);
            int tmpCaretPosition = Math.max(0, c.getCaretPosition() - tmpNumberOfLeadingZeros);
            c.setRange(0, c.getControlText().length());
            c.setText(tmpTextWithoutLeadingZeros);
            c.selectRange(tmpAnchor, tmpCaretPosition);
            return c;
        };
    }
    //
    /**
     * Returns an input filter for double values. "-" may be the first sign, the first number may not be 0.
     *
     * @return GUI input filter for double values
     */
    public static UnaryOperator<TextFormatter.Change> getDoubleFilter() {
        return c -> {
            String text = c.getControlNewText();
            if (GuiUtil.getDoublePattern().matcher(text).matches()) {
                return c;
            } else {
                return null;
            }
        };
    }
    //
    /**
     * Returns an input filter for positive double values, including 0.0 and equal notations of zero.
     *
     * @return GUI input filter for positive double values
     */
    public static UnaryOperator<TextFormatter.Change> getPositiveDoubleFilter() {
        return c -> {
            String text = c.getControlNewText();
            if (GuiUtil.getPositiveDoublePattern().matcher(text).matches()) {
                return c;
            } else {
                return null;
            }
        };
    }
    //
    /**
     * Returns a String {@literal <->} Integer converter that mostly relies on the given toString() and fromString() methods
     * but additionally turns empty strings, "-", ".", and "-." into 0.
     *
     * @return String-Integer converter
     */
    public static StringConverter<Integer> getStringToIntegerConverter() {
        return new StringConverter<Integer>() {
            @Override
            public String toString(Integer anObject) {
                return anObject.toString();
            }
            @Override
            public Integer fromString(String aString) {
                if (aString.isEmpty() || "-".equals(aString) || ".".equals(aString) || "-.".equals(aString) || "0.".equals(aString)) {
                    return 0;
                } else {
                    return Integer.valueOf(aString);
                }
            }
        };
    }
    //
    /**
     * Returns a String {@literal <->} Double converter that mostly relies on the given toString() and fromString() methods
     * but additionally turns empty strings, "-", ".", and "-." into 0.0.
     *
     * @return String-Double converter
     */
    public static StringConverter<Double> getStringToDoubleConverter() {
        return new StringConverter<Double>() {
            @Override
            public String toString(Double anObject) {
                return anObject.toString();
            }
            @Override
            public Double fromString(String aString) {
                if (aString.isEmpty() || "-".equals(aString) || ".".equals(aString) || "-.".equals(aString)) {
                    return 0.0;
                } else {
                    return Double.valueOf(aString);
                }
            }
        };
    }
    //
    /**
     * Copies content of selected cell to system clipboard.
     *
     * @param aTableView TableView to copy from
     */
    public static void copySelectedTableViewCellsToClipboard(TableView<?> aTableView) {
        for (TablePosition tmpPos : aTableView.getSelectionModel().getSelectedCells()) {
            int tmpRowIndex = tmpPos.getRow();
            int tmpColIndex = tmpPos.getColumn();
            int tmpFragmentColIndexItemsTab = 2;
            Object tmpCell;
            if (aTableView.getClass() == ItemizationDataTableView.class && tmpColIndex > tmpFragmentColIndexItemsTab -1) {
                tmpCell = aTableView.getColumns().get(tmpFragmentColIndexItemsTab).getColumns().get(tmpColIndex - 2).getCellData(tmpRowIndex);
            } else {
                tmpCell = aTableView.getColumns().get(tmpColIndex).getCellData(tmpRowIndex);
            }
            if (tmpCell == null) {
                GuiUtil.LOGGER.log(Level.WARNING, "Selected cell in table view is empty and could not be copied to clipboard.");
                return;
            } else {
                ClipboardContent tmpClipboardContent = new ClipboardContent();
                if (tmpCell.getClass() == String.class) {
                    tmpClipboardContent.putString((String) tmpCell);
                } else if(tmpCell.getClass() == Integer.class) {
                    tmpClipboardContent.putString(((Integer)tmpCell).toString());
                } else if(tmpCell.getClass() == Double.class) {
                    tmpClipboardContent.putString(((Double)tmpCell).toString());
                } else if(tmpCell.getClass() == ImageView.class) {
                    MoleculeDataModel tmpMolecule = null;
                    try {
                        if (aTableView.getClass() == FragmentsDataTableView.class) {
                            // Check if header of column equals "Structure", then use the fragment,
                            // else use the first parent molecule.
                            // If "label cast" throws an exception it is caught below.
                            if(Message.get("MainTabPane.fragmentsTab.tableView.structureColumn.header").equals(((Label)(tmpPos.getTableColumn().getGraphic())).getText())) {
                                tmpMolecule = (FragmentDataModel) aTableView.getItems().get(tmpRowIndex);
                            } else {
                                tmpMolecule = ((FragmentDataModel) aTableView.getItems().get(tmpRowIndex)).getFirstParentMolecule();
                            }
                        } else if(aTableView.getClass() == ItemizationDataTableView.class) {
                            if (tmpColIndex > 1) {
                                String tmpFragmentationName = ((ItemizationDataTableView) aTableView).getFragmentationName();
                                tmpMolecule = ((MoleculeDataModel) aTableView.getItems().get(tmpRowIndex)).getFragmentsOfSpecificFragmentation(tmpFragmentationName).get(tmpColIndex-2); //magic number
                            } else {
                                tmpMolecule = (MoleculeDataModel) aTableView.getItems().get(tmpRowIndex);
                            }
                        } else {
                            tmpMolecule = (MoleculeDataModel) aTableView.getItems().get(tmpRowIndex);
                        }
                    } catch (ClassCastException tmpException) {
                        GuiUtil.LOGGER.log(Level.WARNING, tmpException.toString(), tmpException);
                    }
                    if (tmpMolecule != null) {
                        //the structure image is copied the same way as via the context menu
                        GuiUtil.copyMoleculeStructureImageToClipboard(tmpMolecule);
                        continue;
                    }
                    //copies the exact image instance already on display in the cell to clipboard, instead of generating a bigger depiction
                    tmpClipboardContent.putImage(((ImageView) tmpCell).getImage());
                } else {
                    GuiUtil.LOGGER.log(Level.WARNING, "Unknown data type in table view cell ({0}) could not be copied to clipboard.", tmpCell.getClass());
                    return;
                }
                Clipboard.getSystemClipboard().setContent(tmpClipboardContent);
            }
        }
    }
    //
    /**
     * Copies the given molecule structure image to the system clipboard.
     *
     * @param anAtomContainer molecule whose structure should be copied
     */
    public static void copyMoleculeStructureImageToClipboard(IAtomContainer anAtomContainer) {
        if (anAtomContainer == null) {
            return;
        }
        Image tmpStructureImage = DepictionUtil.depictImage(anAtomContainer,
                1.0,
                GuiDefinitions.GUI_COPY_IMAGE_IMAGE_WIDTH,
                GuiDefinitions.GUI_COPY_IMAGE_IMAGE_HEIGHT,
                true,
                true);
        ClipboardContent tmpContent = new ClipboardContent();
        tmpContent.putImage(tmpStructureImage);
        Clipboard.getSystemClipboard().setContent(tmpContent);
    }
    //
    /**
     * Copies the structure image of the given molecule to the system clipboard. If the structure cannot be depicted,
     * an error image is copied instead.
     *
     * @param aMoleculeDataModel molecule whose structure should be copied
     */
    public static void copyMoleculeStructureImageToClipboard(MoleculeDataModel aMoleculeDataModel) {
        if (aMoleculeDataModel == null) {
            return;
        }
        try {
            IAtomContainer tmpAtomContainer = aMoleculeDataModel.getAtomContainer();
            copyMoleculeStructureImageToClipboard(tmpAtomContainer);
        } catch (CDKException aCDKException) {
            GuiUtil.LOGGER.log(Level.SEVERE, aCDKException.toString(), aCDKException);
            int tmpErrorImageWidth = (int) GuiDefinitions.GUI_COPY_IMAGE_IMAGE_WIDTH;
            int tmpErrorImageHeight = (int) GuiDefinitions.GUI_COPY_IMAGE_IMAGE_HEIGHT;
            Image tmpErrorImage = DepictionUtil.depictErrorImage(aCDKException.getMessage(), tmpErrorImageWidth, tmpErrorImageHeight);
            ClipboardContent tmpContent = new ClipboardContent();
            tmpContent.putImage(tmpErrorImage);
            Clipboard.getSystemClipboard().setContent(tmpContent);
        }
    }
    //
    /**
     * Copies the unique SMILES of the given molecule to the system clipboard.
     *
     * @param aMoleculeDataModel molecule whose SMILES should be copied
     */
    public static void copyMoleculeSmilesToClipboard(MoleculeDataModel aMoleculeDataModel) {
        if (aMoleculeDataModel == null) {
            return;
        }
        ClipboardContent tmpContent = new ClipboardContent();
        tmpContent.putString(aMoleculeDataModel.getUniqueSmiles());
        Clipboard.getSystemClipboard().setContent(tmpContent);
    }
    //
    /**
     * Returns the table position (row and column) that the given context menu request refers to, or null if there is
     * none. For a mouse request, this is the position of the right-clicked non-empty cell. For a keyboard request
     * (Menu key or Shift+F10), this is the position of the focused cell, because the pick result of a keyboard request
     * does not refer to the focused cell.
     *
     * @param aContextMenuEvent the context menu request event
     * @param aTableView the table view that received the context menu request
     * @return the table position the context menu request refers to or null
     */
    public static TablePosition getContextMenuTablePosition(ContextMenuEvent aContextMenuEvent, TableView aTableView) {
        if (aContextMenuEvent.isKeyboardTrigger()) {
            TablePosition tmpFocusedCell = aTableView.getFocusModel().getFocusedCell();
            if (tmpFocusedCell == null || tmpFocusedCell.getTableColumn() == null) {
                return null;
            }
            if (tmpFocusedCell.getRow() < 0 || tmpFocusedCell.getRow() >= aTableView.getItems().size()) {
                return null;
            }
            return tmpFocusedCell;
        }
        Node tmpNode = aContextMenuEvent.getPickResult().getIntersectedNode();
        while (tmpNode != null && !(tmpNode instanceof TableCell)) {
            tmpNode = tmpNode.getParent();
        }
        if (tmpNode == null) {
            return null;
        }
        TableCell tmpCell = (TableCell) tmpNode;
        if (tmpCell.isEmpty()) {
            return null;
        }
        return new TablePosition(aTableView, tmpCell.getIndex(), tmpCell.getTableColumn());
    }
    //
    /**
     * Shows the given context menu at the screen position of the given context menu request, for the window of the
     * given node. The menu is shown for the window instead of the node because JavaFX does not auto-hide a context menu
     * on mouse presses on the node it was shown for, so this way any mouse press in the window closes the menu.
     *
     * @param aContextMenu the context menu to show
     * @param aNode the node the context menu was requested for
     * @param aContextMenuEvent the context menu request event
     */
    public static void showContextMenu(ContextMenu aContextMenu, Node aNode, ContextMenuEvent aContextMenuEvent) {
        GuiUtil.showContextMenu(aContextMenu, aNode, aContextMenuEvent.getScreenX(), aContextMenuEvent.getScreenY());
    }
    //
    /**
     * Shows the given context menu at the given screen position, for the window of the given node. The menu is shown
     * for the window instead of the node because JavaFX does not auto-hide a context menu on mouse presses on the node
     * it was shown for, so this way any mouse press in the window closes the menu.
     *
     * @param aContextMenu the context menu to show
     * @param aNode the node the context menu was requested for
     * @param aScreenX x screen coordinate of the menu's top left corner
     * @param aScreenY y screen coordinate of the menu's top left corner
     */
    public static void showContextMenu(ContextMenu aContextMenu, Node aNode, double aScreenX, double aScreenY) {
        if (aNode.getScene() == null || aNode.getScene().getWindow() == null) {
            return;
        }
        aContextMenu.show(aNode.getScene().getWindow(), aScreenX, aScreenY);
    }
    //
    /**
     * Returns the screen position at which the context menu for the given table position should be shown. For a mouse
     * request, this is the position of the mouse click. For a keyboard request (Menu key or Shift+F10), JavaFX reports
     * a fixed point inside the table view instead of the focused cell, so the centre of the visible part of the focused
     * cell is returned. If that cell is currently not displayed (e.g. scrolled out of view), the position of the
     * request is used as fallback.
     *
     * @param aTableView the table view that received the context menu request
     * @param aTablePosition the table position the context menu was requested for
     * @param aContextMenuEvent the context menu request event
     * @return screen position for the context menu
     */
    private static Point2D getContextMenuScreenPosition(TableView aTableView, TablePosition aTablePosition, ContextMenuEvent aContextMenuEvent) {
        Point2D tmpEventPosition = new Point2D(aContextMenuEvent.getScreenX(), aContextMenuEvent.getScreenY());
        if (!aContextMenuEvent.isKeyboardTrigger()) {
            return tmpEventPosition;
        }
        Bounds tmpTableBounds = aTableView.localToScreen(aTableView.getBoundsInLocal());
        if (tmpTableBounds == null) {
            return tmpEventPosition;
        }
        for (Node tmpNode : aTableView.lookupAll(".table-cell")) {
            if (!(tmpNode instanceof TableCell tmpCell)
                    || tmpCell.isEmpty()
                    || tmpCell.getIndex() != aTablePosition.getRow()
                    || tmpCell.getTableColumn() != aTablePosition.getTableColumn()
                    || !GuiUtil.isVisibleInside(tmpCell, aTableView)) {
                continue;
            }
            Bounds tmpCellBounds = tmpCell.localToScreen(tmpCell.getBoundsInLocal());
            if (tmpCellBounds == null || !tmpCellBounds.intersects(tmpTableBounds)) {
                continue;
            }
            //centre of the part of the cell that lies inside the table view, so partly scrolled out cells work as well
            double tmpMinX = Math.max(tmpCellBounds.getMinX(), tmpTableBounds.getMinX());
            double tmpMaxX = Math.min(tmpCellBounds.getMaxX(), tmpTableBounds.getMaxX());
            double tmpMinY = Math.max(tmpCellBounds.getMinY(), tmpTableBounds.getMinY());
            double tmpMaxY = Math.min(tmpCellBounds.getMaxY(), tmpTableBounds.getMaxY());
            return new Point2D((tmpMinX + tmpMaxX) / 2.0, (tmpMinY + tmpMaxY) / 2.0);
        }
        return tmpEventPosition;
    }
    //
    /**
     * Returns whether the given node and all of its parents up to (excluding) the given ancestor are visible. Used to
     * skip table cells that the table's virtual flow keeps for reuse but does not display.
     *
     * @param aNode the node to check
     * @param anAncestor ancestor node at which the check stops
     * @return true if the node is visible inside the ancestor
     */
    private static boolean isVisibleInside(Node aNode, Node anAncestor) {
        for (Node tmpNode = aNode; tmpNode != null && tmpNode != anAncestor; tmpNode = tmpNode.getParent()) {
            if (!tmpNode.isVisible()) {
                return false;
            }
        }
        return true;
    }
    //
    /**
     * Shows the given context menu for the table cell that the given context menu request refers to (right-clicked or
     * focused, see getContextMenuTablePosition()). The menu items are created by the given function from the table
     * position and the owner stage of the table view. No menu is shown if the request does not refer to a table cell
     * or if the function returns no menu items.
     *
     * @param aTableView the table view that received the context menu request
     * @param aContextMenu the context menu to show
     * @param aContextMenuEvent the context menu request event
     * @param aMenuItemsFunction function that returns the menu items for a table position and the owner stage
     */
    public static void showCellContextMenu(TableView aTableView, ContextMenu aContextMenu, ContextMenuEvent aContextMenuEvent,
                                           BiFunction<TablePosition, Stage, List<MenuItem>> aMenuItemsFunction) {
        aContextMenuEvent.consume();
        TablePosition tmpTablePosition = GuiUtil.getContextMenuTablePosition(aContextMenuEvent, aTableView);
        if (tmpTablePosition == null) {
            return;
        }
        if (aTableView.getScene() == null || !(aTableView.getScene().getWindow() instanceof Stage tmpOwnerStage)) {
            return;
        }
        List<MenuItem> tmpMenuItems = aMenuItemsFunction.apply(tmpTablePosition, tmpOwnerStage);
        if (tmpMenuItems == null || tmpMenuItems.isEmpty()) {
            return;
        }
        aContextMenu.getItems().setAll(tmpMenuItems);
        Point2D tmpScreenPosition = GuiUtil.getContextMenuScreenPosition(aTableView, tmpTablePosition, aContextMenuEvent);
        GuiUtil.showContextMenu(aContextMenu, aTableView, tmpScreenPosition.getX(), tmpScreenPosition.getY());
    }
    //
    /**
     * Creates a "Copy" menu item with the copy icon. The action of the menu item has to be set by the caller.
     *
     * @return the copy menu item
     */
    public static MenuItem createCopyMenuItem() {
        MenuItem tmpCopyMenuItem = new MenuItem(Message.get("TableView.contextMenu.copyMenuItem"));
        tmpCopyMenuItem.setGraphic(GuiUtil.createCopyIconImageView());
        return tmpCopyMenuItem;
    }
    //
    /**
     * Creates the harmonised structure context menu items for the given molecule, including the enlarge structure item.
     *
     * @param aMoleculeDataModel molecule the menu items refer to
     * @param anOwnerStage owner stage of the enlarged structure view
     * @return list of the structure menu items
     */
    public static List<MenuItem> createStructureMenuItems(MoleculeDataModel aMoleculeDataModel, Stage anOwnerStage) {
        return GuiUtil.createStructureMenuItems(aMoleculeDataModel, anOwnerStage, true);
    }
    //
    /**
     * Creates the harmonised structure context menu items for the given molecule: copy image, copy SMILES,
     * copy name/ID and enlarge structure.
     *
     * @param aMoleculeDataModel molecule the menu items refer to
     * @param anOwnerStage owner stage of the enlarged structure view
     * @param aWithEnlargeItem whether the separator and the enlarge structure item should be added
     * @return list of the structure menu items
     */
    public static List<MenuItem> createStructureMenuItems(MoleculeDataModel aMoleculeDataModel, Stage anOwnerStage, boolean aWithEnlargeItem) {
        Objects.requireNonNull(aMoleculeDataModel);
        Objects.requireNonNull(anOwnerStage);
        //copyImageMenuItem
        MenuItem tmpCopyImageMenuItem = new MenuItem(Message.get("TableView.contextMenu.copyImageMenuItem"));
        tmpCopyImageMenuItem.setGraphic(GuiUtil.createCopyIconImageView());
        tmpCopyImageMenuItem.setOnAction(anActionEvent -> GuiUtil.copyMoleculeStructureImageToClipboard(aMoleculeDataModel));
        //copySmilesMenuItem
        MenuItem tmpCopySmilesMenuItem = new MenuItem(Message.get("TableView.contextMenu.copySmilesMenuItem"));
        tmpCopySmilesMenuItem.setGraphic(GuiUtil.createCopyIconImageView());
        tmpCopySmilesMenuItem.setOnAction(anActionEvent -> GuiUtil.copyMoleculeSmilesToClipboard(aMoleculeDataModel));
        //copyNameMenuItem
        MenuItem tmpCopyNameMenuItem = new MenuItem(Message.get("TableView.contextMenu.copyNameMenuItem"));
        tmpCopyNameMenuItem.setGraphic(GuiUtil.createCopyIconImageView());
        tmpCopyNameMenuItem.setOnAction(anActionEvent -> GuiUtil.copyMoleculeNameToClipboard(aMoleculeDataModel));
        //enlargedStructureViewMenuItem
        MenuItem tmpEnlargedStructureViewMenuItem = new MenuItem(Message.get("TableView.contextMenu.enlargedStructureViewMenuItem"));
        tmpEnlargedStructureViewMenuItem.setOnAction(anActionEvent -> GuiUtil.showEnlargedStructureView(aMoleculeDataModel, anOwnerStage));
        List<MenuItem> tmpMenuItems = new ArrayList<>(List.of(tmpCopyImageMenuItem, tmpCopySmilesMenuItem, tmpCopyNameMenuItem));
        if (aWithEnlargeItem) {
            tmpMenuItems.add(new SeparatorMenuItem());
            tmpMenuItems.add(tmpEnlargedStructureViewMenuItem);
        }
        return tmpMenuItems;
    }
    //
    /**
     * Returns an image view of the copy icon, or null if the icon could not be loaded.
     *
     * @return image view of the copy icon or null
     */
    private static ImageView createCopyIconImageView() {
        URL tmpIconURL = GuiUtil.class.getClassLoader().getResource(
                GuiUtil.CONFIGURATION.getProperty("mortar.imagesFolder")
                        + GuiUtil.CONFIGURATION.getProperty("mortar.icon.copy.name"));
        if (tmpIconURL == null) {
            GuiUtil.LOGGER.log(Level.WARNING, "Copy icon could not be loaded.");
            return null;
        }
        return new ImageView(new Image(tmpIconURL.toExternalForm()));
    }
    //
    /**
     * Adds the MORTAR logo as icon to the given stage. If the logo could not be loaded, a warning is logged and no icon
     * is added.
     *
     * @param aStage stage to add the logo icon to
     */
    private static void addLogoIcon(Stage aStage) {
        URL tmpIconURL = GuiUtil.class.getClassLoader().getResource(
                GuiUtil.CONFIGURATION.getProperty("mortar.imagesFolder")
                        + GuiUtil.CONFIGURATION.getProperty("mortar.logo.icon.name"));
        if (tmpIconURL == null) {
            GuiUtil.LOGGER.log(Level.WARNING, "Logo icon could not be loaded.");
            return;
        }
        aStage.getIcons().add(new Image(tmpIconURL.toExternalForm()));
    }
    //
    /**
     * Copies the name of the given molecule to the system clipboard.
     *
     * @param aMoleculeDataModel molecule whose name should be copied
     */
    public static void copyMoleculeNameToClipboard(MoleculeDataModel aMoleculeDataModel) {
        if (aMoleculeDataModel == null || aMoleculeDataModel.getName() == null) {
            return;
        }
        ClipboardContent tmpContent = new ClipboardContent();
        tmpContent.putString(aMoleculeDataModel.getName());
        Clipboard.getSystemClipboard().setContent(tmpContent);
    }
    //
    /**
     * Sets the height for structure images to each MoleculeDataModel object of the items list of the tableView.
     * If image height is too small it will be set to GuiDefinitions.GUI_STRUCTURE_IMAGE_MIN_HEIGHT (50.0).
     *
     * @param aTableView TableView
     * @param aHeight double
     * @param aRowsPerPage int
     */
    public static void setImageStructureHeight(TableView aTableView, double aHeight, int aRowsPerPage) {
        double tmpHeight = (aHeight
                            - GuiDefinitions.GUI_TABLE_VIEW_HEADER_HEIGHT
                            - GuiDefinitions.GUI_PAGINATION_CONTROL_PANEL_HEIGHT)
                            / aRowsPerPage;
        if (aTableView.getClass().equals(ItemizationDataTableView.class)) {
            tmpHeight = (aHeight
                            - 2 * GuiDefinitions.GUI_TABLE_VIEW_HEADER_HEIGHT
                            - GuiDefinitions.GUI_PAGINATION_CONTROL_PANEL_HEIGHT
                            - GuiDefinitions.GUI_SCROLL_BAR_HEIGHT)
                            / aRowsPerPage;
        }
        if (tmpHeight < GuiDefinitions.GUI_STRUCTURE_IMAGE_MIN_HEIGHT) {
            tmpHeight = GuiDefinitions.GUI_STRUCTURE_IMAGE_MIN_HEIGHT;
        }
        if (aTableView.getClass().equals(ItemizationDataTableView.class)) {
            for (MoleculeDataModel tmpMoleculeDataModel : ((IDataTableView)aTableView).getItemsList()) {
                tmpMoleculeDataModel.setStructureImageHeight(tmpHeight);
                String tmpFragmentationName = ((ItemizationDataTableView) aTableView).getFragmentationName();
                if (!tmpMoleculeDataModel.hasMoleculeUndergoneSpecificFragmentation(tmpFragmentationName)) {
                    continue;
                }
                for (FragmentDataModel tmpFragmentDataModel : tmpMoleculeDataModel.getFragmentsOfSpecificFragmentation(tmpFragmentationName)) {
                    tmpFragmentDataModel.setStructureImageHeight(tmpHeight);
                }
            }
        } else {
            //case molecules tab or fragments tab
            //note: height of parent structures in fragments tab does not need to be set because it equals the height in the molecules tab
            for (MoleculeDataModel tmpMoleculeDataModel : ((IDataTableView)aTableView).getItemsList()) {
                tmpMoleculeDataModel.setStructureImageHeight(tmpHeight);
            }
        }
    }
    //
    /**
     * Returns the largest number of fragments of one molecule found in the given list for the given fragmentation name.
     *
     * @param aListOfMolecules List of MoleculeDataModels
     * @param aFragmentationName String for the fragmentation name
     * @return largest number of fragments of one molecule
     */
    public static int getLargestNumberOfFragmentsForGivenMoleculeListAndFragmentationName(List<MoleculeDataModel> aListOfMolecules, String aFragmentationName) {
        //tmpAmount is the number of fragments appearing in the molecule with the highest number of fragments
        int tmpAmount = 0;
        for (MoleculeDataModel aListOfMolecule : aListOfMolecules) {
            if (!aListOfMolecule.hasMoleculeUndergoneSpecificFragmentation(aFragmentationName)) {
                continue;
            }
            Map<String, Integer> tmpCurrentFragmentsMap = aListOfMolecule.getFragmentFrequencyOfSpecificFragmentation(aFragmentationName);
            if (tmpCurrentFragmentsMap == null) { //redundant, see if-clause above
                continue;
            }
            int tmpNrOfFragmentsOfCurrentMolecule = tmpCurrentFragmentsMap.size();
            tmpAmount = Math.max(tmpAmount, tmpNrOfFragmentsOfCurrentMolecule);
        }
        return tmpAmount;
    }
    //
    /**
     * Returns a button with the GUI's standard width and height for buttons and the given text string set as its label.
     *
     * @param aText A text string for its label
     * @return A Button of the GUI's standard size
     */
    public static Button getButtonOfStandardSize(String aText) {
        Button tmpButton = new Button(aText);
        tmpButton.setPrefWidth(GuiDefinitions.GUI_BUTTON_WIDTH_VALUE);
        tmpButton.setMinWidth(GuiDefinitions.GUI_BUTTON_WIDTH_VALUE);
        tmpButton.setMaxWidth(GuiDefinitions.GUI_BUTTON_WIDTH_VALUE);
        tmpButton.setPrefHeight(GuiDefinitions.GUI_BUTTON_HEIGHT_VALUE);
        return tmpButton;
    }
    //
    /**
     * Returns a new tooltip with the given text, configured with a fixed maximum width, text wrap activated, and
     * a set show duration.
     *
     * @param aText text for the tooltip
     * @return new tooltip instance
     */
    public static Tooltip createTooltip(String aText) {
        Tooltip tmpTooltip = new Tooltip(aText);
        tmpTooltip.setMaxWidth(GuiDefinitions.GUI_TOOLTIP_MAX_WIDTH);
        tmpTooltip.setWrapText(true);
        tmpTooltip.setShowDuration(Duration.seconds(GuiDefinitions.GUI_TOOLTIP_SHOW_DURATION));
        return tmpTooltip;
    }
    //
    /**
     * Creates a horizontal box that holds the given buttons aligned to the
     * left.
     *
     * @param aButtonArray the buttons to place in the box, in the given order
     * @return new HBox instance containing the given buttons
     */
    public static HBox createLeftAlignedButtonBox(Button[] aButtonArray) {
        return GuiUtil.createButtonBox(Pos.CENTER_LEFT, aButtonArray);
    }
    //
    /**
     * Creates a horizontal box that holds the given buttons aligned to the right.
     *
     * @param aButtonArray the buttons to place in the box, in the given order
     * @return new HBox instance containing the given buttons
     */
    public static HBox createRightAlignedButtonBox(Button[] aButtonArray) {
        HBox tmpBox = GuiUtil.createButtonBox(Pos.CENTER_RIGHT, aButtonArray);
        tmpBox.setMaxWidth(GuiDefinitions.GUI_GRIDPANE_FOR_NODE_ALIGNMENT_THIRD_COL_WIDTH);
        return tmpBox;
    }
    //
    /**
     * Creates a new JavaFX pagination control configured with a suitable page count for the given number
     * of items taking into account the rows per page setting.
     *
     * <p>Also sets the MORTAR custom pagination skin as the skin of the new pagination instance and configures
     * its growth behavior. The page factory is <strong>NOT</strong> set.
     *
     * @param aListSize the number of items to display; must be &gt;= 0
     * @param aRowsPerPageSetting the rows per page setting; must be &gt; 0
     *
     * @return a configured {@link Pagination} control instance; never null
     *
     * @throws IllegalArgumentException if aListSize is negative or aRowsPerPageSetting is &lt;= 0
     */
    public static Pagination createPaginationWithSuitablePageCount(int aListSize, int aRowsPerPageSetting) {
        int tmpPageCount = aListSize / aRowsPerPageSetting;
        if (aListSize % aRowsPerPageSetting > 0) {
            tmpPageCount++;
        }
        if (aListSize == 0) {
            tmpPageCount = 1;
        }
        Pagination tmpPagination = new Pagination(tmpPageCount, 0);
        tmpPagination.setSkin(new CustomPaginationSkin(tmpPagination));
        VBox.setVgrow(tmpPagination, Priority.ALWAYS);
        HBox.setHgrow(tmpPagination, Priority.ALWAYS);
        return tmpPagination;
    }
    //</editor-fold>
    /**
     * Shows an enlarged view of the given molecule structure.
     *
     * @param aMoleculeDataModel molecule whose structure should be displayed
     * @param anOwnerStage owner stage of the enlarged view
     */
    public static void showEnlargedStructureView(MoleculeDataModel aMoleculeDataModel, Stage anOwnerStage) {
        //checks
        Objects.requireNonNull(aMoleculeDataModel);
        Objects.requireNonNull(anOwnerStage);
        //initialization of the view
        Stage tmpEnlargedStructureViewStage = new Stage();
        StackPane tmpEnlargedStructureViewStackPane = new StackPane();
        tmpEnlargedStructureViewStackPane.setStyle(
                "-fx-background-color: WHITE; " +
                        "-fx-effect: innershadow(gaussian, rgba(100, 100, 100, 0.9), " +
                        GuiDefinitions.ENLARGED_STRUCTURE_VIEW_INNER_SHADOW_WIDTH / 2 + ", 0, 0, " +
                        GuiDefinitions.ENLARGED_STRUCTURE_VIEW_INNER_SHADOW_WIDTH / 8 + ")"
        );
        Scene tmpScene = new Scene(tmpEnlargedStructureViewStackPane, GuiDefinitions.ENLARGED_STRUCTURE_VIEW_SCENE_INITIAL_WIDTH, GuiDefinitions.ENLARGED_STRUCTURE_VIEW_SCENE_INITIAL_HEIGHT);
        tmpEnlargedStructureViewStage.setScene(tmpScene);
        tmpEnlargedStructureViewStage.initModality(Modality.WINDOW_MODAL);
        tmpEnlargedStructureViewStage.initOwner(anOwnerStage);
        tmpEnlargedStructureViewStage.setTitle(Message.get("OverviewView.enlargedStructureView.title"));
        GuiUtil.addLogoIcon(tmpEnlargedStructureViewStage);
        tmpEnlargedStructureViewStage.setMinHeight(GuiDefinitions.ENLARGED_STRUCTURE_VIEW_MIN_HEIGHT_VALUE);
        tmpEnlargedStructureViewStage.setMinWidth(GuiDefinitions.ENLARGED_STRUCTURE_VIEW_MIN_WIDTH_VALUE);
        //generation of context menu for the options of copying the structure's image or SMILES String to the clipboard
        ContextMenu tmpContextMenu = new ContextMenu();
        //
        try {
            //depiction of the structure
            ImageView tmpStructureImage = new ImageView(DepictionUtil.depictImage(
                    aMoleculeDataModel.getAtomContainer(), 1.0,
                    GuiDefinitions.ENLARGED_STRUCTURE_VIEW_SCENE_INITIAL_WIDTH * GuiDefinitions.ENLARGED_STRUCTURE_VIEW_IMAGE_TO_STACK_PANE_SIZE_RATIO,
                    GuiDefinitions.ENLARGED_STRUCTURE_VIEW_SCENE_INITIAL_HEIGHT * GuiDefinitions.ENLARGED_STRUCTURE_VIEW_IMAGE_TO_STACK_PANE_SIZE_RATIO,
                    true, true
            ));
            tmpEnlargedStructureViewStackPane.getChildren().add(tmpStructureImage);
            //copy items of the structure context menu, without the "Enlarge Structure" item
            tmpContextMenu.getItems().addAll(GuiUtil.createStructureMenuItems(aMoleculeDataModel, anOwnerStage, false));
            //the context menu is registered on the pane so that it also opens on the white area around the structure
            tmpEnlargedStructureViewStackPane.setOnContextMenuRequested(event -> GuiUtil.showContextMenu(tmpContextMenu, tmpEnlargedStructureViewStackPane, event));
            //listener for size changes of the pane to fit the structure depiction to the pane size
            //note: no Platform.runLater() needed, the listener already runs on the JavaFX application thread, and the
            // pane's own size is already up to date when it changes
            ChangeListener<Number> tmpPaneResizeEventListener = (observable, oldValue, newValue) -> {
                tmpEnlargedStructureViewStackPane.getChildren().clear();
                try {
                    ImageView tmpUpdatedStructureImage = new ImageView(DepictionUtil.depictImage(aMoleculeDataModel.getAtomContainer(), 1.0,
                                    tmpEnlargedStructureViewStackPane.getWidth() * GuiDefinitions.ENLARGED_STRUCTURE_VIEW_IMAGE_TO_STACK_PANE_SIZE_RATIO,
                                    tmpEnlargedStructureViewStackPane.getHeight() * GuiDefinitions.ENLARGED_STRUCTURE_VIEW_IMAGE_TO_STACK_PANE_SIZE_RATIO,
                                    true, true
                            ));
                    tmpEnlargedStructureViewStackPane.getChildren().add(tmpUpdatedStructureImage);
                } catch (CDKException aCDKException) {
                    //logging and guiMessageAlert at issues with structure depiction
                    GuiUtil.LOGGER.log(Level.SEVERE, aCDKException.toString(), aCDKException);
                    GuiUtil.guiMessageAlert(
                            Alert.AlertType.WARNING,
                            Message.get("OverviewView.enlargedStructureView.issueWithStructureDepiction.title"),
                            Message.get("OverviewView.enlargedStructureView.issueWithStructureDepiction.header"),
                            Message.get("OverviewView.enlargedStructureView.issueWithStructureDepiction.text")
                    );
                    tmpEnlargedStructureViewStage.close();
                }
            };
            tmpEnlargedStructureViewStackPane.heightProperty().addListener(tmpPaneResizeEventListener);
            tmpEnlargedStructureViewStackPane.widthProperty().addListener(tmpPaneResizeEventListener);
            tmpEnlargedStructureViewStage.show();
        } catch (CDKException aCDKException) {
            //logging and guiMessageAlert at issues with structure depiction
            GuiUtil.LOGGER.log(Level.SEVERE, aCDKException.toString(), aCDKException);
            GuiUtil.guiMessageAlert(
                    Alert.AlertType.WARNING,
                    Message.get("OverviewView.enlargedStructureView.issueWithStructureDepiction.title"),
                    Message.get("OverviewView.enlargedStructureView.issueWithStructureDepiction.header"),
                    Message.get("OverviewView.enlargedStructureView.issueWithStructureDepiction.text")
            );
            tmpEnlargedStructureViewStage.close();
        }
    }
}
