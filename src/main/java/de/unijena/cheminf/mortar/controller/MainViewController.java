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
import de.unijena.cheminf.mortar.gui.controls.GridTabForTableView;
import de.unijena.cheminf.mortar.gui.util.GuiDefinitions;
import de.unijena.cheminf.mortar.gui.util.GuiUtil;
import de.unijena.cheminf.mortar.gui.views.FragmentsDataTableView;
import de.unijena.cheminf.mortar.gui.views.IDataTableView;
import de.unijena.cheminf.mortar.gui.views.ItemizationDataTableView;
import de.unijena.cheminf.mortar.gui.views.MainView;
import de.unijena.cheminf.mortar.gui.views.MoleculesDataTableView;
import de.unijena.cheminf.mortar.message.Message;
import de.unijena.cheminf.mortar.model.data.FragmentDataModel;
import de.unijena.cheminf.mortar.model.data.MoleculeDataModel;
import de.unijena.cheminf.mortar.model.fragmentation.FragmentationService;
import de.unijena.cheminf.mortar.model.fragmentation.algorithm.IMoleculeFragmenter;
import de.unijena.cheminf.mortar.model.io.ChemFileTypes;
import de.unijena.cheminf.mortar.model.io.Exporter;
import de.unijena.cheminf.mortar.model.io.Importer;
import de.unijena.cheminf.mortar.model.settings.SettingsContainer;
import de.unijena.cheminf.mortar.model.util.BasicDefinitions;
import de.unijena.cheminf.mortar.model.util.ChemUtil;
import de.unijena.cheminf.mortar.model.util.CollectionUtil;
import de.unijena.cheminf.mortar.model.util.FileUtil;
import de.unijena.cheminf.mortar.model.util.LogUtil;
import de.unijena.cheminf.mortar.model.util.MiscUtil;

import javafx.application.Platform;
import javafx.beans.Observable;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.event.EventHandler;
import javafx.event.EventType;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Pagination;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.SortEvent;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.input.Dragboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * MainViewController controls  {@link MainView}.
 *
 * @author Felix Baensch
 * @author Jonas Schaub
 * @version 1.0.0.0
 */
public class MainViewController {
    //<editor-fold desc="private and private final class variables" defaultstate="collapsed">
    /**
     * Primary Stage.
     */
    private final Stage primaryStage;
    /**
     * MainView.
     */
    private final MainView mainView;
    /**
     * Scene.
     */
    private final Scene scene;
    /**
     * TabPane which holds the different tabs.
     */
    private final TabPane mainTabPane;
    /**
     * ObservableList to hold MoleculeDataModels for visualisation in MoleculesDataTableView.
     */
    private final ObservableList<MoleculeDataModel> moleculeDataModelList;
    /**
     * MoleculesDataTableView to show imported molecules.
     */
    private MoleculesDataTableView moleculesDataTableView;
    /**
     * SettingsContainer.
     */
    private final SettingsContainer settingsContainer;
    /**
     * FragmentationService.
     */
    private final FragmentationService fragmentationService;
    /**
     * ViewToolsManager.
     */
    private final ViewToolsManager viewToolsManager;
    /**
     * Button to start single algorithm fragmentation.
     */
    private Button fragmentationButton;
    /**
     * Button to cancel running fragmentation.
     */
    private Button cancelFragmentationButton;
    /**
     * HashMap to hold Lists of FragmentDataModels for each fragmentation.
     */
    private final HashMap<String, ObservableList<FragmentDataModel>> mapOfFragmentDataModelLists;
    /**
     * Boolean value whether fragmentation is running.
     */
    private boolean isFragmentationRunning;
    /**
     * Boolean value whether the cancellation of the running fragmentation was requested.
     */
    private boolean isFragmentationCancellationRequested;
    /**
     * Task for parallel fragmentation.
     */
    private Task<Void> parallelFragmentationMainTask;
    /**
     * Thread for task for parallel fragmentation.
     */
    private Thread fragmentationThread;
    /**
     * Thread for molecule imports, so GUI thread is always responsive.
     */
    private Thread importerThread;
    /**
     * Task for molecule file import.
     */
    private Task<List<MoleculeDataModel>> importTask;
    /**
     * Storing the name of the last imported file.
     */
    private String importedFileName;
    /**
     * Thread for molecule exports, so GUI thread is always responsive.
     */
    private Thread exporterThread;
    /**
     * Task for molecule file export.
     */
    private Task<List<String>> exportTask;
    /**
     * BooleanProperty whether import is running.
     */
    private final BooleanProperty isImportRunningProperty;
    /**
     * BooleanProperty whether export is running.
     */
    private final BooleanProperty isExportRunningProperty;
    /**
     * Thread safe list to hold running threads to update StatusBar.
     */
    private final CopyOnWriteArrayList<Thread> threadList;
    /**
     * Configuration class to read resource file paths from.
     */
    private final IConfiguration configuration;
    //</editor-fold>
    //
    //<editor-fold desc="private static final variables" defaultstate="collapsed">
    /**
     * Logger of this class.
     */
    private static final Logger LOGGER = Logger.getLogger(MainViewController.class.getName());
    //</editor-fold>
    //
    /**
     * Constructor. Starts the application.
     *
     * @param aStage    Stage
     * @param aMainView MainView
     * @param anAppDir  String path to app dir
     * @param aConfiguration configuration class reading from properties file
     * @throws IllegalArgumentException given application directory is either no directory or does not exist
     * @throws NullPointerException if one param is null
     */
    public MainViewController(Stage aStage, MainView aMainView, String anAppDir, IConfiguration aConfiguration)
            throws IllegalArgumentException, NullPointerException {
        //<editor-fold desc="checks" defaultstate="collapsed">
        Objects.requireNonNull(aStage, "aStage (instance of Stage) is null");
        Objects.requireNonNull(aMainView, "aMainView (instance of MainView) is null");
        Objects.requireNonNull(aMainView, "anAppDir (instance of String) is null");
        Objects.requireNonNull(aConfiguration, "aConfiguration (instance of IConfiguration) is null");
        File tmpAppDirFile = new File(anAppDir);
        if (!tmpAppDirFile.isDirectory() || !tmpAppDirFile.exists()) {
            throw new IllegalArgumentException("The given application directory is either no directory or does not exist");
        }
        //</editor-fold>
        this.configuration = aConfiguration;
        this.moleculeDataModelList = FXCollections.observableArrayList(param -> new Observable[]{param.selectionProperty()});
        this.primaryStage = aStage;
        this.mainView = aMainView;
        this.settingsContainer = new SettingsContainer();
        this.settingsContainer.reloadGlobalSettings();
        this.fragmentationService = new FragmentationService();
        this.fragmentationService.reloadFragmenterSettings();
        this.fragmentationService.reloadActiveFragmenterAndPipeline();
        this.viewToolsManager = new ViewToolsManager(this.configuration, this.settingsContainer);
        this.viewToolsManager.reloadViewToolsSettings();
        //<editor-fold desc="show MainView inside primaryStage" defaultstate="collapsed">
        this.mainTabPane = new TabPane();
        this.mainView.getMainCenterPane().getChildren().add(this.mainTabPane);
        GuiUtil.guiBindControlSizeToParentPane(this.mainView.getMainCenterPane(), this.mainTabPane);
        this.scene = new Scene(this.mainView, GuiDefinitions.GUI_MAIN_VIEW_WIDTH_VALUE, GuiDefinitions.GUI_MAIN_VIEW_HEIGHT_VALUE);
        String tmpStyleSheetURL = this.getClass().getClassLoader().getResource(
                this.configuration.getProperty("mortar.styleFolder")
                        + this.configuration.getProperty("mortar.stylesheet.name")).toExternalForm();
        this.scene.getStylesheets().add(tmpStyleSheetURL);
        this.primaryStage.setTitle(Message.get("Title.text"));
        this.primaryStage.setScene(this.scene);
        this.primaryStage.setMinHeight(GuiDefinitions.GUI_MAIN_VIEW_HEIGHT_VALUE);
        this.primaryStage.setMinWidth(GuiDefinitions.GUI_MAIN_VIEW_WIDTH_VALUE);
        String tmpIconURL = this.getClass().getClassLoader().getResource(
                this.configuration.getProperty("mortar.imagesFolder") + this.configuration.getProperty("mortar.logo.icon.name")).toExternalForm();
        this.primaryStage.getIcons().add(new Image(tmpIconURL));
        //</editor-fold>
        this.isImportRunningProperty = new SimpleBooleanProperty(false);
        this.isExportRunningProperty = new SimpleBooleanProperty(false);
        this.mapOfFragmentDataModelLists = new HashMap<>(CollectionUtil.calculateInitialHashCollectionCapacity(5));
        this.threadList = new CopyOnWriteArrayList<>();
        this.addListener();
        this.primaryStage.show();
    }
    //
    //<editor-fold desc="private methods" defaultstate="collapsed">
    /**
     * Adds listeners and event handlers to control elements etc.
     */
    private void addListener() {
        this.mainView.getMainMenuBar().getExitMenuItem().addEventHandler(
                EventType.ROOT,
                anEvent -> this.closeApplication(0)
        );
        this.mainView.getMainMenuBar().getOpenMenuItem().addEventHandler(
                EventType.ROOT,
                anEvent -> this.chooseAndImportMoleculeFile(this.primaryStage)
        );
        this.mainView.getMainMenuBar().getCancelImportMenuItem().addEventHandler(
                EventType.ROOT,
                anEvent -> this.interruptImport()
        );
        this.mainView.getMainMenuBar().getCancelImportMenuItem().visibleProperty().bind(this.isImportRunningProperty);
        this.mainView.getMainMenuBar().getCancelExportMenuItem().addEventHandler(
                EventType.ROOT,
                anEvent -> this.interruptExport()
        );
        this.mainView.getMainMenuBar().getCancelExportMenuItem().visibleProperty().bind(this.isExportRunningProperty);
        //<editor-fold desc="export">
        //molecules export to CSV
        this.mainView.getMainMenuBar().getMoleculesExportToCSVMenuItem().addEventHandler(
                EventType.ROOT,
                anEvent -> this.exportFile(Exporter.ExportTypes.MOLECULE_CSV_FILE));
        //molecules export to SDF
        this.mainView.getMainMenuBar().getMoleculesExportToSDFMenuItem().addEventHandler(
                EventType.ROOT,
                anEvent -> this.exportFile(Exporter.ExportTypes.MOLECULE_SD_FILE));
        //fragments export to CSV
        this.mainView.getMainMenuBar().getFragmentsExportToCSVMenuItem().addEventHandler(
                EventType.ROOT,
                anEvent -> this.exportFile(Exporter.ExportTypes.FRAGMENT_CSV_FILE));
        //fragments export to PDB
        this.mainView.getMainMenuBar().getFragmentsExportToPDBMenuItem().addEventHandler(
                EventType.ROOT,
                anEvent -> this.exportFile(Exporter.ExportTypes.FRAGMENT_PDB_FILE));
        //fragments export to PDF
        this.mainView.getMainMenuBar().getFragmentsExportToPDFMenuItem().addEventHandler(
                EventType.ROOT,
                anEvent -> this.exportFile(Exporter.ExportTypes.FRAGMENT_PDF_FILE));
        //fragments export to single SDF
        this.mainView.getMainMenuBar().getFragmentsExportToSingleSDFMenuItem().addEventHandler(
                EventType.ROOT,
                anEvent -> this.exportFile(Exporter.ExportTypes.FRAGMENT_SINGLE_SD_FILE));
        //fragments export to separate SDFs
        this.mainView.getMainMenuBar().getFragmentsExportToSeparateSDFsMenuItem().addEventHandler(
                EventType.ROOT,
                anEvent -> this.exportFile(Exporter.ExportTypes.FRAGMENT_MULTIPLE_SD_FILES));
        //items export to CSV
        this.mainView.getMainMenuBar().getItemsExportToCSVMenuItem().addEventHandler(
                EventType.ROOT,
                anEvent -> this.exportFile(Exporter.ExportTypes.ITEM_CSV_FILE));
        //items export to PDF
        this.mainView.getMainMenuBar().getItemsExportToPDFMenuItem().addEventHandler(
                EventType.ROOT,
                anEvent -> this.exportFile(Exporter.ExportTypes.ITEM_PDF_FILE));
        //</editor-fold>
        this.mainView.getMainMenuBar().getFragmentationSettingsMenuItem().addEventHandler(
                EventType.ROOT,
                anEvent -> this.openFragmentationSettingsView()
        );
        this.mainView.getMainMenuBar().getGlobalSettingsMenuItem().addEventHandler(
                EventType.ROOT,
                anEvent -> this.openGlobalSettingsView()
        );
        this.mainView.getMainMenuBar().getPipelineSettingsMenuItem().addEventHandler(
                EventType.ROOT,
                anEvent -> this.openPipelineSettingsView()
        );
        this.mainView.getMainMenuBar().getHistogramViewerMenuItem().addEventHandler(
                EventType.ROOT,
                anEvent -> this.openHistogramView()
        );
        this.mainView.getMainMenuBar().getOverviewViewMenuItem().addEventHandler(
                EventType.ROOT,
                anEvent -> {
                    if (this.mainTabPane.getSelectionModel().getSelectedItem().getId().equals(TabNames.MOLECULES.toString())) {
                        this.openOverviewView(OverviewViewController.DataSources.MOLECULES_TAB);
                    } else if (this.mainTabPane.getSelectionModel().getSelectedItem().getId().equals(TabNames.FRAGMENTS.toString())) {
                        this.openOverviewView(OverviewViewController.DataSources.FRAGMENTS_TAB);
                    } else if (this.mainTabPane.getSelectionModel().getSelectedItem().getId().equals(TabNames.ITEMIZATION.toString())) {
                        //should not happen, since menu item should be disabled if items tab is active
                        throw new IllegalStateException();
                    }
                }
        );
        this.primaryStage.addEventFilter(WindowEvent.WINDOW_CLOSE_REQUEST, (this::closeWindowEvent));
        this.mainView.getMainMenuBar().getAboutViewMenuItem().setOnAction(actionEvent -> new AboutViewController(this.primaryStage, this.configuration));
        this.scene.addEventFilter(KeyEvent.KEY_PRESSED, keyEvent -> {
            GridTabForTableView tmpGrid = ((GridTabForTableView) this.mainTabPane.getSelectionModel().getSelectedItem());
            if (tmpGrid == null) {
                keyEvent.consume();
                return;
            }
            if (GuiDefinitions.KEY_CODE_LAST_PAGE.match(keyEvent) || keyEvent.getCode() == KeyCode.END) {
                tmpGrid.getPagination().setCurrentPageIndex(tmpGrid.getPagination().getPageCount() - 1);
                keyEvent.consume();
            }
            else if (GuiDefinitions.KEY_CODE_FIRST_PAGE.match(keyEvent) || keyEvent.getCode() == KeyCode.HOME) {
                tmpGrid.getPagination().setCurrentPageIndex(0);
                keyEvent.consume();
            }
            else if (keyEvent.getCode() == KeyCode.RIGHT || keyEvent.getCode() == KeyCode.PAGE_UP) {
                tmpGrid.getPagination().setCurrentPageIndex(tmpGrid.getPagination().getCurrentPageIndex() + 1);
                keyEvent.consume();
            }
            else if (keyEvent.getCode() == KeyCode.LEFT || keyEvent.getCode() == KeyCode.PAGE_DOWN) {
                tmpGrid.getPagination().setCurrentPageIndex(tmpGrid.getPagination().getCurrentPageIndex() - 1);
                keyEvent.consume();
            }
        });
        this.mainTabPane.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> Platform.runLater(() -> {
            if (newValue == null) {
                return;
            }
            this.mainView.getMainMenuBar().getHistogramViewerMenuItem().setDisable(newValue.getId().equals(TabNames.MOLECULES.toString()));
            this.mainView.getMainMenuBar().getOverviewViewMenuItem().setDisable(newValue.getId().equals(TabNames.ITEMIZATION.toString()));
        }));
        this.mainView.getMainCenterPane().setOnDragOver(aDragEvent -> {
            if (aDragEvent.getGestureSource() != this.mainView.getMainCenterPane() && aDragEvent.getDragboard().hasFiles()){
                if (
                  aDragEvent.getDragboard().getFiles().size() > 1 ||
                  !Importer.VALID_IMPORT_FILE_EXTENSIONS_SET.contains(FileUtil.getFileExtension(aDragEvent.getDragboard().getFiles().getFirst().getName()))
                ) {
                    aDragEvent.consume();
                    return;
                }
                aDragEvent.acceptTransferModes(TransferMode.COPY);
            }
            aDragEvent.consume();
        });
        this.mainView.getMainCenterPane().setOnDragDropped(aDragEvent -> {
            Dragboard tmpDragboard = aDragEvent.getDragboard();
            boolean tmpSucceeded = false;
            if (tmpDragboard.hasFiles()) {
                this.importMoleculeFile(tmpDragboard.getFiles().getFirst());
                tmpSucceeded = true;
            }
            aDragEvent.setDropCompleted(tmpSucceeded);
            aDragEvent.consume();
        });
    }
    //
    /**
     * Closes application.
     *
     * @param aStatus the status to use for calling System.exit(); a nonzero status code indicates abnormal termination
     */
    private void closeApplication(int aStatus) {
        if (!this.moleculeDataModelList.isEmpty() && (!this.isFragmentationStopAndDataLossConfirmed())) {
            return;
        }
        this.settingsContainer.preserveSettings();
        this.viewToolsManager.persistViewToolsSettings();
        this.fragmentationService.persistFragmenterSettings();
        this.fragmentationService.persistSelectedFragmenterAndPipeline();
        if (this.isFragmentationRunning) {
            this.interruptFragmentation();
        }
        MainViewController.LOGGER.info(BasicDefinitions.MORTAR_SESSION_END);
        Platform.exit();
        System.exit(aStatus);
    }
    //
    /**
     * Opens a dialog to warn the user of possible data loss and stopping a running fragmentation, e.g. when a new
     * molecule set should be imported or the application shut down. Returns true if "OK" was clicked, "false" for cancel
     * button.
     *
     * @return true if "OK" was clicked, false for "Cancel"
     */
    private boolean isFragmentationStopAndDataLossConfirmed() {
        ButtonType tmpConfirmationResult;
        if (this.isFragmentationRunning) {
            tmpConfirmationResult = GuiUtil.guiConfirmationAlert(
                    Message.get("MainViewController.Warning.FragmentationRunning.Title"),
                    Message.get("MainViewController.Warning.FragmentationRunning.Header"),
                    Message.get("MainViewController.Warning.FragmentationRunning.Content"));
        } else {
            tmpConfirmationResult = GuiUtil.guiConfirmationAlert(
                    Message.get("MainViewController.Warning.DataLoss.Title"),
                    Message.get("MainViewController.Warning.DataLoss.Header"),
                    Message.get("MainViewController.Warning.DataLoss.Content"));
        }
        return tmpConfirmationResult == ButtonType.OK;
    }
    //
    /**
     * Closes the application via closeApplication method when close window event was fired.
     *
     * @param anEvent WindowEvent
     */
    private void closeWindowEvent(WindowEvent anEvent) {
        this.closeApplication(0);
        anEvent.consume();
    }
    //

    /**
     * Opens a file choose, loads the chosen file and opens molecules tab
     *
     * @param aParentStage Stage where to open the file chooser dialog
     */
    private void chooseAndImportMoleculeFile(Stage aParentStage) {
        Importer tmpImporter = new Importer(this.settingsContainer);
        File tmpFile = tmpImporter.openFile(aParentStage);
        if (tmpFile == null)
            return;
        this.importMoleculeFile(tmpFile, tmpImporter);
    }
    //
    /**
     * Loads molecule file and opens molecules tab.
     * Convenient method to avoid using a null parameter for the importer.
     *
     * @param aFile File that contains molecular data
     */
    private void importMoleculeFile(File aFile) {
        this.importMoleculeFile(aFile, new Importer(this.settingsContainer));
    }
    //
    /**
     * Loads molecule file and opens molecules tab.
     *
     * @param aFile File that contains molecular data
     */
    private void importMoleculeFile(File aFile, Importer anImporter) {
        if (Objects.isNull(aFile)) {
            return;
        }
        if (!this.moleculeDataModelList.isEmpty()) {
            if (!this.isFragmentationStopAndDataLossConfirmed()) {
                return;
            }
            this.fragmentationService.clearCache();
        }
        Importer tmpImporter = Objects.requireNonNullElseGet(anImporter, () -> new Importer(this.settingsContainer));
        if (this.isFragmentationRunning) {
            this.interruptFragmentation();
        }
        if (this.isImportRunningProperty.get()) {
            this.interruptImport();
        }
        if (this.isExportRunningProperty.get()) {
            this.interruptExport();
        }
        this.clearGuiAndCollections();
        boolean tmpIsRegardStereo = this.settingsContainer.getRegardStereochemistrySetting();
        boolean tmpIsFillOpenValences = this.settingsContainer.getAddImplicitHydrogensAtImportSetting();
        boolean tmpIsKekulizationEnforced = this.settingsContainer.getImportAromaticsAsKekuleStructuresSetting();
        this.importTask = new Task<>() {
            @Override
            protected List<MoleculeDataModel> call() throws Exception {
                //note: updateMessage() and updateProgress() coalesce the updates for the JavaFX GUI thread;
                // a total count of -1 results in an indeterminate progress
                tmpImporter.setProgressListener((aPhase, aProcessedCount, aTotalCount) -> {
                    this.updateMessage(Message.get(aPhase.getMessageKey()));
                    this.updateProgress(aProcessedCount, aTotalCount);
                });
                List<MoleculeDataModel> tmpSet = tmpImporter.importMoleculeFile(aFile, tmpIsRegardStereo, tmpIsFillOpenValences, tmpIsKekulizationEnforced);
                return tmpSet;
            }
        };
        this.importTask.setOnSucceeded(event ->
            //note: setOnSucceeded() takes place in the JavaFX GUI thread again but still runLater() is necessary to wait
            // for the thread to be free for the update
            Platform.runLater(() -> {
                this.resetImportProgress((Task<?>) event.getSource());
                List<MoleculeDataModel> tmpImportedMoleculeDataModels = null;
                try {
                    tmpImportedMoleculeDataModels = this.importTask.get();
                } catch (InterruptedException | ExecutionException anException) {
                    MainViewController.LOGGER.log(Level.SEVERE, anException.toString(), anException);
                    GuiUtil.guiExceptionAlert(Message.get("Error.ExceptionAlert.Title"),
                            Message.get("Importer.FileImportExceptionAlert.Header"),
                            Message.get("Importer.FileImportExceptionAlert.Text"),
                            anException);
                    this.updateStatusBar(this.importerThread, Message.get("Status.importFailed"));
                }
                this.moleculeDataModelList.addAll(tmpImportedMoleculeDataModels);
                if (tmpImportedMoleculeDataModels == null || tmpImportedMoleculeDataModels.isEmpty() || this.moleculeDataModelList.isEmpty()) {
                    MainViewController.LOGGER.log(Level.WARNING, "Import failed, set of imported molecules is null or empty");
                    this.updateStatusBar(this.importerThread, Message.get("Status.importFailed"));
                    this.isImportRunningProperty.setValue(false);
                    Platform.runLater(() -> {
                        GuiUtil.guiMessageAlert(Alert.AlertType.WARNING,
                                Message.get("Error.ExceptionAlert.Title"),
                                Message.get("Importer.FileImportEmptyAlert.Header"),
                                Message.get("Importer.FileImportEmptyAlert.Content"));
                    });
                    return;
                }
                //molecules can be exported right after the import, fragments and items only after a fragmentation
                this.mainView.getMainMenuBar().getExportMenu().setDisable(false);
                this.mainView.getMainMenuBar().getFragmentsExportMenu().setDisable(true);
                this.mainView.getMainMenuBar().getItemsExportMenu().setDisable(true);
                this.mainView.getMainMenuBar().getHistogramViewerMenuItem().setDisable(true);
                this.mainView.getMainMenuBar().getOverviewViewMenuItem().setDisable(false);
                this.primaryStage.setTitle(Message.get("Title.text") + " - " + tmpImporter.getFileName() + " - " + tmpImportedMoleculeDataModels.size() +
                        " " + Message.get((tmpImportedMoleculeDataModels.size() == 1 ? "Title.molecule" : "Title.molecules")));
                this.importedFileName = tmpImporter.getFileName();
                if (tmpImporter.isIDPrefixTruncated()) {
                    GuiUtil.guiMessageAlert(Alert.AlertType.INFORMATION,
                            Message.get("Importer.IDPrefixTruncatedAlert.title"),
                            Message.get("Importer.IDPrefixTruncatedAlert.header"),
                            String.format(Message.get("Importer.IDPrefixTruncatedAlert.text"), MiscUtil.ID_PREFIX_MAX_LENGTH));
                }
                this.updateStatusBar(this.importerThread, Message.get("Status.imported"));
                this.isImportRunningProperty.setValue(false);
                this.mainView.getMainCenterPane().setStyle("-fx-background-image: none");
                this.openMoleculesTab();
            })
        );
        this.importTask.setOnCancelled(event -> {
            this.resetImportProgress((Task<?>) event.getSource());
            this.updateStatusBar(this.importerThread, Message.get("Status.canceled"));
            this.isImportRunningProperty.setValue(false);
        });
        this.importTask.setOnFailed(event -> {
            this.resetImportProgress((Task<?>) event.getSource());
            Exception tmpCause = (Exception) event.getSource().getException();
            MainViewController.LOGGER.log(Level.SEVERE, tmpCause.toString(), tmpCause);
            this.updateStatusBar(this.importerThread, Message.get("Status.importFailed"));
            this.isImportRunningProperty.setValue(false);
            Platform.runLater(() -> {
                GuiUtil.guiExceptionAlert(Message.get("Error.ExceptionAlert.Title"),
                        Message.get("Importer.FileImportExceptionAlert.Header"),
                        Message.get("Importer.FileImportExceptionAlert.Text"),
                        tmpCause);
            });
        });
        Task<List<MoleculeDataModel>> tmpImportTask = this.importTask;
        this.mainView.getStatusBar().getProgressBar().progressProperty().bind(tmpImportTask.progressProperty());
        tmpImportTask.messageProperty().addListener((anObservable, anOldMessage, aNewMessage) -> {
            if (tmpImportTask.isRunning() && aNewMessage != null && !aNewMessage.isBlank()) {
                this.mainView.getStatusBar().getStatusLabel().setText(aNewMessage);
            }
        });
        this.importerThread = new Thread(importTask);
        this.importerThread.setName(ThreadType.IMPORT_THREAD.getThreadName());
        this.importerThread.setUncaughtExceptionHandler(LogUtil.getUncaughtExceptionHandler());
        this.importerThread.setDaemon(false);
        this.importerThread.setPriority(Thread.currentThread().getPriority() - 2); //magic number
        this.isImportRunningProperty.setValue(true);
        this.updateStatusBar(this.importerThread, Message.get("Status.importing"));
        this.importerThread.start();
    }
    //
    /**
     * Exports the given type of file.
     *
     * @param anExportType Enum to specify what type of file to export
     */
    private void exportFile(Exporter.ExportTypes anExportType) {
        //safety net: without any tab, there is no data to export (the export menu should be disabled in this case)
        if (this.mainTabPane.getSelectionModel().getSelectedItem() == null) {
            GuiUtil.guiNoDataToExportAlert();
            return;
        }
        boolean tmpIsMoleculeExport = anExportType == Exporter.ExportTypes.MOLECULE_CSV_FILE
                || anExportType == Exporter.ExportTypes.MOLECULE_SD_FILE;
        //only the molecules selected in the molecules tab are exported
        List<MoleculeDataModel> tmpSelectedMolecules = tmpIsMoleculeExport
                ? Exporter.getSelectedMolecules(this.moleculeDataModelList)
                : new ArrayList<>(0);
        if (!tmpIsMoleculeExport && (this.mainTabPane.getSelectionModel().getSelectedItem()).getId().equals(TabNames.MOLECULES.toString())) {
            GuiUtil.guiConfirmationAlert(Message.get("Exporter.confirmationAlert.moleculesTabSelected.title"),
                    Message.get("Exporter.confirmationAlert.moleculesTabSelected.header"),
                    Message.get("Exporter.confirmationAlert.moleculesTabSelected.text"));
            return;
        }
        switch (anExportType) {
            case Exporter.ExportTypes.FRAGMENT_CSV_FILE, Exporter.ExportTypes.FRAGMENT_PDB_FILE, Exporter.ExportTypes.FRAGMENT_PDF_FILE, Exporter.ExportTypes.FRAGMENT_SINGLE_SD_FILE, FRAGMENT_MULTIPLE_SD_FILES:
                if (this.getItemsListOfSelectedFragmentationByTabId(TabNames.FRAGMENTS) == null ||
                        this.getItemsListOfSelectedFragmentationByTabId(TabNames.FRAGMENTS).isEmpty() ||
                        ((GridTabForTableView) mainTabPane.getSelectionModel().getSelectedItem()).getFragmentationNameOutOfTitle() == null) {
                    GuiUtil.guiNoDataToExportAlert();
                    return;
                }
                break;
            case Exporter.ExportTypes.ITEM_CSV_FILE, Exporter.ExportTypes.ITEM_PDF_FILE:
                if (this.getItemsListOfSelectedFragmentationByTabId(TabNames.ITEMIZATION) == null ||
                        this.getItemsListOfSelectedFragmentationByTabId(TabNames.ITEMIZATION).isEmpty() ||
                        this.moleculeDataModelList == null || this.moleculeDataModelList.isEmpty() ||
                        ((GridTabForTableView) mainTabPane.getSelectionModel().getSelectedItem()).getFragmentationNameOutOfTitle() == null) {
                    GuiUtil.guiNoDataToExportAlert();
                    return;
                }
                break;
            case Exporter.ExportTypes.MOLECULE_CSV_FILE, Exporter.ExportTypes.MOLECULE_SD_FILE:
                if (!this.isMoleculeExportPossible(tmpSelectedMolecules)) {
                    return;
                }
                break;
        }
        //the confirmation is shown before the destination is chosen; empty if the user cancelled the export
        Optional<Boolean> tmpGenerate2dAtomCoordinates = this.confirmStructureExport(anExportType, tmpSelectedMolecules.size());
        if (tmpGenerate2dAtomCoordinates.isEmpty()) {
            return;
        }
        Exporter tmpExporter = new Exporter(this.settingsContainer);
        if (this.isExportRunningProperty.get()) {
            this.interruptExport();
        }
        //returns null if file chooser dialog was cancelled
        File tmpExportFile = tmpExporter.openFileChooserForExportFileOrDir(this.primaryStage, anExportType,
                tmpIsMoleculeExport ? this.getImportedFileNameWithoutExtension()
                        : ((GridTabForTableView) this.mainTabPane.getSelectionModel().getSelectedItem()).getFragmentationNameOutOfTitle());
        if (tmpExportFile == null) {
            return;
        }
        //reassigned because variable needs to be effectively final to be used in the inner classes below
        boolean tmpGenerate2dAtomCoordinatesFinal = tmpGenerate2dAtomCoordinates.get();
        this.exportTask = new Task<>() {
            @Override
            protected List<String> call() throws Exception {
                return switch (anExportType) {
                    case Exporter.ExportTypes.FRAGMENT_CSV_FILE -> tmpExporter.exportCsvFile(
                            tmpExportFile,
                            MainViewController.this.getItemsListOfSelectedFragmentationByTabId(TabNames.FRAGMENTS),
                            ((GridTabForTableView) MainViewController.this.mainTabPane.getSelectionModel().getSelectedItem()).getFragmentationNameOutOfTitle(),
                            MainViewController.this.settingsContainer.getCsvExportSeparatorSettingCharacter(),
                            TabNames.FRAGMENTS
                    );
                    case Exporter.ExportTypes.FRAGMENT_PDB_FILE ->
                            tmpExporter.exportFragmentsAsChemicalFile(
                                    tmpExportFile,
                                    MainViewController.this.getItemsListOfSelectedFragmentationByTabId(TabNames.FRAGMENTS),
                                    ChemFileTypes.PDB,
                                    tmpGenerate2dAtomCoordinatesFinal
                            );
                    case Exporter.ExportTypes.FRAGMENT_PDF_FILE -> tmpExporter.exportPdfFile(
                            tmpExportFile,
                            MainViewController.this.getItemsListOfSelectedFragmentationByTabId(TabNames.FRAGMENTS),
                            MainViewController.this.moleculeDataModelList,
                            ((GridTabForTableView) MainViewController.this.mainTabPane.getSelectionModel().getSelectedItem()).getFragmentationNameOutOfTitle(),
                            MainViewController.this.importedFileName,
                            TabNames.FRAGMENTS
                    );
                    case Exporter.ExportTypes.FRAGMENT_SINGLE_SD_FILE ->
                            tmpExporter.exportFragmentsAsChemicalFile(
                                    tmpExportFile,
                                    MainViewController.this.getItemsListOfSelectedFragmentationByTabId(TabNames.FRAGMENTS),
                                    ChemFileTypes.SDF,
                                    tmpGenerate2dAtomCoordinatesFinal,
                                    true
                            );
                    case Exporter.ExportTypes.FRAGMENT_MULTIPLE_SD_FILES ->
                            tmpExporter.exportFragmentsAsChemicalFile(
                                    tmpExportFile,
                                    MainViewController.this.getItemsListOfSelectedFragmentationByTabId(TabNames.FRAGMENTS),
                                    ChemFileTypes.SDF,
                                    tmpGenerate2dAtomCoordinatesFinal,
                                    false
                            );
                    case Exporter.ExportTypes.ITEM_CSV_FILE -> tmpExporter.exportCsvFile(
                            tmpExportFile,
                            MainViewController.this.moleculeDataModelList,
                            ((GridTabForTableView) MainViewController.this.mainTabPane.getSelectionModel().getSelectedItem()).getFragmentationNameOutOfTitle(),
                            MainViewController.this.settingsContainer.getCsvExportSeparatorSettingCharacter(),
                            TabNames.ITEMIZATION
                    );
                    case Exporter.ExportTypes.ITEM_PDF_FILE -> tmpExporter.exportPdfFile(
                            tmpExportFile,
                            MainViewController.this.getItemsListOfSelectedFragmentationByTabId(TabNames.FRAGMENTS),
                            MainViewController.this.moleculeDataModelList,
                            ((GridTabForTableView) MainViewController.this.mainTabPane.getSelectionModel().getSelectedItem()).getFragmentationNameOutOfTitle(),
                            MainViewController.this.importedFileName,
                            TabNames.ITEMIZATION
                    );
                    case Exporter.ExportTypes.MOLECULE_CSV_FILE -> tmpExporter.exportStructuresAsCsvFile(
                            tmpExportFile,
                            tmpSelectedMolecules,
                            MainViewController.this.settingsContainer.getCsvExportSeparatorSettingCharacter(),
                            false
                    );
                    case Exporter.ExportTypes.MOLECULE_SD_FILE -> tmpExporter.exportStructuresAsSDFile(
                            tmpExportFile,
                            tmpSelectedMolecules,
                            tmpGenerate2dAtomCoordinatesFinal
                    );
                    default -> throw new UnsupportedOperationException("Unknown export type.");
                };
            }
        };
        this.exportTask.setOnSucceeded(event -> {
            this.isExportRunningProperty.setValue(false);
            this.updateStatusBar(this.exporterThread, Message.get("Status.finished"));
            List<String> tmpFailedExportFragments = this.exportTask.getValue();
            //all exports except the molecule exports concern fragments
            String tmpExportNotPossibleKeyPrefix = tmpIsMoleculeExport ? "Exporter.MoleculeExport.ExportNotPossible."
                    : "Exporter.FragmentsTab.ExportNotPossible.";
            if (tmpFailedExportFragments == null) {
                GuiUtil.guiMessageAlert(Alert.AlertType.WARNING,
                        Message.get(tmpExportNotPossibleKeyPrefix + "title"),
                        Message.get(tmpExportNotPossibleKeyPrefix + "header"),
                        null);
                return;
            }
            if (!tmpFailedExportFragments.isEmpty()) {
                StringBuilder tmpStringBuilder = new StringBuilder();
                for (String tmpFragmentName : tmpFailedExportFragments) {
                    tmpStringBuilder.append(tmpFragmentName).append("\n");
                }
                GuiUtil.guiExpandableAlert(
                        Alert.AlertType.WARNING.toString(),
                        Message.get(tmpExportNotPossibleKeyPrefix + "title"),
                        Message.get(tmpExportNotPossibleKeyPrefix + "header"),
                        tmpFailedExportFragments.size() + " " + Message.get(tmpExportNotPossibleKeyPrefix + "label"),
                        tmpStringBuilder.toString()
                );
            } else {
                //for exports into separate files, a new subdirectory of the chosen directory is created
                GuiUtil.guiExportFinishedAlert(tmpExporter.getActualExportDestination(tmpExportFile));
            }
        });
        this.exportTask.setOnCancelled(event -> {
            this.isExportRunningProperty.setValue(false);
            MainViewController.LOGGER.log(Level.SEVERE, "Export canceled");
            this.updateStatusBar(this.exporterThread, Message.get("Status.canceled"));
        });
        this.exportTask.setOnFailed(event -> {
            this.isExportRunningProperty.setValue(false);
            MainViewController.LOGGER.log(Level.WARNING, event.getSource().getException().toString(), event.getSource().getException());
            this.updateStatusBar(this.exporterThread, Message.get("Status.failed"));
            GuiUtil.guiMessageAlert(
                    Alert.AlertType.WARNING,
                    Message.get("Exporter.FragmentsTab.ExportNotPossible.title"),
                    Message.get("Exporter.FragmentsTab.ExportNotPossible.header"),
                    null);

        });
        this.exporterThread = new Thread(this.exportTask);
        this.exporterThread.setName(ThreadType.EXPORT_THREAD.getThreadName());
        this.exporterThread.setUncaughtExceptionHandler(LogUtil.getUncaughtExceptionHandler());
        this.exporterThread.setDaemon(false);
        this.exporterThread.setPriority(Thread.currentThread().getPriority() - 2); //magic number
        this.isExportRunningProperty.setValue(true);
        this.updateStatusBar(this.exporterThread, Message.get("Status.exporting"));
        this.exporterThread.start();
    }
    //
    /**
     * Checks whether molecules are available and selected for the molecule export. If there are no molecules, the user
     * is informed that there is no data to export; if there are molecules but none is selected, the user is informed
     * that only the selected molecules are exported.
     *
     * @param aSelectedMolecules molecules selected in the molecules tab
     * @return true if molecules are selected
     */
    private boolean isMoleculeExportPossible(List<MoleculeDataModel> aSelectedMolecules) {
        if (this.moleculeDataModelList == null || this.moleculeDataModelList.isEmpty()) {
            GuiUtil.guiNoDataToExportAlert();
            return false;
        }
        if (aSelectedMolecules.isEmpty()) {
            GuiUtil.guiMessageAlert(
                    Alert.AlertType.INFORMATION,
                    Message.get("Exporter.MessageAlert.NoMoleculesSelected.title"),
                    Message.get("Exporter.MessageAlert.NoMoleculesSelected.header"),
                    Message.get("Exporter.MessageAlert.NoMoleculesSelected.text")
            );
            return false;
        }
        return true;
    }
    //
    /**
     * Shows the confirmation alert before a structure export, see
     * {@link GuiUtil#guiStructureExportConfirmationAlert(String, String, String, boolean)}, if it is needed for the
     * given export type: for molecule exports, the hint that MORTAR holds all structures as SMILES codes only,
     * including the number of selected molecules; for fragment exports into SD or PDB files, the hint that fragments
     * have no atom coordinates, if at least one fragment has none. SD and PDB exports offer the generation of 2D atom
     * coordinates.
     *
     * @param anExportType type of the export
     * @param aNumberOfSelectedMolecules number of molecules selected for a molecule export
     * @return empty if the user cancelled the export; otherwise, whether 2D atom coordinates should be generated
     * (false if no alert is needed)
     */
    private Optional<Boolean> confirmStructureExport(Exporter.ExportTypes anExportType, int aNumberOfSelectedMolecules) {
        return switch (anExportType) {
            case Exporter.ExportTypes.MOLECULE_CSV_FILE, Exporter.ExportTypes.MOLECULE_SD_FILE ->
                    GuiUtil.guiStructureExportConfirmationAlert(
                            Message.get("Exporter.ConfirmationAlert.MoleculeExport.title"),
                            Message.get("Exporter.ConfirmationAlert.MoleculeExport.header"),
                            GuiUtil.getStructureExportConfirmationText(true, true, String.format(
                                    Message.get("Exporter.ConfirmationAlert.MoleculeExport.selectionText"),
                                    aNumberOfSelectedMolecules, this.moleculeDataModelList.size())),
                            anExportType == Exporter.ExportTypes.MOLECULE_SD_FILE);
            case Exporter.ExportTypes.FRAGMENT_PDB_FILE, Exporter.ExportTypes.FRAGMENT_SINGLE_SD_FILE,
                 Exporter.ExportTypes.FRAGMENT_MULTIPLE_SD_FILES ->
                    ChemUtil.checkMoleculeListForCoordinates(this.getItemsListOfSelectedFragmentationByTabId(TabNames.FRAGMENTS))
                            ? Optional.of(false)
                            : GuiUtil.guiStructureExportConfirmationAlert(
                                    Message.get("Exporter.ConfirmationAlert.FragmentExport.title"),
                                    Message.get("Exporter.ConfirmationAlert.FragmentExport.header"),
                                    GuiUtil.getStructureExportConfirmationText(false, false, null),
                                    true);
            default -> Optional.of(false);
        };
    }
    //
    /**
     * Returns the name of the last imported file without its file extension to be used as proposal for export file
     * names. If no file has been imported, {@link MiscUtil#ID_PREFIX_DEFAULT} ("MORTAR") is returned.
     *
     * @return name of the imported file without extension
     */
    private String getImportedFileNameWithoutExtension() {
        if (this.importedFileName == null || this.importedFileName.isBlank()) {
            return MiscUtil.ID_PREFIX_DEFAULT;
        }
        return FileUtil.getFileNameWithoutExtension(new File(this.importedFileName));
    }
    //
    /**
     * Opens settings view for fragmentation settings.
     */
    private void openFragmentationSettingsView() {
        new FragmentationSettingsViewController(this.primaryStage,
                this.fragmentationService.getFragmenters(),
                this.fragmentationService.getSelectedFragmenter().getFragmentationAlgorithmDisplayName(),
                this.configuration);
    }
    //
    /**
     * Opens PipelineSettingsView.
     */
    private void openPipelineSettingsView() {
        PipelineSettingsViewController tmpPipelineSettingsViewController =
                new PipelineSettingsViewController(this.primaryStage, this.fragmentationService, !this.moleculeDataModelList.isEmpty(), this.isFragmentationRunning, this.configuration);
        if (tmpPipelineSettingsViewController.isFragmentationStarted()) {
            this.startFragmentation(tmpPipelineSettingsViewController.isFragmentationStarted());
        }
    }
    //
    /**
     * Opens HistogramView.
     */
    private void openHistogramView()  {
        List<MoleculeDataModel> tmpMoleculesList = this.getItemsListOfSelectedFragmentationByTabId(TabNames.FRAGMENTS);
        List<FragmentDataModel> tmpFragmentsList = new ArrayList<>(tmpMoleculesList.size());
        for (MoleculeDataModel tmpMolecule : tmpMoleculesList) {
            tmpFragmentsList.add((FragmentDataModel) tmpMolecule);
        }
        String tmpFragmentationName = ((GridTabForTableView) this.mainTabPane.getSelectionModel().getSelectedItem())
                .getFragmentationNameOutOfTitle();
        this.viewToolsManager.openHistogramView(this.primaryStage, tmpFragmentsList, tmpFragmentationName);
    }
    //
    /**
     * Opens settings view for global settings.
     */
    private void openGlobalSettingsView() {
        SettingsViewController tmpSettingsViewController = new SettingsViewController(this.primaryStage, this.settingsContainer, this.configuration);
        Platform.runLater(() -> {
            if (tmpSettingsViewController.hasRowsPerPageChanged()) {
                for (Tab tmpTab : this.mainTabPane.getTabs()) {
                    // type of generic not given because it does not matter here, only the size of the items list
                    TableView<?> tmpTableView = ((GridTabForTableView) tmpTab).getTableView();
                    int tmpListSize = ((IDataTableView) tmpTableView).getItemsList().size();
                    int tmpPageIndex = ((GridTabForTableView) tmpTab).getPagination().getCurrentPageIndex();
                    int tmpRowsPerPage = this.settingsContainer.getRowsPerPageSetting();
                    int tmpPageCount = tmpListSize / tmpRowsPerPage;
                    if (tmpListSize % tmpRowsPerPage > 0) {
                        tmpPageCount++;
                    }
                    if (tmpPageIndex > tmpPageCount) {
                        tmpPageIndex = tmpPageCount;
                    }
                    /*
                    the following might cause "javafx.scene.control.skin.VirtualFlow addTrailingCells
                    INFO: index exceeds maxCellCount. Check size calculations for class javafx.scene.control.TableRow"
                    when the new rows per page value is smaller than the older one, but it is not a real problem;
                    the refreshed GUI just needs to "scroll" to a different position
                    */
                    ((GridTabForTableView) tmpTab).getPagination().setPageCount(tmpPageCount);
                    ((GridTabForTableView) tmpTab).getPagination().setCurrentPageIndex(tmpPageIndex);
                    ((GridTabForTableView) tmpTab).getTableView().refresh();
                    GuiUtil.setImageStructureHeight(((GridTabForTableView) tmpTab).getTableView(), ((GridTabForTableView) tmpTab).getTableView().getHeight(), this.settingsContainer.getRowsPerPageSetting());
                    ((GridTabForTableView) tmpTab).getTableView().refresh();
                }
            }
            if (tmpSettingsViewController.hasKeepAtomContainerInDataModelChanged()) {
                for (MoleculeDataModel tmpMoleculeDataModel : this.moleculeDataModelList) {
                    tmpMoleculeDataModel.setKeepAtomContainer(this.settingsContainer.getKeepAtomContainerInDataModelSetting());
                }
                for (ObservableList<FragmentDataModel> tmpFragmentDataModelList : this.mapOfFragmentDataModelLists.values()) {
                    for (FragmentDataModel tmpFragmentDataModel : tmpFragmentDataModelList) {
                        tmpFragmentDataModel.setKeepAtomContainer(this.settingsContainer.getKeepAtomContainerInDataModelSetting());
                    }
                }
            }
        });
    }
    //
    /**
     * Opens OverviewView.
     *
     * @param aDataSource Source of the data to be shown in the overview view
     */
    private void openOverviewView(OverviewViewController.DataSources aDataSource) {
        try {
            switch (aDataSource) {
                case OverviewViewController.DataSources.MOLECULES_TAB -> {
                    if (!(this.mainTabPane.getSelectionModel().getSelectedItem().getId().equals(TabNames.MOLECULES.toString())))
                        //should not happen
                        throw new IllegalStateException();
                    //the name of the imported file is part of the title, like the fragmentation name for fragments
                    this.viewToolsManager.openOverviewView(
                            this.primaryStage,
                            aDataSource,
                            ((GridTabForTableView) mainTabPane.getSelectionModel().getSelectedItem()).getTitle()
                                    + " - " + this.getImportedFileNameWithoutExtension(),
                            getItemsListOfSelectedFragmentationByTabId(TabNames.MOLECULES)
                    );
                }
                case OverviewViewController.DataSources.FRAGMENTS_TAB -> {
                    if (!(this.mainTabPane.getSelectionModel().getSelectedItem().getId().equals(TabNames.FRAGMENTS.toString())))
                        //should not happen
                        throw new IllegalStateException();
                    this.viewToolsManager.openOverviewView(
                            this.primaryStage,
                            aDataSource,
                            ((GridTabForTableView) mainTabPane.getSelectionModel().getSelectedItem()).getTitle(),
                            this.getItemsListOfSelectedFragmentationByTabId(TabNames.FRAGMENTS)
                    );
                }
                case OverviewViewController.DataSources.PARENT_MOLECULES_SAMPLE -> {
                    if (!(this.mainTabPane.getSelectionModel().getSelectedItem().getId().equals(TabNames.FRAGMENTS.toString())))
                        //should not happen
                        throw new IllegalStateException();
                    //Parent-Molecules of the Fragments-Tab (showing all fragments of one molecule in the overview view)
                    GridTabForTableView tmpSelectedTab = (GridTabForTableView) this.mainTabPane.getSelectionModel().getSelectedItem();
                    //IllegalStateException if there is more than one cell selected
                    if (((TableView<?>) tmpSelectedTab.getTableView()).getSelectionModel().getSelectedCells().size() > 1) {
                        //should not happen
                        throw new IllegalStateException();
                    }
                    //getting the data for the overview view
                    List<MoleculeDataModel> tmpDataForOverviewView = new ArrayList<>();
                    int tmpSelectedRowIndex = ((TableView<?>) tmpSelectedTab.getTableView()).getSelectionModel().getSelectedCells().getFirst().getRow();
                    int tmpIndexInDataList = tmpSelectedTab.getPagination().getCurrentPageIndex() * this.settingsContainer.getRowsPerPageSetting() + tmpSelectedRowIndex;
                    //adding the fragment itself
                    tmpDataForOverviewView.add(((IDataTableView) tmpSelectedTab.getTableView()).getItemsList().get(tmpIndexInDataList));
                    //adding the sample of parent molecules
                    tmpDataForOverviewView.addAll(((FragmentDataModel) ((IDataTableView) tmpSelectedTab.getTableView()).getItemsList().get(tmpIndexInDataList)).getParentMolecules());
                    this.viewToolsManager.openOverviewView(
                            this.primaryStage,
                            OverviewViewController.DataSources.PARENT_MOLECULES_SAMPLE,
                            null,
                            tmpDataForOverviewView
                    );
                }
                case OverviewViewController.DataSources.ITEM_WITH_FRAGMENTS_SAMPLE -> {
                    if (!(this.mainTabPane.getSelectionModel().getSelectedItem().getId().equals(TabNames.ITEMIZATION.toString())))
                        //should not happen
                        throw new IllegalStateException();
                    //Items-Tab (showing all fragments of one molecule in the overview view)
                    GridTabForTableView tmpSelectedTab = (GridTabForTableView) this.mainTabPane.getSelectionModel().getSelectedItem();
                    //IllegalStateException if there is more than one cell selected
                    if (((TableView<?>) tmpSelectedTab.getTableView()).getSelectionModel().getSelectedCells().size() > 1) {
                        //should not happen
                        throw new IllegalStateException();
                    }
                    //getting the data for the overview view
                    List<MoleculeDataModel> tmpDataForOverviewView = new ArrayList<>();
                    int tmpSelectedRowIndex = ((TableView<?>) tmpSelectedTab.getTableView()).getSelectionModel().getSelectedCells().getFirst().getRow();
                    int tmpIndexInDataList = tmpSelectedTab.getPagination().getCurrentPageIndex() * this.settingsContainer.getRowsPerPageSetting() + tmpSelectedRowIndex;
                    //adding the item itself
                    tmpDataForOverviewView.add(((IDataTableView) tmpSelectedTab.getTableView()).getItemsList().get(tmpIndexInDataList));
                    //adding the sample of fragments
                    tmpDataForOverviewView.addAll(((IDataTableView) tmpSelectedTab.getTableView()).getItemsList().get(tmpIndexInDataList).getFragmentsOfSpecificFragmentation(tmpSelectedTab.getFragmentationNameOutOfTitle()));
                    this.viewToolsManager.openOverviewView(
                            this.primaryStage,
                            OverviewViewController.DataSources.ITEM_WITH_FRAGMENTS_SAMPLE,
                            null,
                            tmpDataForOverviewView
                    );
                }
                default -> {
                    //should not happen
                    throw new IllegalStateException();
                }
            }
        } catch (IllegalStateException anIllegalStateException) {
            MainViewController.LOGGER.log(Level.SEVERE, anIllegalStateException.toString(), anIllegalStateException);
            return;
        }
        //
        int tmpIndexOfMoleculeDataModelToReturnTo = this.viewToolsManager.getCachedIndexOfStructureInMoleculeDataModelList();
        //since -1 is returned, if no specific structure should be shown
        if (tmpIndexOfMoleculeDataModelToReturnTo >= 0) {
            //go to page showing the structure of the MoleculeDataModel with the given index
            int tmpNewPageIndex = tmpIndexOfMoleculeDataModelToReturnTo / this.settingsContainer.getRowsPerPageSetting();
            ((GridTabForTableView) this.mainTabPane.getSelectionModel().getSelectedItem()).getPagination()
                    .setCurrentPageIndex(tmpNewPageIndex);
            // unnecessary to provide generic type
            TableView tmpSelectedTabTableView = ((GridTabForTableView) this.mainTabPane.getSelectionModel()
                    .getSelectedItem()).getTableView();
            if (tmpSelectedTabTableView.getClass() == MoleculesDataTableView.class) {
                //select structure cell
                int tmpRowIndexOfStructure = tmpIndexOfMoleculeDataModelToReturnTo
                        % this.settingsContainer.getRowsPerPageSetting();
                tmpSelectedTabTableView.getSelectionModel().clearSelection();
                tmpSelectedTabTableView.getSelectionModel().select(tmpRowIndexOfStructure,
                        ((MoleculesDataTableView) tmpSelectedTabTableView).getStructureColumn());
            } else if (tmpSelectedTabTableView.getClass() == FragmentsDataTableView.class) {
                //select structure cell
                int tmpRowIndexOfStructure = tmpIndexOfMoleculeDataModelToReturnTo
                        % this.settingsContainer.getRowsPerPageSetting();
                tmpSelectedTabTableView.getSelectionModel().clearSelection();
                tmpSelectedTabTableView.getSelectionModel().select(tmpRowIndexOfStructure,
                        ((FragmentsDataTableView) tmpSelectedTabTableView).getStructureColumn());
            }
        }
        this.viewToolsManager.resetCachedIndexOfStructureInMoleculeDataModelList();
    }
    //
    /**
     * Opens molecules tab.
     */
    private void openMoleculesTab() {
        this.moleculesDataTableView = new MoleculesDataTableView(this.configuration);
        this.moleculesDataTableView.setItemsList(this.moleculeDataModelList);
        GridTabForTableView tmpMoleculesTab = new GridTabForTableView(Message.get("MainTabPane.moleculesTab.title"), TabNames.MOLECULES.name(), this.moleculesDataTableView);
        this.mainTabPane.getTabs().add(tmpMoleculesTab);
        Pagination tmpPagination = this.createPaginationWithSuitablePageCount(this.moleculeDataModelList.size());
        tmpPagination.setPageFactory(pageIndex -> this.moleculesDataTableView.createMoleculeTableViewPage(pageIndex, this.settingsContainer));
        tmpMoleculesTab.addPaginationToGridPane(tmpPagination);
        HBox tmpFragmentationButtonsHBox = new HBox();
        tmpFragmentationButtonsHBox.setPadding(new Insets(GuiDefinitions.GUI_INSETS_VALUE, GuiDefinitions.GUI_INSETS_VALUE, GuiDefinitions.GUI_INSETS_VALUE, GuiDefinitions.GUI_INSETS_VALUE));
        tmpFragmentationButtonsHBox.setSpacing(GuiDefinitions.GUI_SPACING_VALUE);
        tmpFragmentationButtonsHBox.setAlignment(Pos.CENTER_LEFT);
        ComboBox<String> tmpFragmentationAlgorithmComboBox = new ComboBox<>();
        for (IMoleculeFragmenter tmpFragmenter : this.fragmentationService.getFragmenters()) {
            tmpFragmentationAlgorithmComboBox.getItems().add(tmpFragmenter.getFragmentationAlgorithmDisplayName());
        }
        tmpFragmentationAlgorithmComboBox.setVisibleRowCount(tmpFragmentationAlgorithmComboBox.getItems().size());
        tmpFragmentationAlgorithmComboBox.setPrefWidth(GuiDefinitions.GUI_SETTING_COMBO_BOX_PREF_WIDTH_VALUE);
        tmpFragmentationAlgorithmComboBox.setMinWidth(GuiDefinitions.GUI_SETTING_COMBO_BOX_PREF_WIDTH_VALUE);
        tmpFragmentationAlgorithmComboBox.setMaxWidth(GuiDefinitions.GUI_SETTING_COMBO_BOX_PREF_WIDTH_VALUE);
        tmpFragmentationAlgorithmComboBox.setPrefHeight(GuiDefinitions.GUI_BUTTON_HEIGHT_VALUE);
        tmpFragmentationAlgorithmComboBox.setTooltip(GuiUtil.createTooltip(Message.get("MainTabPane.moleculesTab.fragmentationAlgorithmComboBox.tooltip")));
        //bidirectional bindings use weak listeners, so the box of a discarded molecules tab does not stay registered
        // at the fragmentation service
        tmpFragmentationAlgorithmComboBox.valueProperty().bindBidirectional(this.fragmentationService.selectedFragmenterDisplayNameProperty());
        //the binding only updates the display name property, the fragmenter itself must be set separately; a listener
        // on the value is used instead of an action event handler because the latter is only called once the box
        // has been rendered
        tmpFragmentationAlgorithmComboBox.valueProperty().addListener((anObservable, anOldValue, aNewValue) -> {
            if (!Objects.isNull(aNewValue)) {
                this.fragmentationService.setSelectedFragmenter(aNewValue);
            }
        });
        tmpFragmentationButtonsHBox.getChildren().add(tmpFragmentationAlgorithmComboBox);
        this.fragmentationButton = GuiUtil.getButtonOfStandardSize(Message.get("MainTabPane.moleculesTab.fragmentButton.text"));
        Tooltip tmpTooltip = GuiUtil.createTooltip("");
        tmpTooltip.textProperty().bind(Bindings.format(Message.get("MainTabPane.moleculesTab.fragmentButton.tooltip"), this.fragmentationService.selectedFragmenterDisplayNameProperty()));
        this.fragmentationButton.setTooltip(tmpTooltip);
        //a cancelled fragmentation may still be terminating when a new molecules tab is created, e.g. after an import
        this.fragmentationButton.setDisable(this.isFragmentationRunning);
        //the algorithm must not be changed while a fragmentation is running, the box would name the wrong algorithm
        tmpFragmentationAlgorithmComboBox.disableProperty().bind(this.fragmentationButton.disableProperty());
        tmpFragmentationButtonsHBox.getChildren().add(this.fragmentationButton);
        this.cancelFragmentationButton = GuiUtil.getButtonOfStandardSize(Message.get("MainTabPane.moleculesTab.cancelFragmentationButton.text"));
        this.cancelFragmentationButton.setTooltip(GuiUtil.createTooltip(Message.get("MainTabPane.moleculesTab.cancelFragmentationButton.tooltip")));
        this.cancelFragmentationButton.setVisible(false);
        //the cancel button takes the place of the fragmentation button while a fragmentation is running, both next to
        // each other would overlap with the pagination control at minimum window width
        this.cancelFragmentationButton.managedProperty().bind(this.cancelFragmentationButton.visibleProperty());
        this.fragmentationButton.visibleProperty().bind(this.cancelFragmentationButton.visibleProperty().not());
        this.fragmentationButton.managedProperty().bind(this.fragmentationButton.visibleProperty());
        tmpFragmentationButtonsHBox.getChildren().add(this.cancelFragmentationButton);
        tmpMoleculesTab.addNodeToGridPane(tmpFragmentationButtonsHBox, 0, 1, 1, 1);
        this.fragmentationButton.setOnAction(event -> this.startFragmentation());
        this.cancelFragmentationButton.setOnAction(event -> this.interruptFragmentation());
        HBox tmpViewButtonsHBox = new HBox();
        tmpViewButtonsHBox.setPadding(new Insets(GuiDefinitions.GUI_INSETS_VALUE, GuiDefinitions.GUI_INSETS_VALUE, GuiDefinitions.GUI_INSETS_VALUE, GuiDefinitions.GUI_INSETS_VALUE));
        tmpViewButtonsHBox.setSpacing(GuiDefinitions.GUI_SPACING_VALUE);
        tmpViewButtonsHBox.setAlignment(Pos.CENTER_RIGHT);
        tmpViewButtonsHBox.setMaxWidth(GuiDefinitions.GUI_GRIDPANE_FOR_NODE_ALIGNMENT_THIRD_COL_WIDTH);
        Button tmpOpenOverviewViewButton = GuiUtil.getButtonOfStandardSize(Message.get("MainView.showOverviewViewButton.text"));
        tmpOpenOverviewViewButton.setTooltip(GuiUtil.createTooltip(Message.get("MainView.showOverviewViewButton.tooltip")));
        tmpViewButtonsHBox.getChildren().add(tmpOpenOverviewViewButton);
        tmpMoleculesTab.addNodeToGridPane(tmpViewButtonsHBox, 2, 1, 1, 1);
        tmpOpenOverviewViewButton.setOnAction(event -> this.openOverviewView(OverviewViewController.DataSources.MOLECULES_TAB));
        this.moleculesDataTableView.addTableViewHeightListener(this.settingsContainer);
        this.moleculesDataTableView.getCopyMenuItem().setOnAction(event -> GuiUtil.copySelectedTableViewCellsToClipboard(this.moleculesDataTableView));
        this.moleculesDataTableView.setOnKeyPressed(event -> {
            if (GuiDefinitions.KEY_CODE_COPY.match(event)) {
                GuiUtil.copySelectedTableViewCellsToClipboard(this.moleculesDataTableView);
            }
        });
        int tmpRowsPerPage = this.settingsContainer.getRowsPerPageSetting();
        this.moleculesDataTableView.setOnSort((EventHandler<SortEvent<TableView>>) event ->
                GuiUtil.sortTableViewGlobally(event, tmpPagination, tmpRowsPerPage));
        this.moleculesDataTableView.widthProperty().addListener((observable, oldValue, newValue) -> {
            for(Object tmpObject : this.moleculesDataTableView.getItems()) {
                ((MoleculeDataModel) tmpObject).setStructureImageWidth(this.moleculesDataTableView.getStructureColumn().getWidth());
            }
        });
    }
    //
    /**
     * Creates a new JavaFx pagination control that is configured with a suitable page count for the given number
     * of molecules/fragments taking into account the rows per page setting. Also sets the MORTAR custom pagination skin
     * as skin of the new pagination instance and configures its growth behavior. The page factory is *NOT* set.
     *
     * @param aListSize number of molecules/fragments to display
     * @return configured pagination control instance
     */
    private Pagination createPaginationWithSuitablePageCount(int aListSize) {
        int tmpRowsPerPage = this.settingsContainer.getRowsPerPageSetting();
        int tmpPageCount = aListSize / tmpRowsPerPage;
        if (aListSize % tmpRowsPerPage > 0) {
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
    //
    /**
     * Cancels import task and interrupts the corresponding thread.
     */
    private void interruptImport() {
        this.importTask.cancel();
        this.importerThread.interrupt();
    }
    //
    /**
     * Unbinds the status bar progress bar from the given import task and resets it to an indeterminate progress, as
     * shown for all other background tasks. Does nothing if a newer import task has replaced the given one already.
     *
     * @param anImportTask the finished, failed, or cancelled import task
     */
    private void resetImportProgress(Task<?> anImportTask) {
        if (this.importTask != anImportTask) {
            return;
        }
        ProgressBar tmpProgressBar = this.mainView.getStatusBar().getProgressBar();
        tmpProgressBar.progressProperty().unbind();
        tmpProgressBar.setProgress(ProgressBar.INDETERMINATE_PROGRESS);
    }
    //
    /**
     * Cancels export task and interrupts the corresponding thread.
     */
    private void interruptExport() {
        this.exportTask.cancel();
        this.exporterThread.interrupt();
    }
    //
    /**
     * Gets called by the cancel fragmentation button. The fragmentation button stays disabled until the fragmentation
     * thread has terminated, see {@link #releaseFragmentationControlsAfterCancellation(Task)}. Does nothing if the
     * cancellation of the current fragmentation was already requested.
     */
    private void interruptFragmentation() {
        if (this.isFragmentationCancellationRequested) {
            //the cancelled fragmentation is still stopping, its thread releases the controls when it has terminated
            return;
        }
        this.isFragmentationCancellationRequested = true;
        //cancel() of the task was overridden to shut down the executor service in FragmentationService
        this.parallelFragmentationMainTask.cancel(true);
        this.cancelFragmentationButton.setVisible(false);
        if (Objects.isNull(this.fragmentationThread) || !this.fragmentationThread.isAlive()) {
            //the thread has already ended (or was never started) without the controls being released, e.g. because
            // of an exception in the success handler of the task, so nothing else would release them anymore
            this.releaseFragmentationControlsAfterCancellation(this.parallelFragmentationMainTask);
        }
    }
    //
    /**
     * Enables the fragmentation button again after the cancellation of a fragmentation was requested. Must be called
     * in the JavaFX application thread when the fragmentation thread has terminated. Cancelling a task only requests
     * its termination, the thread may still be working in the fragmentation service for a moment and write its results
     * there afterwards. A new fragmentation must therefore not be started before, otherwise both would write to the
     * same service variables. This applies whatever state the task ends in, because the request can come too late to
     * cancel it. Does nothing if no cancellation was requested (the event handlers of the task take care of that) or
     * if the given task is not the current fragmentation task anymore.
     *
     * @param aTask the task the terminated fragmentation thread was running
     */
    private void releaseFragmentationControlsAfterCancellation(Task<Void> aTask) {
        if (aTask == this.parallelFragmentationMainTask && this.isFragmentationCancellationRequested) {
            this.fragmentationButton.setDisable(false);
            this.isFragmentationRunning = false;
        }
    }
    //
    /**
     * Starts fragmentation for only one algorithm.
     */
    private void startFragmentation() {
        this.startFragmentation(false);
    }
    //
    /**
     * Starts fragmentation task and opens fragment and itemization tabs.
     */
    private void startFragmentation(boolean isPipelining) {
        long tmpStartTime = System.nanoTime();
        MainViewController.LOGGER.info("Start of method startFragmentation");
        List<MoleculeDataModel> tmpSelectedMolecules = this.moleculeDataModelList.stream().filter(MoleculeDataModel::isSelected).toList();
        int tmpNumberOfCores = this.settingsContainer.getNumberOfTasksForFragmentationSetting();
        boolean tmpIsKeepLastFragmentSetting = this.settingsContainer.isKeepLastFragmentSetting();
        boolean tmpIsStereoChemRegarded = this.settingsContainer.getRegardStereochemistrySetting();
        try {
            this.isFragmentationCancellationRequested = false;
            this.fragmentationButton.setDisable(true);
            this.cancelFragmentationButton.setVisible(true);
            this.parallelFragmentationMainTask = new Task<>() {
                @Override
                protected Void call() throws Exception {
                    if (isPipelining) {
                        MainViewController.this.fragmentationService.startPipelineFragmentation(tmpSelectedMolecules,
                                tmpNumberOfCores, tmpIsStereoChemRegarded, tmpIsKeepLastFragmentSetting);
//                        fragmentationService.startPipelineFragmentationMolByMol(tmpSelectedMolecules, tmpNumberOfCores);
                    } else {
                        MainViewController.this.fragmentationService.startSingleFragmentation(tmpSelectedMolecules,
                                tmpNumberOfCores, tmpIsStereoChemRegarded);
                    }
                    return null;
                }
                //
                @Override
                public boolean cancel(boolean anInterruptThread) {
                    MainViewController.this.fragmentationService.abortExecutor();
                    return super.cancel(anInterruptThread);
                }
            };
            this.parallelFragmentationMainTask.setOnSucceeded(event ->
                //note: setOnSucceeded() takes place in the JavaFX GUI thread again but still runLater() is necessary to wait
                // for the thread to be free for the update
                Platform.runLater(() -> {
                    try {
                        ObservableList<FragmentDataModel> tmpObservableFragments = FXCollections.observableArrayList();
                        Set<String> tmpKeys = this.fragmentationService.getFragments().keySet();
                        for (String tmpKey : tmpKeys) {
                            tmpObservableFragments.add(this.fragmentationService.getFragments().get(tmpKey));
                        }
                        this.mapOfFragmentDataModelLists.put(this.fragmentationService.getCurrentFragmentationName(), tmpObservableFragments);
                        this.addFragmentationResultTabs(this.fragmentationService.getCurrentFragmentationName());
                        this.updateStatusBar(this.fragmentationThread, Message.get("Status.finished"));
                        this.mainView.getMainMenuBar().getExportMenu().setDisable(false);
                        this.mainView.getMainMenuBar().getFragmentsExportMenu().setDisable(false);
                        this.mainView.getMainMenuBar().getItemsExportMenu().setDisable(false);
                        this.mainView.getMainMenuBar().getHistogramViewerMenuItem().setDisable(false);
                        this.fragmentationButton.setDisable(false);
                        this.cancelFragmentationButton.setVisible(false);
                        this.isFragmentationRunning = false;
                        long tmpEndTime = System.nanoTime();
                        MainViewController.LOGGER.info("End of method startFragmentation after " + (tmpEndTime - tmpStartTime) / 1000000000.0 + " seconds.");
                    } catch (Exception anException) {
                        MainViewController.LOGGER.log(Level.SEVERE, anException.toString(), anException);
                    }
                })
            );
            this.parallelFragmentationMainTask.setOnCancelled(event -> {
                this.updateStatusBar(this.fragmentationThread, Message.get("Status.canceled"));
                //note: the export functions give a warning to the user should the fragment set be empty
                this.mainView.getMainMenuBar().getExportMenu().setDisable(false);
                this.mainView.getMainMenuBar().getFragmentsExportMenu().setDisable(false);
                this.mainView.getMainMenuBar().getItemsExportMenu().setDisable(false);
                //the fragmentation button is enabled again as soon as the fragmentation thread has terminated
                this.cancelFragmentationButton.setVisible(false);
                MainViewController.LOGGER.info("Fragmentation cancelled by user.");
            });
            // see also how exceptions thrown in the task's sub-tasks are handled in startFragmentation()
            this.parallelFragmentationMainTask.setOnFailed(event -> {
                this.updateStatusBar(this.fragmentationThread, Message.get("Status.failed"));
                //note: the export functions give a warning to the user should the fragment set be empty
                this.mainView.getMainMenuBar().getExportMenu().setDisable(false);
                this.mainView.getMainMenuBar().getFragmentsExportMenu().setDisable(false);
                this.mainView.getMainMenuBar().getItemsExportMenu().setDisable(false);
                this.fragmentationButton.setDisable(false);
                this.cancelFragmentationButton.setVisible(false);
                this.isFragmentationRunning = false;
                Exception tmpCause = (Exception) event.getSource().getException();
                MainViewController.LOGGER.log(Level.SEVERE, tmpCause.toString(), tmpCause);
                Platform.runLater(() -> {
                    GuiUtil.guiExceptionAlert(Message.get("MainViewController.FragmentationError.Title"),
                            Message.get("MainViewController.FragmentationError.Header"),
                            Message.get("MainViewController.FragmentationError.Content"),
                            tmpCause);
                });
            });
            Task<Void> tmpFragmentationTask = this.parallelFragmentationMainTask;
            this.fragmentationThread = new Thread(() -> {
                try {
                    tmpFragmentationTask.run();
                } finally {
                    //run() only returns after the task has left the fragmentation service, also if it was cancelled
                    Platform.runLater(() -> this.releaseFragmentationControlsAfterCancellation(tmpFragmentationTask));
                }
            });
            this.fragmentationThread.setName(ThreadType.FRAGMENTATION_THREAD.getThreadName());
            this.fragmentationThread.setUncaughtExceptionHandler(LogUtil.getUncaughtExceptionHandler());
            this.fragmentationThread.setPriority(Thread.currentThread().getPriority() - 2); //magic number, do not touch
            this.updateStatusBar(this.fragmentationThread, Message.get("Status.running"));
            this.isFragmentationRunning = true;
            this.fragmentationThread.start();
        } catch (Exception anException) {
            MainViewController.LOGGER.log(Level.SEVERE, anException.toString(), anException);
            GuiUtil.guiExceptionAlert(Message.get("MainViewController.FragmentationError.Title"),
                    Message.get("MainViewController.FragmentationError.Header"),
                    Message.get("MainViewController.FragmentationError.Content"),
                    anException);
        }
    }
    //
    /**
     * Adds a tab for fragments and a tab for items (results of fragmentation).
     *
     * @param aFragmentationName name of the fragmentation process
     */
    private void addFragmentationResultTabs(String aFragmentationName) {
        //fragments tab
        Tab tmpFragmentsTab = this.createFragmentsTab(aFragmentationName);
        //itemization tab
        Tab tmpItemsTab = this.createItemsTab(aFragmentationName);
        this.mainTabPane.getSelectionModel().select(tmpFragmentsTab);
    }
    //
    /**
     * Creates and returns a tab, which visualizes the resulting fragments of the fragmentation with given name.
     *
     * @param aFragmentationName String, unique name for fragmentation job
     * @return Tab
     */
    private Tab createFragmentsTab(String aFragmentationName){
        FragmentsDataTableView tmpFragmentsDataTableView = new FragmentsDataTableView(this.configuration);
        GridTabForTableView tmpFragmentsTab = new GridTabForTableView(Message.get("MainTabPane.fragmentsTab.title") + " - " + aFragmentationName, TabNames.FRAGMENTS.name(), tmpFragmentsDataTableView);
        this.mainTabPane.getTabs().add(tmpFragmentsTab);
        ObservableList<MoleculeDataModel> tmpList = FXCollections.observableArrayList(this.mapOfFragmentDataModelLists.get(aFragmentationName));
        for (MoleculeDataModel tmpMoleculeDataModel : tmpList) {
            tmpMoleculeDataModel.setStructureImageWidth(tmpFragmentsDataTableView.getStructureColumn().getWidth());
        }
        tmpFragmentsDataTableView.setItemsList(tmpList);
        Pagination tmpPagination = this.createPaginationWithSuitablePageCount(tmpList.size());
        tmpPagination.setPageFactory(pageIndex -> tmpFragmentsDataTableView.createFragmentsTableViewPage(pageIndex, this.settingsContainer));
        tmpFragmentsTab.addPaginationToGridPane(tmpPagination);
        Button tmpExportCsvButton = GuiUtil.getButtonOfStandardSize(Message.get("MainTabPane.fragments.buttonCSV.txt"));
        tmpExportCsvButton.setTooltip(GuiUtil.createTooltip(Message.get("MainTabPane.fragments.buttonCSV.tooltip")));
        Button tmpExportPdfButton = GuiUtil.getButtonOfStandardSize(Message.get("MainTabPane.fragments.buttonPDF.txt"));
        tmpExportPdfButton.setTooltip(GuiUtil.createTooltip(Message.get("MainTabPane.fragments.buttonPDF.tooltip")));
        Button tmpCancelExportButton = GuiUtil.getButtonOfStandardSize(Message.get("MainTabPane.fragments.buttonCancelExport.txt"));
        tmpCancelExportButton.setTooltip(GuiUtil.createTooltip(Message.get("MainTabPane.fragments.buttonCancelExport.tooltip")));
        tmpCancelExportButton.visibleProperty().bind(this.isExportRunningProperty);
        HBox tmpExportButtonsHBox = new HBox();
        tmpExportButtonsHBox.setPadding(new Insets(GuiDefinitions.GUI_INSETS_VALUE, GuiDefinitions.GUI_INSETS_VALUE, GuiDefinitions.GUI_INSETS_VALUE, GuiDefinitions.GUI_INSETS_VALUE));
        tmpExportButtonsHBox.setSpacing(GuiDefinitions.GUI_SPACING_VALUE);
        tmpExportButtonsHBox.setAlignment(Pos.CENTER_LEFT);
        tmpExportButtonsHBox.getChildren().addAll(tmpExportCsvButton, tmpExportPdfButton, tmpCancelExportButton);
        tmpFragmentsTab.addNodeToGridPane(tmpExportButtonsHBox, 0, 1, 1, 1);
        tmpExportPdfButton.setOnAction(event -> this.exportFile(Exporter.ExportTypes.FRAGMENT_PDF_FILE));
        tmpExportCsvButton.setOnAction(event -> this.exportFile(Exporter.ExportTypes.FRAGMENT_CSV_FILE));
        tmpCancelExportButton.setOnAction(event -> this.interruptExport());
        HBox tmpViewButtonsHBox = new HBox();
        tmpViewButtonsHBox.setPadding(new Insets(GuiDefinitions.GUI_INSETS_VALUE, GuiDefinitions.GUI_INSETS_VALUE, GuiDefinitions.GUI_INSETS_VALUE, GuiDefinitions.GUI_INSETS_VALUE));
        tmpViewButtonsHBox.setSpacing(GuiDefinitions.GUI_SPACING_VALUE);
        tmpViewButtonsHBox.setAlignment(Pos.CENTER_RIGHT);
        tmpViewButtonsHBox.setMaxWidth(GuiDefinitions.GUI_GRIDPANE_FOR_NODE_ALIGNMENT_THIRD_COL_WIDTH);
        Button tmpOpenOverviewViewButton = GuiUtil.getButtonOfStandardSize(Message.get("MainView.showOverviewViewButton.text"));
        tmpOpenOverviewViewButton.setTooltip(GuiUtil.createTooltip(Message.get("MainView.showOverviewViewButton.tooltip")));
        Button tmpOpenHistogramViewButton = GuiUtil.getButtonOfStandardSize(Message.get("MainView.showHistogramViewButton.text"));
        tmpOpenHistogramViewButton.setTooltip(GuiUtil.createTooltip(Message.get("MainView.showHistogramViewButton.tooltip")));
        tmpViewButtonsHBox.getChildren().addAll(tmpOpenOverviewViewButton, tmpOpenHistogramViewButton);
        tmpFragmentsTab.addNodeToGridPane(tmpViewButtonsHBox, 2, 1, 1, 1);
        tmpOpenOverviewViewButton.setOnAction(event -> this.openOverviewView(OverviewViewController.DataSources.FRAGMENTS_TAB));
        tmpOpenHistogramViewButton.setOnAction(event -> this.openHistogramView());
        if (tmpList.isEmpty()) {
            tmpOpenOverviewViewButton.setDisable(true);
            tmpOpenHistogramViewButton.setDisable(true);
        }
        int tmpRowsPerPage = this.settingsContainer.getRowsPerPageSetting();
        tmpFragmentsDataTableView.setOnSort((EventHandler<SortEvent<TableView>>) event -> GuiUtil.sortTableViewGlobally(event, tmpPagination, tmpRowsPerPage));
        tmpFragmentsDataTableView.widthProperty().addListener((observable, oldValue, newValue) -> {
            for (Object tmpObject : tmpFragmentsDataTableView.getItems()) {
                ((MoleculeDataModel) tmpObject).setStructureImageWidth(tmpFragmentsDataTableView.getStructureColumn().getWidth());
                ((FragmentDataModel) tmpObject).getFirstParentMolecule().setStructureImageWidth(tmpFragmentsDataTableView.getParentMolColumn().getWidth());
            }
        });
        tmpFragmentsDataTableView.addTableViewHeightListener(this.settingsContainer);
        tmpFragmentsDataTableView.getCopyMenuItem().setOnAction(event -> GuiUtil.copySelectedTableViewCellsToClipboard(tmpFragmentsDataTableView));
        tmpFragmentsDataTableView.getOverviewViewMenuItem().setOnAction(event -> this.openOverviewView(OverviewViewController.DataSources.PARENT_MOLECULES_SAMPLE));
        tmpFragmentsDataTableView.setOnKeyPressed(event -> {
            if (GuiDefinitions.KEY_CODE_COPY.match(event)) {
                GuiUtil.copySelectedTableViewCellsToClipboard(tmpFragmentsDataTableView);
            }
        });
        return tmpFragmentsTab;
    }
    //
    /**
     * Creates and returns a tab which visualizes the resulting fragments of each molecule that has undergone the
     * fragmentation with the given name.
     *
     * @param aFragmentationName String, unique name for the fragmentation job
     * @return Tab
     */
    private Tab createItemsTab(String aFragmentationName){
        ItemizationDataTableView tmpItemizationDataTableView = new ItemizationDataTableView(aFragmentationName, this.configuration);
        tmpItemizationDataTableView.setItemsList(
                //developers note: a modifiable list is needed for sorting, so don't let SonarCloud tell you that the Collectors are not needed here!
                this.moleculeDataModelList.stream().filter(x -> x.hasMoleculeUndergoneSpecificFragmentation(aFragmentationName)).collect(Collectors.toList()));
        GridTabForTableView tmpItemizationTab = new GridTabForTableView(Message.get("MainTabPane.itemizationTab.title") + " - " + aFragmentationName, TabNames.ITEMIZATION.name(), tmpItemizationDataTableView);
        this.mainTabPane.getTabs().add(tmpItemizationTab);
        Pagination tmpPagination = this.createPaginationWithSuitablePageCount(tmpItemizationDataTableView.getItemsList().size());
        tmpPagination.setPageFactory(pageIndex -> tmpItemizationDataTableView.createItemizationTableViewPage(pageIndex, aFragmentationName, this.settingsContainer));
        tmpItemizationTab.addPaginationToGridPane(tmpPagination);
        Button tmpItemizationTabExportPDfButton = GuiUtil.getButtonOfStandardSize(Message.get("MainTabPane.itemizationTab.pdfButton.txt"));
        tmpItemizationTabExportPDfButton.setTooltip(GuiUtil.createTooltip(Message.get("MainTabPane.itemizationTab.pdfButton.tooltip")));
        Button tmpItemizationExportCsvButton = GuiUtil.getButtonOfStandardSize(Message.get("MainTabPane.itemizationTab.csvButton.txt"));
        tmpItemizationExportCsvButton.setTooltip(GuiUtil.createTooltip(Message.get("MainTabPane.itemizationTab.csvButton.tooltip")));
        Button tmpCancelExportButton = GuiUtil.getButtonOfStandardSize(Message.get("MainTabPane.fragments.buttonCancelExport.txt"));
        tmpCancelExportButton.setTooltip(GuiUtil.createTooltip(Message.get("MainTabPane.fragments.buttonCancelExport.tooltip")));
        tmpCancelExportButton.visibleProperty().bind(this.isExportRunningProperty);
        tmpItemizationExportCsvButton.setOnAction(event -> this.exportFile(Exporter.ExportTypes.ITEM_CSV_FILE));
        tmpItemizationTabExportPDfButton.setOnAction(event -> this.exportFile(Exporter.ExportTypes.ITEM_PDF_FILE));
        tmpCancelExportButton.setOnAction(event -> this.interruptExport());
        HBox tmpExportButtonsHBox = new HBox();
        tmpExportButtonsHBox.setPadding(new Insets(GuiDefinitions.GUI_INSETS_VALUE, GuiDefinitions.GUI_INSETS_VALUE, GuiDefinitions.GUI_INSETS_VALUE, GuiDefinitions.GUI_INSETS_VALUE));
        tmpExportButtonsHBox.setSpacing(GuiDefinitions.GUI_SPACING_VALUE);
        tmpExportButtonsHBox.setAlignment(Pos.CENTER_LEFT);
        tmpExportButtonsHBox.getChildren().addAll(tmpItemizationExportCsvButton, tmpItemizationTabExportPDfButton, tmpCancelExportButton);
        tmpItemizationTab.addNodeToGridPane(tmpExportButtonsHBox, 0, 1, 1, 1);
        HBox tmpViewButtonsHBox = new HBox();
        tmpViewButtonsHBox.setPadding(new Insets(GuiDefinitions.GUI_INSETS_VALUE, GuiDefinitions.GUI_INSETS_VALUE, GuiDefinitions.GUI_INSETS_VALUE, GuiDefinitions.GUI_INSETS_VALUE));
        tmpViewButtonsHBox.setSpacing(GuiDefinitions.GUI_SPACING_VALUE);
        tmpViewButtonsHBox.setAlignment(Pos.CENTER_RIGHT);
        tmpViewButtonsHBox.setMaxWidth(GuiDefinitions.GUI_GRIDPANE_FOR_NODE_ALIGNMENT_THIRD_COL_WIDTH);
        Button tmpOpenHistogramViewButton = GuiUtil.getButtonOfStandardSize(Message.get("MainView.showHistogramViewButton.text"));
        tmpOpenHistogramViewButton.setTooltip(GuiUtil.createTooltip(Message.get("MainView.showHistogramViewButton.tooltip")));
        tmpViewButtonsHBox.getChildren().add(tmpOpenHistogramViewButton);
        tmpItemizationTab.addNodeToGridPane(tmpViewButtonsHBox, 2, 1, 1, 1);
        tmpOpenHistogramViewButton.setOnAction(event -> this.openHistogramView());
        int tmpRowsPerPage = this.settingsContainer.getRowsPerPageSetting();
        tmpItemizationDataTableView.setOnSort((EventHandler<SortEvent<TableView>>) event -> GuiUtil.sortTableViewGlobally(event, tmpPagination, tmpRowsPerPage));
        tmpItemizationDataTableView.widthProperty().addListener((observable, oldValue, newValue) -> {
            for (Object tmpObject : tmpItemizationDataTableView.getItems()) {
                ((MoleculeDataModel) tmpObject).setStructureImageWidth(tmpItemizationDataTableView.getMoleculeStructureColumn().getWidth());
            }
        });
        tmpItemizationDataTableView.addTableViewHeightListener(this.settingsContainer);
        tmpItemizationDataTableView.getCopyMenuItem().setOnAction(event -> GuiUtil.copySelectedTableViewCellsToClipboard(tmpItemizationDataTableView));
        tmpItemizationDataTableView.getOverviewViewMenuItem().setOnAction(event -> this.openOverviewView(OverviewViewController.DataSources.ITEM_WITH_FRAGMENTS_SAMPLE));
        tmpItemizationDataTableView.setOnKeyPressed(event -> {
            if (GuiDefinitions.KEY_CODE_COPY.match(event)) {
                GuiUtil.copySelectedTableViewCellsToClipboard(tmpItemizationDataTableView);
            }
        });
        if (this.mapOfFragmentDataModelLists.get(aFragmentationName).isEmpty()) {
            tmpOpenHistogramViewButton.setDisable(true);
        }
        return tmpItemizationTab;
    }
    //
    /**
     * Clears the gui and all collections. The menu items that need the removed tabs (export, histogram, and overview
     * view) are disabled, since they would otherwise stay enabled without any tab, e.g. if the following import fails.
     * They are enabled again after a successful import or fragmentation. The window title is reset to the one at
     * start-up, since it would otherwise still name the previously imported file.
     */
    private void clearGuiAndCollections() {
        this.moleculeDataModelList.clear();
        this.mapOfFragmentDataModelLists.clear();
        this.moleculesDataTableView = null;
        this.mainTabPane.getTabs().clear();
        this.importedFileName = null;
        this.primaryStage.setTitle(Message.get("Title.text"));
        this.mainView.getMainMenuBar().getExportMenu().setDisable(true);
        this.mainView.getMainMenuBar().getHistogramViewerMenuItem().setDisable(true);
        this.mainView.getMainMenuBar().getOverviewViewMenuItem().setDisable(true);
    }
    //
    /**
     * Returns the items list of the table view of the selected tab.
     *
     * @param aTabName Enum which specifies which kind of tab
     * @return List {@literal <}MoleculeDataModel{@literal >}
     */
    private List<MoleculeDataModel> getItemsListOfSelectedFragmentationByTabId(TabNames aTabName) {
        GridTabForTableView tmpSelectedTab =  (GridTabForTableView) (this.mainTabPane.getTabs().stream().filter(tab ->
                ((GridTabForTableView) this.mainTabPane.getSelectionModel().getSelectedItem()).getFragmentationNameOutOfTitle()
                        .equals(((GridTabForTableView) tab).getFragmentationNameOutOfTitle()) && tab.getId().equals(aTabName.name())
        ).findFirst().orElse(null));
        if (tmpSelectedTab == null) {
            return new ArrayList<>();
        } else {
            return ((IDataTableView) tmpSelectedTab.getTableView()).getItemsList();
        }
    }
    //
    /**
     * Updates StatusBar.
     *
     * @param aThread  Thread which was started or ended
     * @param aMessage String message to display in StatusBar
     */
    private void updateStatusBar(Thread aThread, String aMessage) {
        if (!this.threadList.contains(aThread)) {
            this.threadList.add(aThread);
            this.mainView.getStatusBar().getStatusLabel().setText(aMessage);
            this.mainView.getStatusBar().getStatusLabel().setVisible(true);
            this.mainView.getStatusBar().getProgressBar().setVisible(true);
            //return;
        } else {
            this.threadList.remove(aThread);
            if (this.threadList.isEmpty()) {
                this.mainView.getStatusBar().getProgressBar().setVisible(false);
                this.mainView.getStatusBar().getStatusLabel().setText(aMessage);
                return;
            }
            this.mainView.getStatusBar().getStatusLabel().setText(
                    this.getStatusMessageByThreadType(
                            Objects.requireNonNull(ThreadType.get(
                                    this.threadList.getLast().getName()
                            ))
                    )
            );
        }
    }
    //
    /**
     * Returns status message as string by given ThreadType.
     *
     * @param aThreadType ThreadType
     * @return String status message
     */
    private String getStatusMessageByThreadType(ThreadType aThreadType) {
        return switch (aThreadType) {
            case FRAGMENTATION_THREAD -> Message.get("Status.running");
            case IMPORT_THREAD -> Message.get("Status.importing");
            case EXPORT_THREAD -> Message.get("Status.exporting");
            default -> "Could not find message";
        };
    }
    //</editor-fold>
    //
    //<editor-fold desc="public enum" defaultstate="collapsed">
    /**
     * Enum for different thread types, set as thread name.
     */
    public enum ThreadType {
        /**
         * enum value for fragmentation thread
         */
        FRAGMENTATION_THREAD("Fragmentation_Thread"),
        /**
         * enum value for import thread
         */
        IMPORT_THREAD("Import_Thread"),
        /**
         * enum value for export thread
         */
        EXPORT_THREAD("Export_Thread");

        private final String threadName;

        ThreadType(String aThreadName) {
            this.threadName = aThreadName;
        }
        //
        /**
         * Returns the name of this thread type
         *
         * @return String
         */
        public String getThreadName() {
            return this.threadName;
        }
        //
        /**
         * Reverse lookup
         * Returns ThreadType by given thread name;
         * returns null if thread name does not correspond to any ThreadType
         *
         * @param aThreadName String
         * @return ThreadType
         */
        public static ThreadType get(String aThreadName) {
            for (ThreadType aType : values()) {
                if (aType.threadName.equals(aThreadName)) {
                    return aType;
                }
            }
            return null;
        }
    }
    //</editor-fold>
}
