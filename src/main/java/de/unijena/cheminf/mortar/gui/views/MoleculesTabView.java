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

package de.unijena.cheminf.mortar.gui.views;

import de.unijena.cheminf.mortar.controller.TabNames;
import de.unijena.cheminf.mortar.gui.controls.GridTabForTableView;
import de.unijena.cheminf.mortar.gui.util.GuiDefinitions;
import de.unijena.cheminf.mortar.gui.util.GuiUtil;
import de.unijena.cheminf.mortar.message.Message;
import de.unijena.cheminf.mortar.model.data.MoleculeDataModel;

import javafx.beans.binding.Bindings;
import javafx.beans.property.StringProperty;
import javafx.collections.ObservableList;
import javafx.event.EventHandler;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Pagination;
import javafx.scene.control.SortEvent;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * A tab view for displaying molecules with pagination, fragmentation controls, and overview functionality.
 *
 * <p>This class extends {@link GridTabForTableView} and provides a user interface for viewing a list of
 * molecules in a paginated table format. It includes a combo box to select the fragmentation algorithm, buttons for
 * initiating fragmentation operations, canceling ongoing fragmentations, and opening an overview window of all
 * molecules in the tab.
 *
 * <p>The view supports the following features:
 * <ul>
 *     <li>Paginated display of molecule data with configurable rows per page</li>
 *     <li>Fragmentation algorithm combo box, bound bidirectionally to the selected fragmentation algorithm</li>
 *     <li>Fragmentation and cancel fragmentation buttons, the latter taking the place of the former while a
 *     fragmentation is running</li>
 *     <li>Overview button to display all molecules in a separate window</li>
 *     <li>Event callbacks for algorithm selection, fragmentation, cancellation, and overview</li>
 * </ul>
 *
 * @author Felix Bänsch
 * @author Tom Weiß
 * @version 1.0
 */
public class MoleculesTabView extends GridTabForTableView {
    //<editor-fold desc="private final instance variables">
    /**
     * The pagination component used to navigate through pages of molecules.
     */
    private final Pagination pagination;

    /**
     * The molecule data table view that is contained in this view (currently only used to add a width change listener).
     */
    private final MoleculesDataTableView moleculesDataTableView;
    //</editor-fold>
    //
    //<editor-fold desc="private variables">
    /**
     * the combo box to select the fragmentation algorithm.
     */
    private ComboBox<String> fragmentationAlgorithmComboBox;

    /**
     * the button to start a fragmentation.
     */
    private Button fragmentationButton;

    /**
     * the button to cancel a fragmentation.
     */
    private Button cancelFragmentationButton;

    /**
     * the button to open a new window with the overview of the molecules of this tab.
     */
    private Button overviewButton;
    //</editor-fold>
    //
    //<editor-fold desc="constructor">
    /**
     * Creates a molecules tab that displays all molecules with pagination and control buttons.
     *
     * <p>This constructor initializes the view with a molecules data table, sets up pagination
     * based on the provided rows per page setting, and creates control buttons for fragmentation
     * and overview operations. The value of the fragmentation algorithm combo box is bidirectionally bound to the
     * given property of the currently selected fragmentation algorithm display name.
     *
     * @param aMoleculesDataTableView the molecules data table view to be displayed in this tab;
     *                                must not be null
     * @param aMoleculeDataModelList an observable list of molecule data models to be displayed;
     *                               must not be null
     * @param aRowsPerPageSetting the number of rows to display per page for pagination; must be greater than 0
     * @param aFragmenterDisplayNamesList the display names of all available fragmentation algorithms, to be offered
     *                                   in the fragmentation algorithm combo box; must not be null
     * @param aFragmentationServiceSelectedFragmenterDisplayNameProperty the property holding the display name of the
     *        currently selected fragmenter, bound bidirectionally to the value of the fragmentation algorithm combo box
     *        and used for the tooltip of the fragmentation button; must not be null
     */
    public MoleculesTabView(
            MoleculesDataTableView aMoleculesDataTableView,
            ObservableList<MoleculeDataModel> aMoleculeDataModelList,
            int aRowsPerPageSetting,
            List<String> aFragmenterDisplayNamesList,
            StringProperty aFragmentationServiceSelectedFragmenterDisplayNameProperty
    ) {
        super(
                Message.get("MainTabPane.moleculesTab.title"),
                TabNames.MOLECULES.name(),
                aMoleculesDataTableView
        );
        this.moleculesDataTableView = aMoleculesDataTableView;
        aMoleculesDataTableView.setItemsList(aMoleculeDataModelList);
        this.pagination = GuiUtil.createPaginationWithSuitablePageCount(
                aMoleculeDataModelList.size(),
                aRowsPerPageSetting
        );
        this.addPaginationToGridPane(this.pagination);
        HBox tmpFragmentationButtonsHBox = this.createFragmentationButtonsBox(
                aFragmenterDisplayNamesList,
                aFragmentationServiceSelectedFragmenterDisplayNameProperty
        );
        this.addNodeToGridPane(tmpFragmentationButtonsHBox, 0, 1, 1, 1);
        HBox tmpViewButtonsHBox = this.createViewButtonsBox();
        this.addNodeToGridPane(tmpViewButtonsHBox, 2, 1, 1, 1);

        this.moleculesDataTableView.widthProperty().addListener(
                (observable, oldValue, newValue) -> {
                    for (Object tmpObject : this.moleculesDataTableView.getItems()) {
                        ((MoleculeDataModel) tmpObject).setStructureImageWidth(this.moleculesDataTableView.getStructureColumn().getWidth());
                    }
                }
        );
        this.moleculesDataTableView.setOnSort(
                (EventHandler<SortEvent<TableView>>) event ->
                        GuiUtil.sortTableViewGlobally(event, this.pagination, aRowsPerPageSetting)
        );
    }
    //</editor-fold>
    //
    //<editor-fold desc="private helper methods">
    /**
     * Creates the combo box to select the fragmentation algorithm and the buttons to start and cancel a fragmentation.
     *
     * @param aFragmenterDisplayNamesList the display names of all available fragmentation algorithms
     * @param aFragmentationDisplayNameProperty name of the currently selected fragmentation algorithm, bound
     *                                          bidirectionally to the value of the combo box
     * @return the box containing the created combo box and buttons with the cancel button being hidden
     */
    private HBox createFragmentationButtonsBox(
            List<String> aFragmenterDisplayNamesList,
            StringProperty aFragmentationDisplayNameProperty
    ) {
        this.fragmentationAlgorithmComboBox = new ComboBox<>();
        this.fragmentationAlgorithmComboBox.getItems().addAll(aFragmenterDisplayNamesList);
        this.fragmentationAlgorithmComboBox.setVisibleRowCount(this.fragmentationAlgorithmComboBox.getItems().size());
        this.fragmentationAlgorithmComboBox.setPrefWidth(GuiDefinitions.GUI_SETTING_COMBO_BOX_PREF_WIDTH_VALUE);
        this.fragmentationAlgorithmComboBox.setMinWidth(GuiDefinitions.GUI_SETTING_COMBO_BOX_PREF_WIDTH_VALUE);
        this.fragmentationAlgorithmComboBox.setMaxWidth(GuiDefinitions.GUI_SETTING_COMBO_BOX_PREF_WIDTH_VALUE);
        this.fragmentationAlgorithmComboBox.setPrefHeight(GuiDefinitions.GUI_BUTTON_HEIGHT_VALUE);
        this.fragmentationAlgorithmComboBox.setTooltip(GuiUtil.createTooltip(
                Message.get("MainTabPane.moleculesTab.fragmentationAlgorithmComboBox.tooltip")
        ));
        //bidirectional bindings use weak listeners, so the box of a discarded molecules tab does not stay registered
        // at the fragmentation service
        this.fragmentationAlgorithmComboBox.valueProperty().bindBidirectional(aFragmentationDisplayNameProperty);
        this.fragmentationButton = GuiUtil.getButtonOfStandardSize(
                Message.get("MainTabPane.moleculesTab.fragmentButton.text")
        );
        Tooltip tmpTooltip = GuiUtil.createTooltip("");
        tmpTooltip.textProperty().bind(Bindings.format(
                Message.get("MainTabPane.moleculesTab.fragmentButton.tooltip"),
                aFragmentationDisplayNameProperty
        ));
        this.fragmentationButton.setTooltip(tmpTooltip);
        //the algorithm must not be changed while a fragmentation is running, the box would name the wrong algorithm
        this.fragmentationAlgorithmComboBox.disableProperty().bind(this.fragmentationButton.disableProperty());
        this.cancelFragmentationButton = GuiUtil.getButtonOfStandardSize(
                Message.get("MainTabPane.moleculesTab.cancelFragmentationButton.text")
        );
        this.cancelFragmentationButton.setTooltip(GuiUtil.createTooltip(
                Message.get("MainTabPane.moleculesTab.cancelFragmentationButton.tooltip")
        ));
        this.cancelFragmentationButton.setVisible(false);
        //the cancel button takes the place of the fragmentation button while a fragmentation is running, both next to
        // each other would overlap with the pagination control at minimum window width
        this.cancelFragmentationButton.managedProperty().bind(this.cancelFragmentationButton.visibleProperty());
        this.fragmentationButton.visibleProperty().bind(this.cancelFragmentationButton.visibleProperty().not());
        this.fragmentationButton.managedProperty().bind(this.fragmentationButton.visibleProperty());
        HBox tmpFragmentationButtonsHBox = GuiUtil.createLeftAlignedButtonBox(
                new Button[]{
                        this.fragmentationButton,
                        this.cancelFragmentationButton
                }
        );
        tmpFragmentationButtonsHBox.getChildren().add(0, this.fragmentationAlgorithmComboBox);
        return tmpFragmentationButtonsHBox;
    }
    /**
     * Creates the overview button and the box holding it.
     *
     * @return the created box containing the overview button, aligned to the right
     */
    private HBox createViewButtonsBox() {
        this.overviewButton = GuiUtil.getButtonOfStandardSize(
                Message.get("MainView.showOverviewViewButton.text")
        );
        this.overviewButton.setTooltip(GuiUtil.createTooltip(
                Message.get("MainView.showOverviewViewButton.tooltip")
        ));
        return GuiUtil.createRightAlignedButtonBox(
                new Button[]{
                        this.overviewButton
                }
        );
    }
    //</editor-fold>
    //
    //<editor-fold desc="public getters">
    /**
     * Retrieves the pagination component used for navigating through molecule pages.
     *
     * @return the {@link Pagination} component; never null
     */
    @Override
    public Pagination getPagination() {
        return this.pagination;
    }
    /**
     * Retrieves the button that initiates a fragmentation operation.
     *
     * @return the fragmentation {@link Button}; never null
     */
    public Button getFragmentationButton() {
        return this.fragmentationButton;
    }
    /**
     * Retrieves the button that cancels an ongoing fragmentation operation.
     *
     * <p>This button is initially hidden and becomes visible only when a fragmentation operation
     * is in progress.
     *
     * @return the cancel fragmentation {@link Button}; never null
     */
    public Button getCancelFragmentationButton() {
        return this.cancelFragmentationButton;
    }
    /**
     * Retrieves the combo box to select the fragmentation algorithm.
     *
     * <p>Its value is bound bidirectionally to the display name of the selected fragmentation algorithm and it is
     * disabled whenever the fragmentation button is disabled.
     *
     * @return the fragmentation algorithm {@link ComboBox}; never null
     */
    public ComboBox<String> getFragmentationAlgorithmComboBox() {
        return this.fragmentationAlgorithmComboBox;
    }
    /**
     * Retrieves the button that opens an overview window displaying the molecules of this tab.
     *
     * @return the overview {@link Button}; never null
     */
    public Button getOverviewButton() {
        return this.overviewButton;
    }
    //</editor-fold>
    //
    //<editor-fold desc="public callback setters">
    /**
     * Sets the callback function to be executed when a fragmentation algorithm is selected in the combo box. A
     * listener on the value is used instead of an action event handler because the latter is only called once the box
     * has been rendered. The callback is not called for null values.
     *
     * @param aCallback the callback to execute with the display name of the selected fragmentation algorithm; must
     *                  not be null
     */
    public void setOnFragmentationAlgorithmSelection(Consumer<String> aCallback) {
        this.fragmentationAlgorithmComboBox.valueProperty().addListener((anObservable, anOldValue, aNewValue) -> {
            if (!Objects.isNull(aNewValue)) {
                aCallback.accept(aNewValue);
            }
        });
    }
    /**
     * Sets the callback function to be executed when the fragmentation button is pressed.
     *
     * @param aCallback the callback to execute on fragmentation button action; must not be null
     */
    public void setOnFragmentation(Runnable aCallback) {
        this.fragmentationButton.setOnAction(event -> aCallback.run());
    }
    /**
     * Sets the callback function to be executed when the cancel fragmentation button is pressed.
     *
     * @param aCallback the callback to execute on cancel fragmentation button action; must not be null
     * @see #setOnFragmentation(Runnable)
     */
    public void setOnCancelFragmentation(Runnable aCallback) {
        this.cancelFragmentationButton.setOnAction(event -> aCallback.run());
    }
    /**
     * Sets the callback function to be executed when the overview button is pressed.
     *
     * @param aCallback the callback to execute on overview button action; must not be null
     */
    public void setOnOverview(Runnable aCallback) {
        this.overviewButton.setOnAction(event -> aCallback.run());
    }
    //</editor-fold>
}
