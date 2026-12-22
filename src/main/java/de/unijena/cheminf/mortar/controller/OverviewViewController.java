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

package de.unijena.cheminf.mortar.controller;

import de.unijena.cheminf.mortar.configuration.IConfiguration;
import de.unijena.cheminf.mortar.gui.controls.CustomPaginationSkin;
import de.unijena.cheminf.mortar.gui.util.GuiDefinitions;
import de.unijena.cheminf.mortar.gui.util.GuiUtil;
import de.unijena.cheminf.mortar.gui.views.OverviewView;
import de.unijena.cheminf.mortar.message.Message;
import de.unijena.cheminf.mortar.model.data.FragmentDataModel;
import de.unijena.cheminf.mortar.model.data.MoleculeDataModel;
import de.unijena.cheminf.mortar.model.depict.DepictionUtil;
import de.unijena.cheminf.mortar.model.io.Exporter;
import de.unijena.cheminf.mortar.model.settings.SettingsContainer;
import de.unijena.cheminf.mortar.model.util.BasicDefinitions;
import de.unijena.cheminf.mortar.model.util.FileUtil;

import javafx.application.Platform;
import javafx.beans.property.Property;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.value.ChangeListener;
import javafx.concurrent.Task;
import javafx.embed.swing.SwingFXUtils;
import javafx.event.ActionEvent;
import javafx.event.Event;
import javafx.event.EventHandler;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Pagination;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Border;
import javafx.scene.layout.BorderStroke;
import javafx.scene.layout.BorderStrokeStyle;
import javafx.scene.layout.BorderWidths;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;

import org.openscience.cdk.exception.CDKException;
import org.openscience.cdk.interfaces.IAtomContainer;
import org.openscience.cdk.silent.SilentChemObjectBuilder;

import javax.imageio.ImageIO;

import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Controller class of the overview view.
 *
 * @author Samuel Behr
 * @author Jonas Schaub
 * @version 1.0.1.0
 */
public class OverviewViewController implements IViewToolController {
    //<editor-fold desc="Enum DataSources" defaultstate="collapsed">
    /**
     * Enum for different data sources whose data can be displayed in the overview view.
     */
    public enum DataSources {
        /**
         * Enum value for the molecules tab as data source.
         */
        MOLECULES_TAB,
        /**
         * Enum value for a fragments tab as data source.
         */
        FRAGMENTS_TAB,
        /**
         * Enum value for a parent molecules sample of a fragments tab as data source.
         */
        PARENT_MOLECULES_SAMPLE,
        /**
         * Enum value for an item of an items tab as data source.
         */
        ITEM_WITH_FRAGMENTS_SAMPLE;
    }
    //</editor-fold>
    //
    //<editor-fold desc="public static final class constants" defaultstate="collapsed">
    /**
     * View tool name for display in the GUI.
     */
    public static final String VIEW_TOOL_NAME_FOR_DISPLAY = Message.get("MainView.menuBar.viewsMenu.overviewViewMenuItem.text");
    /**
     * Width of grid lines of the structure grid pane in overview view.
     */
    public static final double OVERVIEW_VIEW_STRUCTURE_GRID_PANE_GRIDLINES_WIDTH = 8.0;
    /**
     * Minimum value for the width of structure images displayed in the overview view.
     */
    //see the height below; should be quadratic
    public static final double OVERVIEW_VIEW_STRUCTURE_IMAGE_MIN_WIDTH = BasicDefinitions.DEFAULT_IMAGE_TEXT_LABEL_HEIGHT * 2.0;
    /**
     * Minimum value for the height of structure images displayed in the overview view.
     */
    //to make sure the text label always fits in the image
    public static final double OVERVIEW_VIEW_STRUCTURE_IMAGE_MIN_HEIGHT = BasicDefinitions.DEFAULT_IMAGE_TEXT_LABEL_HEIGHT * 2.0;
    /**
     * Default value for columns of structure images per overview view page.
     */
    public static final int OVERVIEW_VIEW_STRUCTURE_GRID_PANE_COLUMNS_PER_PAGE_DEFAULT = 5;
    /**
     * Default value for rows of structure images per overview view page.
     */
    public static final int OVERVIEW_VIEW_STRUCTURE_GRID_PANE_ROWS_PER_PAGE_DEFAULT = 5;
    //</editor-fold>
    //
    //<editor-fold desc="private static final class constants" defaultstate="collapsed">
    /**
     * Logger of this class.
     */
    private static final Logger LOGGER = Logger.getLogger(OverviewViewController.class.getName());
    /**
     * Decimal format for fragment frequencies in the display.
     */
    private static final String FRAGMENT_FREQUENCIES_DECIMAL_FORMAT = "#.##";
    //</editor-fold>
    //
    //<editor-fold desc="private final class constants" defaultstate="collapsed">
    /**
     * Configuration class to read resource file paths from.
     */
    private final IConfiguration configuration;
    /**
     * Settings container class to get settings like the recent directory path from.
     */
    private final SettingsContainer settingsContainer;
    /**
     * Integer property that holds the number of rows of structure images to be displayed per page.
     */
    private final SimpleIntegerProperty rowsPerPageSetting;
    /**
     * Integer property that holds the number of columns of structure images to be displayed per page.
     */
    private final SimpleIntegerProperty columnsPerPageSetting;
    /**
     * All settings of this view tool, encapsulated in JavaFX properties for binding in GUI and persistence.
     */
    private final List<Property<?>> settings;
    //</editor-fold>
    //
    //<editor-fold desc="private class variables" defaultstate="collapsed">
    /**
     * Main stage object of the application.
     */
    private Stage mainStage;
    /**
     * Stage of the overview view.
     */
    private Stage overviewViewStage;
    /**
     * OverviewView instance of the class.
     */
    private OverviewView overviewView;
    /**
     * Title of the overviewViewStage.
     */
    private String overviewViewTitle;
    /**
     * Source of the data to be displayed in the overview view.
     */
    private DataSources dataSource;
    /**
     * List of MoleculeDataModels to be displayed in the overview view.
     */
    private List<MoleculeDataModel> moleculeDataModelList;
    /**
     * Integer value that holds the MoleculeDataModelList index of the structure that has been the target of the latest
     * left or right mouse click on an image view in the overview view. (Workaround for cells not being selectable in a
     * GridPane.)
     */
    private int cachedIndexOfStructureInMoleculeDataModelList;
    /**
     * Boolean value that defines whether the structure images should be generated and shown when a new overview view
     * page is created. This variable helps to avoid issues with the creation of the initial pagination page and
     * needs to be set to false at start.
     */
    private boolean createStructureImages;
    /**
     * Boolean value saying whether the option to show a specific structure in the main view via double-click or context menu
     * should be available. The value depends on the given data source.
     */
    private boolean withShowInMainViewOption;
    /**
     * Boolean value saying whether the first structure in the overview should be highlighted, e.g. because it is
     * a fragment and all other structures are its parents or because it is the parent structure and all other structures
     * are its fragments.
     */
    private boolean withFirstStructureHighlight;
    /**
     * Boolean value whether an event to return to a specific structure in the MainView occurred.
     */
    private boolean returnToStructureEventOccurred;
    /**
     * Context menu for the structure images.
     */
    private ContextMenu structureContextMenu;
    /**
     * Scheduled thread pool executor for scheduling the task of single-click events.
     */
    private ScheduledThreadPoolExecutor scheduledThreadPoolExecutor;
    /**
     * Scheduled future for scheduling the task of single-click events.
     */
    private ScheduledFuture<?> scheduledFuture;
    /**
     * Boolean value to distinguish between drag and mouse click events.
     */
    private boolean dragFlag;
    //</editor-fold>
    //
    //<editor-fold desc="Constructor" defaultstate="collapsed">
    /**
     * Constructor, initialises all settings with their default values. Does *not* open the view.
     *
     * @param aConfiguration configuration instance to read resource file paths from
     * @param aSettingsContainer settings container instance to get settings like the recent directory path from
     */
    public OverviewViewController(IConfiguration aConfiguration, SettingsContainer aSettingsContainer) {
        Objects.requireNonNull(aConfiguration, "MORTAR configuration instance is null, this should never happen!");
        Objects.requireNonNull(aSettingsContainer, "Settings container instance is null, this should never happen!");
        this.configuration = aConfiguration;
        this.settingsContainer = aSettingsContainer;
        this.settings = new ArrayList<>(2);
        this.rowsPerPageSetting = new SimpleIntegerProperty(this,
                //the name could be displayed but is not used for that currently
                Message.get("OverviewView.rowsPerPageSetting.name"),
                OverviewViewController.OVERVIEW_VIEW_STRUCTURE_GRID_PANE_ROWS_PER_PAGE_DEFAULT) {
            @Override
            public void set(int newValue) throws NullPointerException, IllegalArgumentException {
                super.set(newValue);
                //value transferred to GUI in initializeAndShowOverviewView()
                //value updated in applyChangeOfGridConfiguration()
            }
        };
        this.settings.add(this.rowsPerPageSetting);
        this.columnsPerPageSetting = new SimpleIntegerProperty(this,
                //the name could be displayed but is not used for that currently
                Message.get("OverviewView.columnsPerPageSetting.name"),
                OverviewViewController.OVERVIEW_VIEW_STRUCTURE_GRID_PANE_COLUMNS_PER_PAGE_DEFAULT) {
            @Override
            public void set(int newValue) throws NullPointerException, IllegalArgumentException {
                super.set(newValue);
                //value transferred to GUI in initializeAndShowOverviewView()
                //value updated in applyChangeOfGridConfiguration()
            }
        };
        this.settings.add(this.columnsPerPageSetting);
        //creating an empty structureGridPane at first by setting createStructureImages to false
        this.createStructureImages = false;
        //initializing the cached index with -1 as marker whether the value has been changed
        this.cachedIndexOfStructureInMoleculeDataModelList = -1;
        this.returnToStructureEventOccurred = false;
        this.scheduledThreadPoolExecutor = new ScheduledThreadPoolExecutor(1);
        this.scheduledThreadPoolExecutor.setRemoveOnCancelPolicy(true);
        this.dragFlag = false;
    }
    //</editor-fold>
    //
    //<editor-fold desc="public properties" defaultstate="collapsed">
    /**
     * Returns the index of the structure in the MoleculeDataModelList that has been the latest target to a left- or
     * right-click on its image view if an event to return to a specific structure in the main view occurred; else -1
     * is returned.
     *
     * @return Integer value of the cached index of structure or -1
     */
    public int getCachedIndexOfStructureInMoleculeDataModelList() {
        if (!this.returnToStructureEventOccurred) {
            return -1;
        }
        return this.cachedIndexOfStructureInMoleculeDataModelList;
    }
    /**
     * Resets the index of the structure in the given molecules list cache that the view was supposed to jump to at
     * closing the overview view.
     */
    public void resetCachedIndexOfStructureInMoleculeDataModelList() {
        this.returnToStructureEventOccurred = false;
        this.cachedIndexOfStructureInMoleculeDataModelList = -1;
    }
    //</editor-fold>
    //
    //<editor-fold desc="public methods">
    //<editor-fold desc="public methods inherited from IViewToolController" defaultstate="collapsed">
    /**
     * {@inheritDoc}
     *
     * <p>
     *     For the overview view, settings can be configured via the properties only(!) between instantiating the object and
     *     opening the view using .initializeAndShowOverviewView().
     * </p>
     */
    @Override
    public List<Property<?>> settingsProperties() {
        //note: see comments in constructor for how the setting values are transferred in both directions (GUI <-> Properties)
        return this.settings;
    }
    @Override
    public String getViewToolNameForDisplay() {
        return OverviewViewController.VIEW_TOOL_NAME_FOR_DISPLAY;
    }
    /**
     * {@inheritDoc}
     *
     * <p>
     *     Note: For the overview view, the settings will only be updated in the GUI when the view is reopened!
     * </p>
     */
    @Override
    public void restoreDefaultSettings() {
        this.rowsPerPageSetting.set(OverviewViewController.OVERVIEW_VIEW_STRUCTURE_GRID_PANE_ROWS_PER_PAGE_DEFAULT);
        this.columnsPerPageSetting.set(OverviewViewController.OVERVIEW_VIEW_STRUCTURE_GRID_PANE_COLUMNS_PER_PAGE_DEFAULT);
    }
    @Override
    public boolean canBeUsedOnTab(TabNames aTabNameEnumConstant) {
        return switch (aTabNameEnumConstant) {
            case TabNames.MOLECULES, TabNames.FRAGMENTS -> true;
            default -> false;
        };
    }
    //</editor-fold>
    /**
     * Initializes and opens the overview view.
     *
     * @param aMainStage Stage that is to be the owner of the overview view's stage
     * @param aDataSource Source of the data to be shown in the overview view
     * @param aTabName String containing the name of the tab that's content is to be shown in the overview view
     * @param aMoleculeDataModelList List of MoleculeDataModel instances
     * @throws NullPointerException if one of the parameters is null; aTabName is allowed to be null if the value of aDataSource is
     *         PARENT_MOLECULES_SAMPLE or ITEM_WITH_FRAGMENTS_SAMPLE
     */
    public void initializeAndShowOverviewView(
            Stage aMainStage,
            DataSources aDataSource,
            String aTabName,
            List<MoleculeDataModel> aMoleculeDataModelList)
            throws NullPointerException {
        //<editor-fold desc="checks" defaultstate="collapsed">
        Objects.requireNonNull(aMainStage, "aMainStage (instance of Stage) is null");
        Objects.requireNonNull(aDataSource, "aDataSource (enum value of DataSources) is null");
        Objects.requireNonNull(aMoleculeDataModelList, "aMoleculeDataModelList (list of MoleculeDataModel instances) is null");
        //</editor-fold>
        switch (aDataSource) {
            case DataSources.MOLECULES_TAB, DataSources.FRAGMENTS_TAB -> {
                Objects.requireNonNull(aTabName, "aTabName (instance of String) is null");
                if (aTabName.isBlank()) {
                    OverviewViewController.LOGGER.log(Level.WARNING, "aTabName (instance of String) is blank");
                }
                this.overviewViewTitle = aTabName + " - " + Message.get("OverviewView.nameOfView") +
                        " - " + aMoleculeDataModelList.size() + " " +
                        Message.get((aDataSource == DataSources.MOLECULES_TAB
                                ? "OverviewView.titleOfView.molecule" : "OverviewView.titleOfView.fragment")
                                + (aMoleculeDataModelList.size() != 1 ? "s" : ""));
                this.withShowInMainViewOption = true;
                this.withFirstStructureHighlight = false;
            }
            case DataSources.PARENT_MOLECULES_SAMPLE -> {
                this.overviewViewTitle = Message.get("OverviewView.titleOfDataSource.parentMolecules") +
                        " - " + Message.get("OverviewView.nameOfView") +
                        " - " + (aMoleculeDataModelList.size() - 1) +  " " +
                        Message.get(((aMoleculeDataModelList.size() - 1 == 1) ? "OverviewView.titleOfView.molecule"
                                : "OverviewView.titleOfView.molecules"));
                this.withShowInMainViewOption = false;
                this.withFirstStructureHighlight = true;
            }
            case DataSources.ITEM_WITH_FRAGMENTS_SAMPLE -> {
                this.overviewViewTitle = Message.get("OverviewView.titleOfDataSource.itemsTab") +
                        " - " + Message.get("OverviewView.nameOfView") +
                        " - " + (aMoleculeDataModelList.size() - 1) + " " +
                        Message.get(((aMoleculeDataModelList.size() - 1 == 1) ? "OverviewView.titleOfView.fragment"
                                : "OverviewView.titleOfView.fragments"));
                this.withShowInMainViewOption = false;
                this.withFirstStructureHighlight = true;
            }
            default -> {
                this.setOverviewViewTitleForDefaultDataSource(aTabName, aMoleculeDataModelList.size());
            }
        }
        this.mainStage = aMainStage;
        this.dataSource = aDataSource;
        this.moleculeDataModelList = aMoleculeDataModelList;
        if (this.overviewView == null) {
            this.overviewView = new OverviewView(this.columnsPerPageSetting.get(), this.rowsPerPageSetting.get());
        }
        this.overviewViewStage = new Stage();
        Scene tmpScene = new Scene(this.overviewView, GuiDefinitions.GUI_MAIN_VIEW_WIDTH_VALUE,
                GuiDefinitions.GUI_MAIN_VIEW_HEIGHT_VALUE);
        this.overviewViewStage.setScene(tmpScene);
        this.overviewViewStage.initModality(Modality.WINDOW_MODAL);
        this.overviewViewStage.initOwner(this.mainStage);
        this.overviewViewStage.setTitle(this.overviewViewTitle);
        String tmpIconURL = this.getClass().getClassLoader().getResource(
                this.configuration.getProperty("mortar.imagesFolder")
                        + this.configuration.getProperty("mortar.logo.icon.name")).toExternalForm();
        this.overviewViewStage.getIcons().add(new Image(tmpIconURL));
        this.overviewViewStage.setMinHeight(GuiDefinitions.GUI_MAIN_VIEW_HEIGHT_VALUE);
        this.overviewViewStage.setMinWidth(GuiDefinitions.GUI_MAIN_VIEW_WIDTH_VALUE);
        //
        int tmpPageCount = this.moleculeDataModelList.size() / (this.rowsPerPageSetting.get() * this.columnsPerPageSetting.get());
        if (this.moleculeDataModelList.size() % (this.rowsPerPageSetting.get() * this.columnsPerPageSetting.get()) > 0) {
            tmpPageCount++;
        }
        if (this.moleculeDataModelList.isEmpty()) {
            tmpPageCount = 1;
        }
        Pagination tmpPagination = new Pagination(tmpPageCount, 0);
        tmpPagination.setSkin(new CustomPaginationSkin(tmpPagination));
        tmpPagination.setPageFactory(aPageIndex -> this.createOverviewViewPage(aPageIndex,
                this.rowsPerPageSetting.get(), this.columnsPerPageSetting.get()));
        VBox.setVgrow(tmpPagination, Priority.ALWAYS);
        HBox.setHgrow(tmpPagination, Priority.ALWAYS);
        this.overviewView.addPaginationToMainGridPane(tmpPagination);
        this.overviewView.addBottomLeftHBoxToMainGridPane();
        this.overviewView.addBottomRightHBoxToMainGridPane();
        //
        this.structureContextMenu = new ContextMenu();
        //
        this.addListeners();
        //
        this.overviewViewStage.showAndWait();
    }
    //</editor-fold>
    //
    //<editor-fold desc="private methods" dafaultstate="collapsed">
    /**
     * Sets overview view name to given tab name plus number of given molecules and sets option to jump to molecules
     * in main view to false.
     *
     * @param aMoleculeDataModelListSize number of molecules in the overview view
     * @param aTabName given title for the overview view, derived from the tab name where it was opened
     * @throws NullPointerException if tab name is null
     */
    private void setOverviewViewTitleForDefaultDataSource(String aTabName, int aMoleculeDataModelListSize)
            throws NullPointerException {
        Objects.requireNonNull(aTabName, "aTabName (instance of String) is null");
        if (aTabName.isBlank()) {
            OverviewViewController.LOGGER.log(Level.WARNING, "aTabName (instance of String) is blank");
        }
        this.overviewViewTitle = aTabName +
                " - " + Message.get("OverviewView.nameOfView") +
                " - " + (aMoleculeDataModelListSize - 1) + " " +
                Message.get(((aMoleculeDataModelListSize - 1 == 1) ? "OverviewView.titleOfView.molecule"
                        : "OverviewView.titleOfView.molecules"));
        this.withShowInMainViewOption = false;
        this.withFirstStructureHighlight = false;
    }
    /**
     * Adds listeners and event handlers to elements of the overview view.
     */
    private void addListeners() {
        //listener for resize events
        ChangeListener<Number> tmpStageSizeListener = (observable, oldValue, newValue) -> Platform.runLater(() -> this.createOverviewViewPage(this.overviewView.getPagination().getCurrentPageIndex(),
                this.rowsPerPageSetting.get(), this.columnsPerPageSetting.get()));
        this.overviewViewStage.heightProperty().addListener(tmpStageSizeListener);
        this.overviewViewStage.widthProperty().addListener(tmpStageSizeListener);
        //
        //event handler for window close requests
        this.overviewViewStage.addEventFilter(WindowEvent.WINDOW_CLOSE_REQUEST, event -> this.closeOverviewViewEvent());
        //
        //close button listener
        this.overviewView.getCloseButton().setOnAction(actionEvent -> this.closeOverviewViewEvent());
        //
        //screenshot button listener
        this.overviewView.getScreenshotButton().setOnAction(actionEvent -> this.takeScreenshotOfStructureGridPane());
        //
        //SVG button listener
        this.overviewView.getSvgButton().setOnAction(actionEvent -> this.saveStructureGridPaneAsSvg());
        //
        //listener to distinguish a drag from a click event (on the image views)
        /*
         * The following block of code was inspired by a post of the user "mipa" of the stackoverflow community;
         * link to their answer / comment: https://stackoverflow.com/a/36245807 (2022_12_01; 12:00 GMT)
         */
        this.overviewView.getStructureGridPane().setOnMouseDragged(aMouseEvent -> {
            if (aMouseEvent.getButton().equals(MouseButton.PRIMARY)) {
                this.dragFlag = true;
            }
        });
        //
        //listener to handle single- and double-click events (on the image views)
        /*
         * The following block of code was inspired by a post of the user "mipa" of the stackoverflow community;
         * link to their answer / comment: https://stackoverflow.com/a/36245807 (2022_12_01; 12:00 GMT)
         */
        this.overviewView.getStructureGridPane().setOnMouseClicked(aMouseEvent -> {
            if (aMouseEvent.getButton().equals(MouseButton.PRIMARY)
                    && (aMouseEvent.getTarget().getClass().equals(ImageView.class)
                            || (aMouseEvent.getTarget().getClass().equals(StackPane.class)
                                    && this.getIndexOfStructureInMoleculeDataModelList(aMouseEvent) == 0))) {
                if (!this.dragFlag) {
                    if (aMouseEvent.getClickCount() == 1) {
                        //caching the index of the MoleculeDataModel that corresponds to the content of the
                        // event's source; equivalent to the structure's grid pane cell being selected
                        this.cachedIndexOfStructureInMoleculeDataModelList = this.getIndexOfStructureInMoleculeDataModelList(aMouseEvent);
                        //ensure that there is no single-click action scheduled yet
                        if (this.scheduledFuture == null || this.scheduledFuture.isDone()) {
                            //scheduled single-click action
                            this.scheduledFuture = this.scheduledThreadPoolExecutor.schedule(
                                    //Platform runLater enables this method call in a separate thread
                                    () -> Platform.runLater(() ->
                                            GuiUtil.showEnlargedStructureView(
                                                    this.moleculeDataModelList.get(this.cachedIndexOfStructureInMoleculeDataModelList),
                                                    this.overviewViewStage
                                            )
                                    ),
                                    GuiDefinitions.DOUBLE_CLICK_DELAY,
                                    TimeUnit.MILLISECONDS
                            );
                        }
                    } else if (aMouseEvent.getClickCount() > 1
                                && this.scheduledFuture != null
                                && !this.scheduledFuture.isCancelled()
                                && !this.scheduledFuture.isDone()) {
                        //terminating the scheduled single-click action
                        this.scheduledFuture.cancel(false);
                        //check whether it is the same structure
                        if (this.getIndexOfStructureInMoleculeDataModelList(aMouseEvent)
                                == this.cachedIndexOfStructureInMoleculeDataModelList
                                && (this.withShowInMainViewOption)) {
                            this.returnToStructureEventOccurred = true;
                            this.closeOverviewViewEvent();
                        }
                    }
                }
                this.dragFlag = false;
            }
        });
        //
        //listener for context menu requests (on the image views)
        this.overviewView.getStructureGridPane().setOnContextMenuRequested(aContextMenuRequest -> {
            if (aContextMenuRequest.getTarget().getClass().equals(ImageView.class)
                    || (aContextMenuRequest.getTarget().getClass().equals(StackPane.class)
                            && this.getIndexOfStructureInMoleculeDataModelList(aContextMenuRequest) == 0)) {
                if (this.scheduledFuture != null && !this.scheduledFuture.isCancelled() && !this.scheduledFuture.isDone()) {
                    this.scheduledFuture.cancel(false);
                }
                //caching the index of the MoleculeDataModel that corresponds to the content of the
                // event's source; equivalent to the structure's grid pane cell being selected
                this.cachedIndexOfStructureInMoleculeDataModelList
                        = this.getIndexOfStructureInMoleculeDataModelList(aContextMenuRequest);
                if (this.cachedIndexOfStructureInMoleculeDataModelList < 0
                        || this.cachedIndexOfStructureInMoleculeDataModelList >= this.moleculeDataModelList.size()) {
                    return;
                }
                MoleculeDataModel tmpMolecule = this.moleculeDataModelList.get(this.cachedIndexOfStructureInMoleculeDataModelList);
                this.structureContextMenu.getItems().setAll(this.createStructureContextMenuItems(tmpMolecule));
                GuiUtil.showContextMenu(this.structureContextMenu, (Node) aContextMenuRequest.getTarget(), aContextMenuRequest);
            }
        });
        //
        //apply new grid configuration event handler
        EventHandler<ActionEvent> tmpApplyNewGridConfigurationEventHandler = actionEvent -> this.applyChangeOfGridConfiguration(false);
        //listeners for apply new grid configuration events
        this.overviewView.getApplyButton().setOnAction(tmpApplyNewGridConfigurationEventHandler);
        this.overviewView.getColumnsPerPageTextField().setOnAction(tmpApplyNewGridConfigurationEventHandler);
        this.overviewView.getRowsPerPageTextField().setOnAction(tmpApplyNewGridConfigurationEventHandler);
        //
        //default button listener
        this.overviewView.getDefaultButton().setOnAction(actionEvent -> this.applyChangeOfGridConfiguration(true));
        //
        //focused property change listener for columns per page text field
        this.overviewView.getColumnsPerPageTextField().focusedProperty().addListener((observable, oldValue, newValue) -> {
            if (Boolean.FALSE.equals(newValue) && (this.overviewView.getColumnsPerPageTextField().getText().isBlank()
                        || Integer.parseInt(this.overviewView.getColumnsPerPageTextField().getText()) == 0)) {
                this.overviewView.getColumnsPerPageTextField().setText(Integer.toString(this.columnsPerPageSetting.get()));
            }
        });
        //focused property change listener for rows per page text field
        this.overviewView.getRowsPerPageTextField().focusedProperty().addListener((observable, oldValue, newValue) -> {
            if (Boolean.FALSE.equals(newValue) && (this.overviewView.getRowsPerPageTextField().getText().isBlank()
                        || Integer.parseInt(this.overviewView.getRowsPerPageTextField().getText()) == 0)) {
                this.overviewView.getRowsPerPageTextField().setText(Integer.toString(this.rowsPerPageSetting.get()));
            }
        });
        //
        //change listener for resetting not applied text field entries when switching pagination page
        this.overviewView.getPagination().currentPageIndexProperty().addListener((observable, oldValue, newValue) -> {
            if (!this.overviewView.getColumnsPerPageTextField().getText()
                    .equals(Integer.toString(this.columnsPerPageSetting.get()))) {
                this.overviewView.getColumnsPerPageTextField().setText(Integer.toString(this.columnsPerPageSetting.get()));
            }
            if (!this.overviewView.getRowsPerPageTextField().getText()
                    .equals(Integer.toString(this.rowsPerPageSetting.get()))) {
                this.overviewView.getRowsPerPageTextField().setText(Integer.toString(this.rowsPerPageSetting.get()));
            }
        });
        //
        //event handlers for controlling the pagination via keys
        this.overviewViewStage.getScene().addEventHandler(KeyEvent.KEY_PRESSED, keyEvent -> {
            Pagination tmpPagination = this.overviewView.getPagination();
            if (GuiDefinitions.KEY_CODE_LAST_PAGE.match(keyEvent) || keyEvent.getCode() == KeyCode.END) {
                tmpPagination.setCurrentPageIndex(tmpPagination.getPageCount() - 1);
                keyEvent.consume();
            }
            else if (GuiDefinitions.KEY_CODE_FIRST_PAGE.match(keyEvent) || keyEvent.getCode() == KeyCode.HOME) {
                tmpPagination.setCurrentPageIndex(0);
                keyEvent.consume();
            }
            else if (keyEvent.getCode() == KeyCode.RIGHT || keyEvent.getCode() == KeyCode.PAGE_UP) {
                tmpPagination.setCurrentPageIndex(tmpPagination.getCurrentPageIndex() + 1);
                keyEvent.consume();
            }
            else if (keyEvent.getCode() == KeyCode.LEFT || keyEvent.getCode() == KeyCode.PAGE_DOWN) {
                tmpPagination.setCurrentPageIndex(tmpPagination.getCurrentPageIndex() - 1);
                keyEvent.consume();
            }
        });
    }
    //
    /**
     * Closes the overview view window.
     * Shuts down the scheduled thread pool executor and resets the cached structure list index to -1 if no event for
     * returning to a specified structure occurred.
     */
    private void closeOverviewViewEvent() {
        if (!this.returnToStructureEventOccurred) {
            this.resetCachedIndexOfStructureInMoleculeDataModelList();
        }
        //else: this.cachedIndexOfStructureInMoleculeDataModelList and this.returnToStructureEventOccurred are reset
        // separately in resetCachedIndexOfStructureInMoleculeDataModelList()
        this.overviewViewStage.close();
        this.clearGUICachesAtClosing();
    }
    //
    /**
     * Discards all GUI variable values for when the view is closed.
     */
    private void clearGUICachesAtClosing() {
        this.mainStage = null;
        //note: must have been closed before
        this.overviewViewStage = null;
        this.overviewView = null;
        this.overviewViewTitle = null;
        this.dataSource = null;
        this.moleculeDataModelList = null;
        this.createStructureImages = false;
        this.withShowInMainViewOption = false;
        this.withFirstStructureHighlight = false;
        if (!this.returnToStructureEventOccurred) {
            this.resetCachedIndexOfStructureInMoleculeDataModelList();
        }
        //else: this.cachedIndexOfStructureInMoleculeDataModelList and this.returnToStructureEventOccurred are reset
        // separately in resetCachedIndexOfStructureInMoleculeDataModelList()
        this.structureContextMenu = null;
        this.scheduledThreadPoolExecutor.shutdown();
        this.scheduledThreadPoolExecutor = new ScheduledThreadPoolExecutor(1);
        this.scheduledThreadPoolExecutor.setRemoveOnCancelPolicy(true);
        this.dragFlag = false;
    }
    //
    /**
     * Takes a snapshot of the structure grid pane, opens a save-file dialog, and writes the snapshot as a PNG file to
     * the location chosen by the user. The snapshot is taken on the JavaFX application thread, the PNG encoding and
     * writing run in the background, see {@link #startImageWriteThread(File, IImageFileWriter, String)}. The snapshot
     * has the logical size of the grid also on HiDPI screens, because the structure images in the grid are bitmaps of
     * that size; a larger snapshot would only upsample them. The SVG export gives sharp structures.
     */
    private void takeScreenshotOfStructureGridPane() {
        String tmpMessageKeyPrefix = "OverviewView.screenshotButton";
        File tmpFile = this.chooseOverviewImageFile(Exporter.FileExtension.PNG, tmpMessageKeyPrefix);
        if (tmpFile == null) {
            return;
        }
        WritableImage tmpSnapshot;
        try {
            tmpSnapshot = this.overviewView.getStructureGridPane().snapshot(null, null);
        } catch (RuntimeException | OutOfMemoryError anError) {
            // taken before the button is disabled, so a failed snapshot cannot leave it disabled
            OverviewViewController.LOGGER.log(Level.SEVERE, anError.toString(), anError);
            GuiUtil.guiExceptionAlert(
                    Message.get(tmpMessageKeyPrefix + ".error.title"),
                    Message.get(tmpMessageKeyPrefix + ".error.header"),
                    Message.get(tmpMessageKeyPrefix + ".error.text"),
                    (anError instanceof Exception anException) ? anException : new RuntimeException(anError));
            return;
        }
        this.startImageWriteThread(
                tmpFile,
                aFile -> ImageIO.write(SwingFXUtils.fromFXImage(tmpSnapshot, null), "png", aFile),
                tmpMessageKeyPrefix);
    }
    //
    /**
     * Opens a save-file dialog and saves the structures of the current page as an SVG file drawn by CDK, i.e. as a
     * vector image instead of a screenshot. The structures are drawn as a grid with the columns per page setting as
     * number of columns and the same bond length in all structures. In the fragments overview, each structure gets
     * its molecule frequency and percentage as title, like on screen. In the parent structures and item overviews,
     * the first structure, which is highlighted on screen, gets a title saying what it is. A structure that cannot be
     * depicted is left empty with an error title. Depiction and writing run in the background, see
     * {@link #startImageWriteThread(File, IImageFileWriter, String)}.
     */
    private void saveStructureGridPaneAsSvg() {
        int tmpStructuresPerPage = this.rowsPerPageSetting.get() * this.columnsPerPageSetting.get();
        int tmpFromIndex = this.overviewView.getPagination().getCurrentPageIndex() * tmpStructuresPerPage;
        int tmpToIndex = Math.min(tmpFromIndex + tmpStructuresPerPage, this.moleculeDataModelList.size());
        if (tmpFromIndex >= tmpToIndex) {
            return;
        }
        String tmpMessageKeyPrefix = "OverviewView.svgButton";
        File tmpFile = this.chooseOverviewImageFile(Exporter.FileExtension.SVG, tmpMessageKeyPrefix);
        if (tmpFile == null) {
            return;
        }
        //copied on the FX thread, the background thread only reads the copy
        final List<MoleculeDataModel> tmpPageMoleculeList = new ArrayList<>(this.moleculeDataModelList.subList(tmpFromIndex, tmpToIndex));
        final boolean tmpWithFrequencyTitles = this.dataSource == DataSources.FRAGMENTS_TAB;
        //the highlighted first structure of the whole list, only on the first page
        final String tmpHighlightTitle = this.withFirstStructureHighlight && tmpFromIndex == 0
                ? Message.get(this.dataSource == DataSources.PARENT_MOLECULES_SAMPLE
                        ? "OverviewView.svgButton.highlightTitle.parentMolecules"
                        : "OverviewView.svgButton.highlightTitle.itemsTab")
                : null;
        final int tmpColumnCount = this.columnsPerPageSetting.get();
        this.startImageWriteThread(
                tmpFile,
                aFile -> {
                    DecimalFormat tmpDecimalFormat = new DecimalFormat(OverviewViewController.FRAGMENT_FREQUENCIES_DECIMAL_FORMAT,
                            new DecimalFormatSymbols(Locale.getDefault()));
                    List<IAtomContainer> tmpAtomContainerList = new ArrayList<>(tmpPageMoleculeList.size());
                    List<String> tmpTitleList = new ArrayList<>(tmpPageMoleculeList.size());
                    for (int i = 0; i < tmpPageMoleculeList.size(); i++) {
                        MoleculeDataModel tmpMoleculeDataModel = tmpPageMoleculeList.get(i);
                        IAtomContainer tmpAtomContainer;
                        String tmpTitle;
                        //both are determined before either is added, so that the two lists stay in step
                        try {
                            tmpAtomContainer = tmpMoleculeDataModel.getAtomContainer();
                            if (i == 0 && tmpHighlightTitle != null) {
                                tmpTitle = tmpHighlightTitle;
                            } else if (tmpWithFrequencyTitles && tmpMoleculeDataModel instanceof FragmentDataModel tmpFragment) {
                                tmpTitle = OverviewViewController.getFragmentFrequencyLabel(tmpFragment, tmpDecimalFormat);
                            } else {
                                tmpTitle = "";
                            }
                        } catch (CDKException | NullPointerException anException) {
                            OverviewViewController.LOGGER.log(Level.WARNING, anException.toString(), anException);
                            tmpAtomContainer = SilentChemObjectBuilder.getInstance().newAtomContainer();
                            tmpTitle = Message.get("OverviewView.ErrorLabel.text");
                        }
                        tmpAtomContainerList.add(tmpAtomContainer);
                        tmpTitleList.add(tmpTitle);
                    }
                    String tmpSvg = DepictionUtil.depictSvgGrid(tmpAtomContainerList, tmpTitleList, tmpColumnCount);
                    Files.writeString(aFile.toPath(), tmpSvg, StandardCharsets.UTF_8);
                },
                tmpMessageKeyPrefix);
    }
    //
    /**
     * Opens a save-file dialog for an image of the overview with the given extension, in the recent directory and
     * with the overview title as initial file name, and returns the chosen file. The extension is appended if the
     * user did not type it, asking before an existing file is overwritten. The recent directory is updated.
     *
     * @param anExtension file extension of the image
     * @param aMessageKeyPrefix prefix of the message keys of the export, e.g. "OverviewView.svgButton"
     * @return the file to write to, or null if the user canceled
     */
    private File chooseOverviewImageFile(Exporter.FileExtension anExtension, String aMessageKeyPrefix) {
        File tmpRecentDirectory = new File(this.settingsContainer.getRecentDirectoryPathSetting());
        if (!tmpRecentDirectory.isDirectory()) {
            tmpRecentDirectory = new File(SettingsContainer.RECENT_DIRECTORY_PATH_SETTING_DEFAULT);
            this.settingsContainer.setRecentDirectoryPathSetting(SettingsContainer.RECENT_DIRECTORY_PATH_SETTING_DEFAULT);
            OverviewViewController.LOGGER.log(Level.INFO, "Recent directory could not be read, resetting to default.");
        }
        //get the title of the overview without the number of molecules for the initial file name
        String tmpBaseName = this.overviewViewTitle;
        int tmpLastSeparatorIndex = tmpBaseName.lastIndexOf(" - ");
        if (tmpLastSeparatorIndex > 0) {
            tmpBaseName = tmpBaseName.substring(0, tmpLastSeparatorIndex);
        }
        tmpBaseName = tmpBaseName.replaceAll("\\s+", "").trim();
        if (tmpBaseName.isEmpty()) {
            tmpBaseName = "Overview_Screenshot";
        } else {
            tmpBaseName = FileUtil.replaceIllegalFileNameCharacters(tmpBaseName, "_");
        }
        String tmpNonExistingFilePath = FileUtil.getNonExistingFilePath(
                tmpRecentDirectory + File.separator + tmpBaseName,
                anExtension.toString());
        FileChooser tmpFileChooser = new FileChooser();
        tmpFileChooser.setTitle(Message.get(aMessageKeyPrefix + ".fileChooser.title"));
        tmpFileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(anExtension.toString().substring(1).toUpperCase(Locale.ROOT), "*" + anExtension)
        );
        tmpFileChooser.setInitialDirectory(tmpRecentDirectory);
        tmpFileChooser.setInitialFileName(tmpNonExistingFilePath.substring(
                tmpNonExistingFilePath.lastIndexOf(File.separator) + 1));
        File tmpFile = GuiUtil.appendExtensionAndConfirmOverwrite(
                tmpFileChooser.showSaveDialog(this.overviewViewStage), anExtension.toString());
        if (tmpFile != null) {
            this.settingsContainer.setRecentDirectoryPathSetting(tmpFile.getParent() + File.separator);
        }
        return tmpFile;
    }
    //
    /**
     * Returns the frequency label shown below a fragment in the fragments overview: its molecule frequency and
     * molecule percentage.
     *
     * @param aFragment fragment
     * @param aDecimalFormat format of the percentage
     * @return frequency label, e.g. "12 (3.45%)"
     */
    private static String getFragmentFrequencyLabel(FragmentDataModel aFragment, DecimalFormat aDecimalFormat) {
        //note: we could make it configurable to use the molecule freq. or fragment freq.
        return aFragment.getMoleculeFrequency()
                + " ("
                // getMoleculePercentage() returns a decimal fraction (e.g. 0.25 for 25%),
                // so multiply by 100 to convert it to a percentage value for display
                + aDecimalFormat.format(aFragment.getMoleculePercentage() * 100)
                + "%)";
    }
    //
    /**
     * Writes an image file of the overview in a background daemon thread, so that depiction, encoding and disk I/O
     * do not block the JavaFX application thread. The screenshot and SVG buttons are both disabled while the file is
     * written, so that two writes cannot run at the same time, e.g. to the same file. On
     * success, an information alert with the file path is shown; on failure, the exception is logged and an
     * exception alert is shown. Both alerts take their texts from the message keys with the given prefix.
     * <p>
     *     The callbacks run on the JavaFX application thread. They use the buttons and stage captured here, not the
     *     fields, because {@code clearGUICachesAtClosing()} nulls {@code this.overviewView} and
     *     {@code this.overviewViewStage} when the window is closed during the write; the buttons are only re-enabled
     *     if the window is still showing.
     * </p>
     *
     * @param aDestinationFile the file to write to
     * @param aWriter writes the image to the given file; called on the background thread
     * @param aMessageKeyPrefix prefix of the message keys of the export, e.g. "OverviewView.svgButton"
     */
    private void startImageWriteThread(
            File aDestinationFile,
            IImageFileWriter aWriter,
            String aMessageKeyPrefix
    ) {
        final Stage tmpCapturedStage = this.overviewViewStage;
        final List<Button> tmpExportButtons = List.of(this.overviewView.getScreenshotButton(), this.overviewView.getSvgButton());
        Task<Void> tmpWriteTask = new Task<>() {
            @Override
            protected Void call() throws Exception {
                aWriter.write(aDestinationFile);
                return null;
            }
        };
        tmpWriteTask.setOnSucceeded(workerStateEvent -> {
            if (tmpCapturedStage != null && tmpCapturedStage.isShowing()) {
                tmpExportButtons.forEach(aButton -> aButton.setDisable(false));
            }
            //note: we cannot report this via the status bar because the MainViewController alone can update it
            GuiUtil.guiMessageAlert(
                    Alert.AlertType.INFORMATION,
                    Message.get(aMessageKeyPrefix + ".success.title"),
                    Message.get(aMessageKeyPrefix + ".success.header"),
                    aDestinationFile.getAbsolutePath()
            );
        });
        tmpWriteTask.setOnFailed(workerStateEvent -> {
            Throwable tmpCause = tmpWriteTask.getException();
            OverviewViewController.LOGGER.log(Level.SEVERE, tmpCause.toString(), tmpCause);
            if (tmpCapturedStage != null && tmpCapturedStage.isShowing()) {
                tmpExportButtons.forEach(aButton -> aButton.setDisable(false));
            }
            Exception tmpException = (tmpCause instanceof Exception anException)
                    ? anException : new RuntimeException(tmpCause);
            GuiUtil.guiExceptionAlert(
                    Message.get(aMessageKeyPrefix + ".error.title"),
                    Message.get(aMessageKeyPrefix + ".error.header"),
                    Message.get(aMessageKeyPrefix + ".error.text"),
                    tmpException
            );
        });
        tmpExportButtons.forEach(aButton -> aButton.setDisable(true));
        Thread tmpWriteThread = new Thread(tmpWriteTask, "OverviewView-ImageWrite");
        tmpWriteThread.setDaemon(true);
        tmpWriteThread.start();
    }
    //
    /**
     * Creates an overview view page according to the given page index. This method is called again and again for every page!
     * A GridPane containing structure images is returned. The SMILES and image of each structure can be copied and an
     * enlarged version of the image be shown in a separate view via a context menu.
     * If an exception gets thrown during the depiction of a structure, a label will
     * be placed instead of the structure image (as placeholder and to inform the user).
     * If the image dimensions fall below a defined minimum, instead of the images a label is placed that spans the hole
     * grid and holds information for the user.
     *
     * @param aPageIndex Integer value for the index of the page to be created
     * @param aColumnsPerPage Integer value for the number of columns per page
     * @param aRowsPerPage Integer value for the number of rows per page
     * @return GridPane containing the structure images to be displayed on the current pagination page or a label with
     * information for the user if the image dimensions fall below a predefined limit
     */
    private Node createOverviewViewPage(int aPageIndex, int aRowsPerPage, int aColumnsPerPage) {
        this.overviewView.getStructureGridPane().getChildren().clear();
        //
        if (this.createStructureImages) {
            int tmpFromIndex = aPageIndex * aRowsPerPage * aColumnsPerPage;
            int tmpToIndex = Math.min(tmpFromIndex + (aRowsPerPage * aColumnsPerPage), this.moleculeDataModelList.size());
            int tmpIterator = tmpFromIndex;
            //
            /*
            calculation of height and width of the pagination node via height and width of the cells of the mainGridPane
            holding it; necessary since direct use of pagination height and width brought some issues
             */
            double tmpPaginationNodeHeight = this.calculateOverviewViewPaginationNodeHeight();
            double tmpPaginationNodeWidth = this.calculateOverviewViewPaginationNodeWidth();
            //
            /*
            calculation of the structure images' height and width using height and width of the mainGridPane cells that
            hold the pagination node (since the structureGridPane and pagination node size artificially inflate when
            lowering the window size); correction of the caused height deviation by the pagination control panel height;
            the further calculations generate the space between the images creating the grid lines; the addition of 0.5
            is a trick to avoid the basic rounding off of the width and height values when transferring them to amounts
            of pixels to prevent the misalignment of the view's components due to a loss in size by the images
             */
            double tmpImageHeight = ((tmpPaginationNodeHeight
                    - GuiDefinitions.GUI_PAGINATION_CONTROL_PANEL_HEIGHT
                    - OverviewViewController.OVERVIEW_VIEW_STRUCTURE_GRID_PANE_GRIDLINES_WIDTH) / aRowsPerPage)
                    - OverviewViewController.OVERVIEW_VIEW_STRUCTURE_GRID_PANE_GRIDLINES_WIDTH + 0.5;
            double tmpImageWidth = ((tmpPaginationNodeWidth
                    - (2 * GuiDefinitions.GUI_INSETS_VALUE
                            - OverviewViewController.OVERVIEW_VIEW_STRUCTURE_GRID_PANE_GRIDLINES_WIDTH)) / aColumnsPerPage)
                    - OverviewViewController.OVERVIEW_VIEW_STRUCTURE_GRID_PANE_GRIDLINES_WIDTH + 0.5;
            //
            //check if the limits for the image dimensions are being exceeded
            if ((tmpImageHeight >= OverviewViewController.OVERVIEW_VIEW_STRUCTURE_IMAGE_MIN_HEIGHT)
                    && (tmpImageWidth >= OverviewViewController.OVERVIEW_VIEW_STRUCTURE_IMAGE_MIN_WIDTH)) {
                //optional setting for change in usage of shadow effect - deprecated
                boolean tmpDrawImagesWithShadow = true;
                //DecimalFormat for fragment frequencies in fragment overview; instantiated once and not per cell
                DecimalFormat tmpDecimalFormat = new DecimalFormat(OverviewViewController.FRAGMENT_FREQUENCIES_DECIMAL_FORMAT,
                        new DecimalFormatSymbols(Locale.getDefault()));
                //Graphics and font metrics instances to be re-used per cell for checking whether a fragment frequency label fits in the image
                Graphics2D tmpGraphics2D = null;
                try {
                    //Graphics and font metrics instances to be re-used per cell for checking whether a fragment frequency label fits in the image
                    tmpGraphics2D = DepictionUtil.getGraphicsInstanceWithStandardFont(1, 1);
                    FontMetrics tmpFontMetrics = tmpGraphics2D.getFontMetrics();
                    //main loop for generation of the page content
                    generationOfStructureImagesLoop:
                    for (int i = 0; i < aRowsPerPage; i++) {
                        for (int j = 0; j < aColumnsPerPage; j++) {
                            if (tmpIterator >= tmpToIndex) {
                                break generationOfStructureImagesLoop;
                            }
                            Node tmpContentNode;
                            try {
                                MoleculeDataModel tmpMoleculeDataModel;
                                if ((tmpMoleculeDataModel = this.moleculeDataModelList.get(tmpIterator)) == null) {
                                    //caught below by catch block
                                    throw new NullPointerException("A MoleculeDataModel instance has been null.");
                                }
                                //depiction of structure image
                                final Node tmpFinalContentNode;
                                if (!(tmpIterator == 0 && this.withFirstStructureHighlight)) {
                                    if (this.dataSource == DataSources.FRAGMENTS_TAB && tmpMoleculeDataModel instanceof FragmentDataModel tmpFragment) {
                                        String tmpFrequencyLabel = OverviewViewController.getFragmentFrequencyLabel(
                                                tmpFragment, tmpDecimalFormat);
                                        if (tmpImageWidth <= tmpFontMetrics.stringWidth(tmpFrequencyLabel)) {
                                            tmpFrequencyLabel = tmpFragment.getMoleculeFrequency() + " (...)";
                                        }
                                        if (tmpImageWidth <= tmpFontMetrics.stringWidth(tmpFrequencyLabel)) {
                                            tmpFrequencyLabel = String.valueOf(tmpFragment.getMoleculeFrequency());
                                        }
                                        if (tmpImageWidth <= tmpFontMetrics.stringWidth(tmpFrequencyLabel)) {
                                            tmpFrequencyLabel = DepictionUtil.fitIntegerDisplayToImageWidth(
                                                    tmpImageWidth,
                                                    tmpFragment.getMoleculeFrequency(),
                                                    tmpFontMetrics);
                                        }
                                        tmpFinalContentNode = new ImageView(
                                                DepictionUtil.depictImageWithText(
                                                        tmpMoleculeDataModel.getAtomContainer(), 1.0, tmpImageWidth,
                                                        tmpImageHeight, tmpFrequencyLabel, false, true
                                                )
                                        );
                                        //note: the same could be done for the item overview, but it is more complicated (too
                                        // complicated?) to get the individual fragment frequencies from the molecule, since
                                        // we do not know the fragmentation name, atm
                                    } else {
                                        tmpFinalContentNode = new ImageView(
                                                DepictionUtil.depictImage(
                                                        tmpMoleculeDataModel.getAtomContainer(), 1.0, tmpImageWidth,
                                                        tmpImageHeight, false, true
                                                )
                                        );
                                    }
                                } else {
                                    //highlighting first structure in parent molecules and item overview view
                                    StackPane tmpStackPane = new StackPane(
                                            new ImageView(
                                                    DepictionUtil.depictImage(
                                                            tmpMoleculeDataModel.getAtomContainer(), 1.0, tmpImageWidth,
                                                            tmpImageHeight, false, false
                                                    )
                                            )
                                    );
                                    tmpStackPane.setMinWidth(tmpImageWidth);
                                    tmpStackPane.setMaxWidth(tmpImageWidth);
                                    tmpStackPane.setMinHeight(tmpImageHeight);
                                    tmpStackPane.setMaxHeight(tmpImageHeight);
                                    tmpStackPane.setBorder(new Border(new BorderStroke(Color.WHITE,
                                            BorderStrokeStyle.SOLID, CornerRadii.EMPTY, BorderWidths.DEFAULT)));
                                    //the style is set later on to avoid it being replaced
                                    tmpFinalContentNode = tmpStackPane;
                                }
                                //changing the shadow effects at mouse entering an image
                                tmpFinalContentNode.setOnMouseEntered(aMouseEvent -> {
                                    if (tmpDrawImagesWithShadow) {
                                        tmpFinalContentNode.setStyle("-fx-effect: null" +
                                                ((tmpFinalContentNode.getClass() == StackPane.class)
                                                        ? "; -fx-alignment: CENTER; -fx-background-color: LIGHTGREY"
                                                        : ""));
                                    } else {
                                        tmpFinalContentNode.setStyle(
                                                "-fx-effect: dropshadow(gaussian, rgba(100, 100, 100, 0.6), " +
                                                        OverviewViewController.OVERVIEW_VIEW_STRUCTURE_GRID_PANE_GRIDLINES_WIDTH +
                                                        ", 0, 0, 0)" +
                                                ((tmpFinalContentNode.getClass() == StackPane.class)
                                                        ? "; -fx-alignment: CENTER; -fx-background-color: LIGHTGREY"
                                                        : "")
                                        );
                                    }
                                });
                                //resetting the shadow effects at mouse leaving the image
                                tmpFinalContentNode.setOnMouseExited(aMouseEvent -> {
                                    if (tmpDrawImagesWithShadow) {
                                        tmpFinalContentNode.setStyle(
                                                "-fx-effect: dropshadow(three-pass-box, rgba(100, 100, 100, 0.6), " +
                                                        OverviewViewController.OVERVIEW_VIEW_STRUCTURE_GRID_PANE_GRIDLINES_WIDTH
                                                                / 4 + ", 0, " +
                                                        OverviewViewController.OVERVIEW_VIEW_STRUCTURE_GRID_PANE_GRIDLINES_WIDTH
                                                                / 4 + ", " +
                                                        OverviewViewController.OVERVIEW_VIEW_STRUCTURE_GRID_PANE_GRIDLINES_WIDTH
                                                                / 4 + ")" +
                                                ((tmpFinalContentNode.getClass() == StackPane.class)
                                                        ? "; -fx-alignment: CENTER; -fx-background-color: LIGHTGREY"
                                                        : "")
                                        );
                                    } else {
                                        tmpFinalContentNode.setStyle("-fx-effect: null" +
                                                ((tmpFinalContentNode.getClass() == StackPane.class)
                                                        ? "; -fx-alignment: CENTER; -fx-background-color: LIGHTGREY"
                                                        : ""));
                                    }
                                });
                                //
                                tmpContentNode = tmpFinalContentNode;
                            } catch (CDKException | NullPointerException anException) {
                                OverviewViewController.LOGGER.log(Level.WARNING, anException.toString(), anException);
                                //Error label to be shown when a structure can not be depicted
                                Label tmpErrorLabel = new Label(Message.get("OverviewView.ErrorLabel.text"));
                                tmpErrorLabel.setMinWidth(tmpImageWidth);
                                tmpErrorLabel.setMaxWidth(tmpImageWidth);
                                tmpErrorLabel.setMinHeight(tmpImageHeight);
                                tmpErrorLabel.setMaxHeight(tmpImageHeight);
                                tmpErrorLabel.setStyle("-fx-alignment: CENTER; -fx-background-color: WHITE");
                                Tooltip tmpErrorLabelTooltip = GuiUtil.createTooltip(Message.get("OverviewView.ErrorLabel.tooltip"));
                                tmpErrorLabel.setTooltip(tmpErrorLabelTooltip);
                                tmpContentNode = new StackPane(tmpErrorLabel);
                                tmpContentNode.disableProperty().set(true);
                            } catch (IndexOutOfBoundsException anIndexOutOfBoundsException) {
                                //should not happen
                                OverviewViewController.LOGGER.log(Level.SEVERE, anIndexOutOfBoundsException.toString(),
                                        anIndexOutOfBoundsException);
                                break generationOfStructureImagesLoop;
                            }
                            //setting the shadow effect
                            if (tmpDrawImagesWithShadow) {
                                tmpContentNode.setStyle("-fx-effect: dropshadow(three-pass-box, rgba(100, 100, 100, 0.6), " +
                                        OverviewViewController.OVERVIEW_VIEW_STRUCTURE_GRID_PANE_GRIDLINES_WIDTH / 4 + ", 0, " +
                                        OverviewViewController.OVERVIEW_VIEW_STRUCTURE_GRID_PANE_GRIDLINES_WIDTH / 4 + ", " +
                                        OverviewViewController.OVERVIEW_VIEW_STRUCTURE_GRID_PANE_GRIDLINES_WIDTH / 4 + ")");
                            }
                            //highlighting the first structure of parent molecules and item overview view
                            if (!this.withShowInMainViewOption && tmpIterator == 0) {
                                tmpContentNode.setStyle("-fx-alignment: CENTER; -fx-background-color: LIGHTGREY" +
                                        (tmpDrawImagesWithShadow
                                                ? "; -fx-effect: dropshadow(three-pass-box, rgba(100, 100, 100, 0.6), " +
                                                OverviewViewController.OVERVIEW_VIEW_STRUCTURE_GRID_PANE_GRIDLINES_WIDTH / 4 + ", 0, " +
                                                OverviewViewController.OVERVIEW_VIEW_STRUCTURE_GRID_PANE_GRIDLINES_WIDTH / 4 + ", " +
                                                OverviewViewController.OVERVIEW_VIEW_STRUCTURE_GRID_PANE_GRIDLINES_WIDTH / 4 + ")"
                                                : "")
                                );
                            }
                            //
                            this.overviewView.getStructureGridPane().add(tmpContentNode, j, i);
                            tmpIterator++;
                        } //end of columns iteration
                    } // end of rows iteration
                } finally {
                    if (tmpGraphics2D != null) {
                        tmpGraphics2D.dispose();
                    }
                }
            } else {
                //informing the user if the image dimensions fell below the defined limit
                this.overviewView.getStructureGridPane().add(this.overviewView.getImageDimensionsBelowLimitVBox(),
                        0, 0, this.columnsPerPageSetting.get(), this.rowsPerPageSetting.get());
            }
            //set tooltips of the text fields with current max for columns and rows per page
            this.overviewView.getColumnsPerPageTextField().getTooltip().setText(
                    Message.get("OverviewView.columnsPerPageLabel.tooltip") + " " +
                            this.calculateMaxColumnsPerPage(tmpPaginationNodeWidth)
            );
            this.overviewView.getRowsPerPageTextField().getTooltip().setText(
                    Message.get("OverviewView.rowsPerPageLabel.tooltip") + " " +
                            this.calculateMaxRowsPerPage(tmpPaginationNodeHeight)
            );
        }
        //boolean to true since the image generation only needs to be prevented in the first call of the method
        this.createStructureImages = true;
        //
        return this.overviewView.getStructureGridPane();
    }
    //
    /**
     * Applies changes in rows and columns per page number to the configuration of structureGridPane of the controller's
     * OverviewView instance using the current entries in the columnsPerPage and rowsPerPage text field or using the
     * default values for both.
     * If one of the values exceeds the displayable maximum (depending on the current window size and the structure
     * image size limits), the value gets set to the maximal displayable value.
     *
     * @param aUseDefaultValues Boolean value whether the default grid configuration should be applied
     */
    private void applyChangeOfGridConfiguration(boolean aUseDefaultValues) {
        //getting the values for the new grid configuration
        int tmpNewColumnsPerPageValue;
        int tmpNewRowsPerPageValue;
        if (aUseDefaultValues) {
            //use the default values and adapt the content of the text fields
            tmpNewColumnsPerPageValue = OverviewViewController.OVERVIEW_VIEW_STRUCTURE_GRID_PANE_COLUMNS_PER_PAGE_DEFAULT;
            tmpNewRowsPerPageValue = OverviewViewController.OVERVIEW_VIEW_STRUCTURE_GRID_PANE_ROWS_PER_PAGE_DEFAULT;
            //values are parsed from text fields below, so set them here accordingly
            this.overviewView.getColumnsPerPageTextField().setText(Integer.toString(tmpNewColumnsPerPageValue));
            this.overviewView.getRowsPerPageTextField().setText(Integer.toString(tmpNewRowsPerPageValue));
        } else {
            //get the text field entries
            tmpNewColumnsPerPageValue = Integer.parseInt(this.overviewView.getColumnsPerPageTextField().getText());
            tmpNewRowsPerPageValue = Integer.parseInt(this.overviewView.getRowsPerPageTextField().getText());
        }
        /*
        checking whether the entries are valid; entries get set to zero if a user presses enter on an empty text field;
        if so, the user gets informed via a message alert and the empty text field gets reset to its former value via
        the focusedProperty change listener due to it loosing focus for a sec when the key is pressed
         */
        if (tmpNewColumnsPerPageValue <= 0 || tmpNewRowsPerPageValue <= 0) {
            GuiUtil.guiMessageAlert(
                    Alert.AlertType.ERROR,
                    Message.get("OverviewView.applyChangeOfGridConfiguration.messageAlert.title"),
                    Message.get("OverviewView.applyChangeOfGridConfiguration.messageAlert.header"),
                    Message.get("OverviewView.applyChangeOfGridConfiguration.messageAlert.text")
            );
            return;
        }
        //
        //calculation of max columns and rows per page with current window size and limits for structure image size
        int tmpMaxColumnsPerPage = this.calculateMaxColumnsPerPage(this.calculateOverviewViewPaginationNodeWidth());
        int tmpMaxRowsPerPage = this.calculateMaxRowsPerPage(this.calculateOverviewViewPaginationNodeHeight());
        //
        //if (no changes && values are valid) -> return
        if (tmpNewColumnsPerPageValue == this.columnsPerPageSetting.getValue() && tmpNewColumnsPerPageValue <= tmpMaxColumnsPerPage
                && tmpNewRowsPerPageValue == this.rowsPerPageSetting.getValue() && tmpNewRowsPerPageValue <= tmpMaxRowsPerPage) {
            return;
        }
        //
        //if the values exceed the max values for the current page, set them to their maximum
        //setting the columns per page
        if (tmpNewColumnsPerPageValue > tmpMaxColumnsPerPage) {
            this.columnsPerPageSetting.set(tmpMaxColumnsPerPage);
            this.overviewView.getColumnsPerPageTextField().setText(String.valueOf(this.columnsPerPageSetting.get()));
        } else {
            this.columnsPerPageSetting.set(tmpNewColumnsPerPageValue);
        }
        //setting the rows per page
        if (tmpNewRowsPerPageValue > tmpMaxRowsPerPage) {
            this.rowsPerPageSetting.set(tmpMaxRowsPerPage);
            this.overviewView.getRowsPerPageTextField().setText(String.valueOf(this.rowsPerPageSetting.get()));
        } else {
            this.rowsPerPageSetting.set(tmpNewRowsPerPageValue);
        }
        //
        //reconfiguration of the OverviewView instance's structureGridPane
        this.overviewView.configureStructureGridPane(this.columnsPerPageSetting.get(), this.rowsPerPageSetting.get());
        //
        //aftermath (adaptions to page count and current page index of the pagination node)
        int tmpNewPageCount = this.moleculeDataModelList.size() / (this.rowsPerPageSetting.get() * this.columnsPerPageSetting.get());
        if (this.moleculeDataModelList.size() % (this.rowsPerPageSetting.get() * this.columnsPerPageSetting.get()) > 0) {
            tmpNewPageCount++;
        }
        if (this.overviewView.getPagination().getPageCount() != tmpNewPageCount) {
            int tmpCurrentPageIndex = this.overviewView.getPagination().getCurrentPageIndex();
            this.overviewView.getPagination().setPageCount(tmpNewPageCount);
            if (tmpCurrentPageIndex >= tmpNewPageCount) {
                tmpCurrentPageIndex = tmpNewPageCount - 1;
            }
            this.overviewView.getPagination().setCurrentPageIndex(tmpCurrentPageIndex);
        }
        this.createOverviewViewPage(this.overviewView.getPagination().getCurrentPageIndex(),
                this.rowsPerPageSetting.get(), this.columnsPerPageSetting.get());
    }
    //
    /**
     * Creates the context menu items for the given structure: the harmonised structure context menu items and, only if
     * the option is available for the current data source, the item for showing the structure in the main view.
     *
     * @param aMoleculeDataModel the structure the context menu was requested for
     * @return list of the context menu items
     */
    private List<MenuItem> createStructureContextMenuItems(MoleculeDataModel aMoleculeDataModel) {
        List<MenuItem> tmpMenuItems = new ArrayList<>(GuiUtil.createStructureMenuItems(aMoleculeDataModel, this.overviewViewStage));
        if (this.withShowInMainViewOption) {
            MenuItem tmpShowInMainViewMenuItem = new MenuItem();
            switch (this.dataSource) {
                case MOLECULES_TAB -> tmpShowInMainViewMenuItem.setText(Message
                        .get("OverviewView.contextMenu.showInMainViewMenuItem.molecules"));
                case FRAGMENTS_TAB -> tmpShowInMainViewMenuItem.setText(Message
                        .get("OverviewView.contextMenu.showInMainViewMenuItem.fragments"));
            }
            tmpShowInMainViewMenuItem.setOnAction((ActionEvent anActionEvent) -> {
                //the MoleculeDataModelList-index of the structure has already been cached
                this.returnToStructureEventOccurred = true;
                this.closeOverviewViewEvent();
            });
            tmpMenuItems.add(tmpShowInMainViewMenuItem);
        }
        return tmpMenuItems;
    }
    //
    /**
     * Gets the MoleculeDataModelList-index of the structure that corresponds to the node that is the source of the
     * given event.
     *
     * @param anEvent Event with the image view or stack pane of a structure as source
     * @return Index of structure in the MoleculeDataModelList
     */
    private int getIndexOfStructureInMoleculeDataModelList(Event anEvent) {
        Node tmpTargetNode = (Node) anEvent.getTarget();
        if (tmpTargetNode.getParent().getClass().equals(StackPane.class)) {
            //case: the highlighted structure of the parent molecules or item overview view itself got clicked
            tmpTargetNode = ((Node) anEvent.getTarget()).getParent();
        }
        int tmpColIndex = GridPane.getColumnIndex(tmpTargetNode);
        int tmpRowIndex = GridPane.getRowIndex(tmpTargetNode);
        int tmpIndexOfStructureOnPage = tmpRowIndex * this.columnsPerPageSetting.get() + tmpColIndex;
        return this.overviewView.getPagination().getCurrentPageIndex() * this.columnsPerPageSetting.get() * this.rowsPerPageSetting.get()
                + tmpIndexOfStructureOnPage;
    }
    //
    /**
     * Calculates the height of the pagination node via the mainGridPane cells that hold it.
     *
     * @return Double value of height of cells holding the pagination node
     */
    private double calculateOverviewViewPaginationNodeHeight() {
        double tmpMainGridPanePaginationNodeCellsHeight
                = this.overviewView.getMainGridPane().getCellBounds(0, 0).getHeight()
                + this.overviewView.getMainGridPane().getCellBounds(0, 1).getHeight();
        return tmpMainGridPanePaginationNodeCellsHeight;
    }
    //
    /**
     * Calculates the width of the pagination node via the mainGridPane cells that hold it.
     *
     * @return Double value of width of cells holding the pagination node
     */
    private double calculateOverviewViewPaginationNodeWidth() {
        double tmpMainGridPanePaginationNodeCellsWidth = 0;
        for (int i = 0; i < 3; i++) {
            tmpMainGridPanePaginationNodeCellsWidth
                    += this.overviewView.getMainGridPane().getCellBounds(i, 0).getWidth();
        }
        return tmpMainGridPanePaginationNodeCellsWidth;
    }
    //
    /**
     * Calculates the maximum amount of columns of structure images that are displayable per overview view page with
     * the current window size and limit for structure image width.
     *
     * @param aOverviewViewPaginationNodeWidth Double value of the width of the pagination node calculated via the
     *                                         width of the mainGridPane cells holding it
     * @return Integer value of the maximum amount of structure image columns per page
     * @throws IllegalArgumentException if the given parameter is less than or equal to zero
     */
    private int calculateMaxColumnsPerPage(double aOverviewViewPaginationNodeWidth) throws IllegalArgumentException {
        if (aOverviewViewPaginationNodeWidth <= 0.0)
            throw new IllegalArgumentException("aOverviewViewPaginationNodeWidth (Double value) is < or = to zero.");
        //
        int tmpMaxColumnsPerPage = (int) ((aOverviewViewPaginationNodeWidth
                - (2 * GuiDefinitions.GUI_INSETS_VALUE
                        - OverviewViewController.OVERVIEW_VIEW_STRUCTURE_GRID_PANE_GRIDLINES_WIDTH))
                / (OverviewViewController.OVERVIEW_VIEW_STRUCTURE_IMAGE_MIN_WIDTH
                        + OverviewViewController.OVERVIEW_VIEW_STRUCTURE_GRID_PANE_GRIDLINES_WIDTH));
        return tmpMaxColumnsPerPage;
    }
    //
    /**
     * Calculates the maximum amount of rows of structure images that are displayable per overview view page with the
     * current window size and limit for structure image height.
     *
     * @param aOverviewViewPaginationNodeHeight Double value of the height of the pagination node calculated via the
     *                                          height of the mainGridPane cells holding it
     * @return Integer value of the maximum amount of structure image rows per page
     * @throws IllegalArgumentException if the given parameter is less than or equal to zero
     */
    private int calculateMaxRowsPerPage(double aOverviewViewPaginationNodeHeight) throws IllegalArgumentException {
        if (aOverviewViewPaginationNodeHeight <= 0.0)
            throw new IllegalArgumentException("aOverviewViewPaginationNodeHeight (Double value) is < or = to zero.");
        //
        int tmpMaxRowsPerPage = (int) ((aOverviewViewPaginationNodeHeight
                - GuiDefinitions.GUI_PAGINATION_CONTROL_PANEL_HEIGHT
                - OverviewViewController.OVERVIEW_VIEW_STRUCTURE_GRID_PANE_GRIDLINES_WIDTH)
                / (OverviewViewController.OVERVIEW_VIEW_STRUCTURE_IMAGE_MIN_HEIGHT
                        + OverviewViewController.OVERVIEW_VIEW_STRUCTURE_GRID_PANE_GRIDLINES_WIDTH));
        return tmpMaxRowsPerPage;
    }
    //
    //</editor-fold>
    //
    //<editor-fold desc="private interfaces" defaultstate="collapsed">
    /**
     * Writes an image to a file; used to run the writing of overview images in the background.
     */
    @FunctionalInterface
    private interface IImageFileWriter {
        /**
         * Writes the image to the given file.
         *
         * @param aFile the file to write to
         * @throws Exception if the image cannot be created or written
         */
        void write(File aFile) throws Exception;
    }
    //</editor-fold>
}
