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

import de.unijena.cheminf.mortar.gui.controls.GridTabForTableView;
import de.unijena.cheminf.mortar.gui.util.GuiUtil;
import de.unijena.cheminf.mortar.message.Message;

import javafx.beans.property.BooleanProperty;
import javafx.event.EventHandler;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Pagination;
import javafx.scene.control.SortEvent;
import javafx.scene.control.TableView;

/**
 * Base class of the closeable tabs that display the results of a fragmentation, i.e. the fragments tab and the items
 * tab.
 *
 * <p>It provides the parts that both tabs share: a pagination with global sorting of the table view, CSV and PDF
 * export buttons and a cancel export button on the left side below the table, and a context menu with items to close
 * this tab or all fragmentation result tabs. Subclasses add their own buttons on the right side below the table.
 *
 * @author Felix Bänsch
 * @author Tom Weiß
 * @version 1.0
 * @see FragmentsTabView
 * @see ItemizationTabView
 */
public abstract class FragmentationResultTabView extends GridTabForTableView {
    //<editor-fold desc="private final instance variables">
    /**
     * The pagination component used to navigate through the pages of the table view.
     */
    private final Pagination pagination;

    /**
     * The button to export the fragmentation results in CSV format.
     */
    private final Button exportCsvButton;

    /**
     * The button to export the fragmentation results in PDF format.
     */
    private final Button exportPdfButton;

    /**
     * The button to cancel an ongoing export operation.
     */
    private final Button cancelExportButton;

    /**
     * The context menu item to close this fragmentation result tab.
     */
    private final MenuItem closeTabItem;

    /**
     * The context menu item to close all fragmentation result tabs.
     */
    private final MenuItem closeAllTabsItem;

    /**
     * Whether the fragmentation displayed in this tab produced any fragments.
     */
    private final boolean hasFragments;
    //</editor-fold>
    //
    //<editor-fold desc="constructor">
    /**
     * Creates a closeable fragmentation result tab with a pagination for the given table view, the export buttons, and
     * the context menu for closing tabs. The export buttons are disabled if the fragmentation produced no fragments,
     * since there is nothing to export then.
     *
     * @param aTitle the title of the tab, it has to contain the fragmentation name
     * @param anIdString the id of the tab, i.e. the name of the respective {@link de.unijena.cheminf.mortar.controller.TabNames}
     * @param aTableView the table view to display in this tab, the subclass has to set its items list
     * @param anItemsCount the number of items in the table view, used to calculate the page count of the pagination
     * @param aRowsPerPageSetting the number of rows to display per page; must be greater than 0
     * @param aCsvButtonTooltipText the tooltip text of the CSV export button
     * @param aPdfButtonTooltipText the tooltip text of the PDF export button
     * @param aHasFragments whether the displayed fragmentation produced any fragments
     */
    protected FragmentationResultTabView(
            String aTitle,
            String anIdString,
            TableView aTableView,
            int anItemsCount,
            int aRowsPerPageSetting,
            String aCsvButtonTooltipText,
            String aPdfButtonTooltipText,
            boolean aHasFragments
    ) {
        super(aTitle, anIdString, aTableView);
        this.setClosable(true);
        this.hasFragments = aHasFragments;
        this.closeTabItem = new MenuItem(Message.get("MainView.tabMenuBar.closeTab.text"));
        this.closeAllTabsItem = new MenuItem(Message.get("MainView.tabMenuBar.closeAll.text"));
        this.setContextMenu(new ContextMenu(this.closeTabItem, this.closeAllTabsItem));
        this.pagination = GuiUtil.createPaginationWithSuitablePageCount(anItemsCount, aRowsPerPageSetting);
        this.addPaginationToGridPane(this.pagination);
        this.exportCsvButton = GuiUtil.getButtonOfStandardSize(Message.get("MainTabPane.fragments.buttonCSV.txt"));
        this.exportCsvButton.setTooltip(GuiUtil.createTooltip(aCsvButtonTooltipText));
        this.exportPdfButton = GuiUtil.getButtonOfStandardSize(Message.get("MainTabPane.fragments.buttonPDF.txt"));
        this.exportPdfButton.setTooltip(GuiUtil.createTooltip(aPdfButtonTooltipText));
        this.cancelExportButton = GuiUtil.getButtonOfStandardSize(Message.get("MainTabPane.fragments.buttonCancelExport.txt"));
        this.cancelExportButton.setTooltip(GuiUtil.createTooltip(Message.get("MainTabPane.fragments.buttonCancelExport.tooltip")));
        if (!this.hasFragments) {
            this.exportCsvButton.setDisable(true);
            this.exportPdfButton.setDisable(true);
        }
        this.addNodeToGridPane(
                GuiUtil.createLeftAlignedButtonBox(
                        new Button[]{
                                this.exportCsvButton,
                                this.exportPdfButton,
                                this.cancelExportButton
                        }
                ),
                0, 1, 1, 1
        );
        aTableView.setOnSort(
                (EventHandler<SortEvent<TableView>>) event ->
                        GuiUtil.sortTableViewGlobally(event, this.pagination, aRowsPerPageSetting)
        );
    }
    //</editor-fold>
    //
    //<editor-fold desc="public methods">
    /**
     * Retrieves the pagination component used for navigating through the pages of the table view.
     *
     * @return the {@link Pagination} component; never null
     */
    @Override
    public Pagination getPagination() {
        return this.pagination;
    }
    /**
     * Retrieves the context menu item for closing this fragmentation result tab.
     *
     * @return the close tab {@link MenuItem}; never null
     */
    public MenuItem getCloseTabItem() {
        return this.closeTabItem;
    }
    /**
     * Retrieves the context menu item for closing all fragmentation result tabs.
     *
     * @return the close all tabs {@link MenuItem}; never null
     */
    public MenuItem getCloseAllTabsItem() {
        return this.closeAllTabsItem;
    }
    /**
     * Returns whether the fragmentation displayed in this tab produced any fragments. If not, the export, overview,
     * and histogram functions are disabled for this tab.
     *
     * @return true if the fragmentation produced at least one fragment, false otherwise
     */
    public boolean hasFragments() {
        return this.hasFragments;
    }
    /**
     * Retrieves the button that initiates CSV export of the fragmentation results.
     *
     * <p>This button is disabled if the fragmentation produced no fragments.
     *
     * @return the CSV export {@link Button}; never null
     */
    public Button getExportCsvButton() {
        return this.exportCsvButton;
    }
    /**
     * Retrieves the button that initiates PDF export of the fragmentation results.
     *
     * <p>This button is disabled if the fragmentation produced no fragments.
     *
     * @return the PDF export {@link Button}; never null
     */
    public Button getExportPdfButton() {
        return this.exportPdfButton;
    }
    /**
     * Retrieves the button that cancels an ongoing export operation.
     *
     * <p>This button is initially hidden and becomes visible only when an export operation is in progress.
     *
     * @return the cancel export {@link Button}; never null
     */
    public Button getCancelExportButton() {
        return this.cancelExportButton;
    }
    /**
     * Sets the callback function to be executed when the CSV export button is pressed.
     *
     * @param aCallback the callback to execute on CSV export button action
     */
    public void setOnExportCsv(Runnable aCallback) {
        this.exportCsvButton.setOnAction(event -> aCallback.run());
    }
    /**
     * Sets the callback function to be executed when the PDF export button is pressed.
     *
     * @param aCallback the callback to execute on PDF export button action
     */
    public void setOnExportPdf(Runnable aCallback) {
        this.exportPdfButton.setOnAction(event -> aCallback.run());
    }
    /**
     * Sets the callback function to be executed when the cancel export button is pressed.
     *
     * @param aCallback the callback to execute on cancel export button action
     */
    public void setOnCancelExport(Runnable aCallback) {
        this.cancelExportButton.setOnAction(event -> aCallback.run());
    }
    /**
     * Binds the visibility of the cancel export button to the given property.
     *
     * @param aProperty the property that is true while an export is running
     */
    public void bindCancelButtonVisibility(BooleanProperty aProperty) {
        this.cancelExportButton.visibleProperty().bind(aProperty);
    }
    //</editor-fold>
}
