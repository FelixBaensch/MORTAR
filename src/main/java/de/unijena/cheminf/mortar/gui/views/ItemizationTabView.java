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
import de.unijena.cheminf.mortar.model.data.MoleculeDataModel;

import javafx.collections.ObservableList;
import javafx.scene.control.Button;

/**
 * A tab view for displaying the molecules that have undergone a fragmentation together with their fragments
 * (itemization), with pagination, export controls, and histogram visualization.
 *
 * <p>In addition to the parts shared by all fragmentation result tabs (see {@link FragmentationResultTabView}), this
 * tab has a button to open the histogram of the fragments.
 *
 * <p>This tab is closable and created for each unique fragmentation job, with the tab title including
 * the fragmentation name for identification.
 *
 * @author Felix Bänsch
 * @author Tom Weiß
 * @version 1.0
 * @see ItemizationDataTableView
 */
public class ItemizationTabView extends FragmentationResultTabView {
    //<editor-fold desc="private final instance variables">
    /**
     * The button to open a new window with the histogram visualization of fragment data distribution.
     */
    private final Button openHistogramViewButton;
    //</editor-fold>
    //
    //<editor-fold desc="constructor">
    /**
     * Creates an itemization tab that visualizes itemization data derived from a fragmentation operation.
     *
     * <p>This constructor initializes the tab with the provided itemization data table, sets up pagination
     * based on the rows per page setting, and creates control buttons for exporting and visualizing the
     * itemization results. The tab title will include the fragmentation name for identification. A context menu
     * is added for tab management (close this tab, close all fragmentation result tabs). The export and histogram
     * buttons are disabled if the fragmentation produced no fragments.
     *
     * <p>Structure image widths in the provided items are configured to match the molecule structure column width.
     *
     * @param anItemizationDataTableView the itemization data table view to be displayed in this tab;
     *                                   must not be null
     * @param aFragmentationName a unique string identifier for the fragmentation job; used in the tab title;
     *                           must not be null or empty
     * @param anObservableItemsList an observable list of itemization data models (MoleculeDataModel instances)
     *                             to be displayed; must not be null
     * @param aNumberOfFragments the number of distinct fragments the fragmentation produced, the export and histogram
     *                           buttons are disabled if it is 0
     * @param aRowsPerPageSetting the number of rows to display per page for pagination; must be greater than 0
     */
    public ItemizationTabView(
            ItemizationDataTableView anItemizationDataTableView,
            String aFragmentationName,
            ObservableList<MoleculeDataModel> anObservableItemsList,
            int aNumberOfFragments,
            int aRowsPerPageSetting
    ) {
        super(
                Message.get("MainTabPane.itemizationTab.title") + " - " + aFragmentationName,
                TabNames.ITEMIZATION.name(),
                anItemizationDataTableView,
                anObservableItemsList.size(),
                aRowsPerPageSetting,
                Message.get("MainTabPane.itemizationTab.csvButton.tooltip"),
                Message.get("MainTabPane.itemizationTab.pdfButton.tooltip"),
                aNumberOfFragments > 0
        );
        for (MoleculeDataModel tmpModel : anObservableItemsList) {
            tmpModel.setStructureImageWidth(anItemizationDataTableView.getMoleculeStructureColumn().getWidth());
        }
        anItemizationDataTableView.setItemsList(anObservableItemsList);
        this.openHistogramViewButton = GuiUtil.getButtonOfStandardSize(
                Message.get("MainView.showHistogramViewButton.text")
        );
        this.openHistogramViewButton.setTooltip(
                GuiUtil.createTooltip(Message.get("MainView.showHistogramViewButton.tooltip"))
        );
        if (!this.hasFragments()) {
            this.openHistogramViewButton.setDisable(true);
        }
        this.addNodeToGridPane(
                GuiUtil.createRightAlignedButtonBox(
                        new Button[]{
                                this.openHistogramViewButton
                        }
                ),
                2, 1, 1, 1
        );
        anItemizationDataTableView.widthProperty().addListener(
                (anObservable, anOldValue, aNewValue) -> {
                    for (Object tmpObject : anItemizationDataTableView.getItems()) {
                        ((MoleculeDataModel) tmpObject).setStructureImageWidth(
                                anItemizationDataTableView.getMoleculeStructureColumn().getWidth()
                        );
                    }
                }
        );
    }
    //</editor-fold>
    //
    //<editor-fold desc="public getters">
    /**
     * Retrieves the button that opens a histogram window displaying fragment data distribution.
     *
     * <p>This button is disabled if the fragmentation produced no fragments.
     *
     * @return the histogram view {@link Button}; never null
     */
    public Button getOpenHistogramViewButton() {
        return this.openHistogramViewButton;
    }
    //</editor-fold>
    //
    //<editor-fold desc="public callback setters">
    /**
     * Sets the callback function to be executed when the histogram view button is pressed.
     *
     * @param aCallback the callback to execute on histogram view button action
     */
    public void setOnOpenHistogramView(Runnable aCallback) {
        this.openHistogramViewButton.setOnAction(event -> aCallback.run());
    }
    //</editor-fold>
}
