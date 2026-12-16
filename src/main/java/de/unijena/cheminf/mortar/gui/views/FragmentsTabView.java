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
import de.unijena.cheminf.mortar.gui.util.GuiUtil;
import de.unijena.cheminf.mortar.message.Message;
import de.unijena.cheminf.mortar.model.data.FragmentDataModel;
import de.unijena.cheminf.mortar.model.data.MoleculeDataModel;

import javafx.collections.ObservableList;
import javafx.scene.control.Button;

import java.util.List;

/**
 * A tab view for displaying the resulting fragments of a fragmentation with pagination, export controls, and data
 * visualization options.
 *
 * <p>In addition to the parts shared by all fragmentation result tabs (see {@link FragmentationResultTabView}), this
 * tab has buttons to open the overview and the histogram of the fragments.
 *
 * <p>This tab is closable and created for each unique fragmentation job, with the tab title including
 * the fragmentation name for identification.
 *
 * @author Felix Bänsch
 * @author Tom Weiß
 * @version 1.0
 * @see FragmentsDataTableView
 */
public class FragmentsTabView extends FragmentationResultTabView {
    //<editor-fold desc="private final instance variables">
    /**
     * The button to open a new window with the overview of all fragments in this tab.
     */
    private final Button overviewButton;

    /**
     * The button to open a new window with the histogram visualization of fragment data distribution.
     */
    private final Button histogramButton;
    //</editor-fold>
    //
    //<editor-fold desc="constructor">
    /**
     * Creates a fragmentation result tab that visualizes the resulting fragments from a fragmentation operation.
     *
     * <p>This constructor initializes the tab with the provided fragments data table, sets up pagination
     * based on the rows per page setting, and creates control buttons for exporting and visualizing the
     * fragmentation results. The tab title will include the fragmentation name for identification. A context menu
     * is added for tab management (close this tab, close all fragmentation result tabs). The export, overview, and
     * histogram buttons are disabled if the fragment list is empty.
     *
     * <p>Structure image widths in the provided fragments are configured to match the structure column width.
     *
     * @param aFragmentsDataTableView the fragments data table view to be displayed in this tab;
     *                                must not be null
     * @param aFragmentationName a unique string identifier for the fragmentation job; used in the tab title;
     *                           must not be null or empty
     * @param anObservableFragmentsList an observable list of fragment data models (MoleculeDataModel instances)
     *                                 to be displayed; must not be null
     * @param aRowsPerPageSetting the number of rows to display per page for pagination; must be greater than 0
     */
    public FragmentsTabView(
            FragmentsDataTableView aFragmentsDataTableView,
            String aFragmentationName,
            ObservableList<? extends MoleculeDataModel> anObservableFragmentsList,
            int aRowsPerPageSetting
    ) {
        super(
                Message.get("MainTabPane.fragmentsTab.title") + " - " + aFragmentationName,
                TabNames.FRAGMENTS.name(),
                aFragmentsDataTableView,
                anObservableFragmentsList.size(),
                aRowsPerPageSetting,
                Message.get("MainTabPane.fragments.buttonCSV.tooltip"),
                Message.get("MainTabPane.fragments.buttonPDF.tooltip"),
                !anObservableFragmentsList.isEmpty()
        );
        for (MoleculeDataModel tmpMoleculeDataModel : anObservableFragmentsList) {
            tmpMoleculeDataModel.setStructureImageWidth(aFragmentsDataTableView.getStructureColumn().getWidth());
        }
        aFragmentsDataTableView.setItemsList((List<MoleculeDataModel>) (List<?>) anObservableFragmentsList);
        this.overviewButton = GuiUtil.getButtonOfStandardSize(Message.get("MainView.showOverviewViewButton.text"));
        this.overviewButton.setTooltip(GuiUtil.createTooltip(Message.get("MainView.showOverviewViewButton.tooltip")));
        this.histogramButton = GuiUtil.getButtonOfStandardSize(Message.get("MainView.showHistogramViewButton.text"));
        this.histogramButton.setTooltip(GuiUtil.createTooltip(Message.get("MainView.showHistogramViewButton.tooltip")));
        if (!this.hasFragments()) {
            this.overviewButton.setDisable(true);
            this.histogramButton.setDisable(true);
        }
        this.addNodeToGridPane(
                GuiUtil.createRightAlignedButtonBox(
                        new Button[]{
                                this.overviewButton,
                                this.histogramButton
                        }
                ),
                2, 1, 1, 1
        );
        aFragmentsDataTableView.widthProperty().addListener(
                (anObservable, anOldValue, aNewValue) -> {
                    for (Object tmpObject : aFragmentsDataTableView.getItems()) {
                        ((MoleculeDataModel) tmpObject).setStructureImageWidth(aFragmentsDataTableView.getStructureColumn().getWidth());
                        ((FragmentDataModel) tmpObject).getFirstParentMolecule().setStructureImageWidth(aFragmentsDataTableView.getParentMolColumn().getWidth());
                    }
                }
        );
    }
    //</editor-fold>
    //
    //<editor-fold desc="public getters">
    /**
     * Retrieves the button that opens an overview window displaying all fragments in this tab.
     *
     * <p>This button is disabled if the fragment list is empty at the time of tab creation.
     *
     * @return the overview {@link Button}; never null
     */
    public Button getOverviewButton() {
        return this.overviewButton;
    }
    /**
     * Retrieves the button that opens a histogram window displaying fragment data distribution.
     *
     * <p>This button is disabled if the fragment list is empty at the time of tab creation.
     *
     * @return the histogram {@link Button}; never null
     */
    public Button getHistogramButton() {
        return this.histogramButton;
    }
    //</editor-fold>
    //
    //<editor-fold desc="public callback setters">
    /**
     * Sets the callback function to be executed when the overview button is pressed.
     *
     * @param aCallback the callback to execute on overview button action
     * @see #setOnHistogram(Runnable)
     */
    public void setOnOverview(Runnable aCallback) {
        this.overviewButton.setOnAction(event -> aCallback.run());
    }
    /**
     * Sets the callback function to be executed when the histogram button is pressed.
     *
     * @param aCallback the callback to execute on histogram button action
     * @see #setOnOverview(Runnable)
     */
    public void setOnHistogram(Runnable aCallback) {
        this.histogramButton.setOnAction(event -> aCallback.run());
    }
    //</editor-fold>
}
