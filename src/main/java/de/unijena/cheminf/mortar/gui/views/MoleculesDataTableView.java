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

import de.unijena.cheminf.mortar.configuration.IConfiguration;
import de.unijena.cheminf.mortar.gui.util.GuiDefinitions;
import de.unijena.cheminf.mortar.gui.util.GuiUtil;
import de.unijena.cheminf.mortar.message.Message;
import de.unijena.cheminf.mortar.model.data.DataModelPropertiesForTableView;
import de.unijena.cheminf.mortar.model.data.MoleculeDataModel;
import de.unijena.cheminf.mortar.model.settings.SettingsContainer;

import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TablePosition;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.image.Image;
import javafx.scene.input.ContextMenuEvent;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.List;

/**
 * Customized table view for molecules data table view.
 *
 * @author Felix Baensch
 * @version 1.0.1.0
 */
public class MoleculesDataTableView extends TableView implements IDataTableView {
    //<editor-fold desc="private class variables" defaultstate="collapsed">
    /**
     * TableColumn for selection state of the molecule.
     */
    private final TableColumn<MoleculeDataModel, Boolean> selectionColumn;
    /**
     * TableColumn for name of the molecule.
     */
    private final TableColumn<MoleculeDataModel, String> nameColumn;
    /**
     * TableColumn for 2D structure of the molecule.
     */
    private final TableColumn<MoleculeDataModel, Image> structureColumn;
    /**
     * CheckBox in table header to select or deselect all items.
     */
    private final CheckBox selectAllCheckBox;
    /**
     * Observable list which contains all items to be shown in this tableView not only the displayed ones for this page (Pagination).
     */
    private ObservableList<MoleculeDataModel> itemsObservableList;
    /**
     * ContextMenu ot the TableView.
     */
    private final ContextMenu contextMenu;
    /**
     * MenuItem of ContextMenu to copy selected cell to clipboard.
     */
    private final MenuItem copyMenuItem;
    /**
     * Boolean value to suppress going through all table rows and check selection status when the checx for selecting all
     * rows was used.
     */
    private boolean selectionAllCheckBoxAction;
    /**
     * Configuration class to read resource file paths from.
     */
    private final IConfiguration configuration;
    //</editor-fold>
    //
    /**
     * Constructor.
     *
     * @param aConfiguration configuration instance to read resource file paths from
     */
    public MoleculesDataTableView(IConfiguration aConfiguration) {
        super();
        this.configuration = aConfiguration;
        this.setEditable(true);
        this.getSelectionModel().setCellSelectionEnabled(true);
        //-selectionColumn
        this.selectionColumn = new TableColumn<>();
        this.selectAllCheckBox = new CheckBox();
        this.selectAllCheckBox.setAllowIndeterminate(true);
        this.selectAllCheckBox.setSelected(true);
        this.selectionColumn.setGraphic(this.selectAllCheckBox);
        this.selectionColumn.setMinWidth(GuiDefinitions.GUI_MOLECULES_TAB_TABLEVIEW_SELECTION_COLUMN_WIDTH);
        this.selectionColumn.prefWidthProperty().bind(
                this.widthProperty().multiply(0.05) //magic number
        );
        this.selectionColumn.setResizable(false);
        this.selectionColumn.setEditable(true);
        this.selectionColumn.setSortable(false);
        this.selectionColumn.setCellValueFactory(new PropertyValueFactory<>("selection"));
        this.selectionColumn.setCellFactory(tc -> new CheckBoxTableCell<>());
        //-nameColumn
        this.nameColumn = new TableColumn<>(Message.get("MainTabPane.moleculesTab.tableView.nameColumn.header"));
        this.nameColumn.setMinWidth(150); //magic number
        this.nameColumn.prefWidthProperty().bind(
                this.widthProperty().multiply(0.15) //magic number
        );
        this.nameColumn.setResizable(true);
        this.nameColumn.setEditable(false);
        this.nameColumn.setSortable(true);
        this.nameColumn.setCellValueFactory(new PropertyValueFactory<>(DataModelPropertiesForTableView.NAME.getText()));
        this.nameColumn.setCellFactory(TextFieldTableCell.forTableColumn());
        this.nameColumn.setStyle("-fx-alignment: CENTER");
        //-structureColumn
        this.structureColumn = new TableColumn<>(Message.get("MainTabPane.moleculesTab.tableView.structureColumn.header"));
        this.structureColumn.setMinWidth(150); //magic number
        this.structureColumn.prefWidthProperty().bind(
                this.widthProperty().multiply(0.796) //magic number
        );
        this.structureColumn.setResizable(true);
        this.structureColumn.setEditable(false);
        this.structureColumn.setSortable(false);
        this.structureColumn.setCellValueFactory(new PropertyValueFactory(DataModelPropertiesForTableView.STRUCTURE.getText()));
        this.structureColumn.setStyle("-fx-alignment: CENTER");
        //
        this.getColumns().addAll(this.selectionColumn, this.nameColumn, this.structureColumn);
        //context menu
        this.contextMenu = new ContextMenu();
        this.setOnContextMenuRequested(this::showContextMenuForTableCell);
        //-copyMenuItem
        this.copyMenuItem = GuiUtil.createCopyMenuItem();
    }
    //
    //<editor-fold desc="private methods" defaultstate="collapsed">
    /**
     * Shows the context menu for the table cell the context menu was requested for (right-clicked or focused).
     *
     * @param aContextMenuEvent the context menu request event
     */
    private void showContextMenuForTableCell(ContextMenuEvent aContextMenuEvent) {
        GuiUtil.showCellContextMenu(this, this.contextMenu, aContextMenuEvent, this::createContextMenuItems);
    }
    //
    /**
     * Returns the context menu items matching the column of the given table position: no menu for the selection
     * column, a simple copy menu item for the name column and the harmonised structure context menu for the structure
     * column.
     *
     * @param aTablePosition the table position the context menu was requested for
     * @param anOwnerStage the stage of the table view
     * @return list of the context menu items, empty if no context menu should be shown
     */
    private List<MenuItem> createContextMenuItems(TablePosition aTablePosition, Stage anOwnerStage) {
        TableColumn tmpColumn = aTablePosition.getTableColumn();
        List<MenuItem> tmpMenuItems = new ArrayList<>();
        if (tmpColumn == this.nameColumn) {
            tmpMenuItems.add(this.copyMenuItem);
        } else if (tmpColumn == this.structureColumn) {
            MoleculeDataModel tmpMolecule = (MoleculeDataModel) this.getItems().get(aTablePosition.getRow());
            tmpMenuItems.addAll(GuiUtil.createStructureMenuItems(tmpMolecule, anOwnerStage));
        }
        //selection column: no context menu, the list stays empty
        return tmpMenuItems;
    }
    //</editor-fold>
    //
    //<editor-fold desc="public methods" defaultstate="collapsed">
    /**
     * Creates a page for the pagination for the dataTableView based on page index and settings, which shows the imported
     * molecules.
     *
     * @param aPageIndex index
     * @param aSettingsContainer SettingsContainer
     * @return Node page of pagination
     */
    public Node createMoleculeTableViewPage(int aPageIndex, SettingsContainer aSettingsContainer) {
        int tmpRowsPerPage = aSettingsContainer.getRowsPerPageSetting();
        int tmpFromIndex = aPageIndex * tmpRowsPerPage;
        int tmpToIndex = Math.min(tmpFromIndex + tmpRowsPerPage, this.itemsObservableList.size());
        this.getSelectAllCheckBox().setOnAction(event -> {
            this.selectionAllCheckBoxAction = true;
            for (MoleculeDataModel moleculeDataModel : this.itemsObservableList) {
                if (this.getSelectAllCheckBox().isSelected()) {
                    moleculeDataModel.setSelection(true);
                } else if (!this.getSelectAllCheckBox().isSelected()) {
                    moleculeDataModel.setSelection(false);
                }
            }
            this.selectionAllCheckBoxAction = false;
        });
        this.itemsObservableList.addListener((ListChangeListener<? super MoleculeDataModel>) change -> {
            if (this.selectionAllCheckBoxAction) {
                // No further action needed with column checkbox data when the select all checkbox is operated on
                return;
            }
            while (change.next()) {
                if (change.wasUpdated()) {
                    int checked = 0;
                    for (MoleculeDataModel tmpMoleculeDataModel : this.itemsObservableList) {
                        if (tmpMoleculeDataModel.isSelected()) {
                            checked++;
                        }
                    }
                    if (checked == this.itemsObservableList.size()) {
                        this.getSelectAllCheckBox().setSelected(true);
                        this.getSelectAllCheckBox().setIndeterminate(false);
                    } else if(checked == 0) {
                        this.getSelectAllCheckBox().setSelected(false);
                        this.getSelectAllCheckBox().setIndeterminate(false);
                    } else if(checked > 0) {
                        this.getSelectAllCheckBox().setSelected(false);
                        this.getSelectAllCheckBox().setIndeterminate(true);
                    }
                }
            }
        });
        List<MoleculeDataModel> tmpItems = this.itemsObservableList.subList(tmpFromIndex, tmpToIndex);
        for (MoleculeDataModel tmpMoleculeDataModel : tmpItems) {
            tmpMoleculeDataModel.setStructureImageWidth(this.structureColumn.getWidth());
        }
        GuiUtil.setImageStructureHeight(this, this.getHeight(), aSettingsContainer.getRowsPerPageSetting());
        this.setItems(FXCollections.observableArrayList(this.itemsObservableList.subList(tmpFromIndex, tmpToIndex)));
        this.scrollTo(0);
        return new BorderPane(this);
    }
    //
    /**
     * Adds a change listener to the height property of table view which sets the height for structure images to
     * each MoleculeDataModel object of the items list and refreshes the table view.
     * If image height is too small it will be set to GuiDefinitions.GUI_STRUCTURE_IMAGE_MIN_HEIGHT (50.0).
     *
     * @param aSettingsContainer SettingsContainer
     */
    public void addTableViewHeightListener(SettingsContainer aSettingsContainer) {
        this.heightProperty().addListener((observable, oldValue, newValue) -> {
            GuiUtil.setImageStructureHeight(this, newValue.doubleValue(), aSettingsContainer.getRowsPerPageSetting());
            this.refresh();
        });
    }
    //</editor-fold>
    //
    //<editor-fold desc="properties" defaulstate="collapsed">
    /**
     * Returns the column which holds the checkbox to select the corresponding item.
     *
     * @return TableColumn
     */
    public TableColumn<MoleculeDataModel, Boolean> getSelectionColumn() {
        return this.selectionColumn;
    }
    //
    /**
     * Returns the column that holds the name of the molecule.
     *
     * @return TableColumn
     */
    public TableColumn<MoleculeDataModel, String> getNameColumn() {
        return this.nameColumn;
    }
    //
    /**
     * Returns the column which shows the 2d structure of the molecule.
     *
     * @return TableColumn
     */
    public TableColumn<MoleculeDataModel, Image> getStructureColumn() {
        return this.structureColumn;
    }
    //
    /**
     * Returns menu item to copy.
     *
     * @return MenuItem
     */
    public MenuItem getCopyMenuItem() {
        return this.copyMenuItem;
    }
    //
    /**
     * Returns checkbox to de/select all molecules.
     *
     * @return CheckBox
     */
    public CheckBox getSelectAllCheckBox() {
        return this.selectAllCheckBox;
    }
    //
    /**
     * Returns the items of this tableview as a list of {@link MoleculeDataModel} objects.
     *
     * @return List items
     */
    public List<MoleculeDataModel> getItemsList() {
        return this.itemsObservableList;
    }
    //
    /**
     * Sets the given list of {@link MoleculeDataModel} objects as items of this table view.
     *
     * @param aListOfMolecules List
     */
    public void setItemsList(List<MoleculeDataModel> aListOfMolecules) {
        this.itemsObservableList = FXCollections.observableList(aListOfMolecules);
    }
    //</editor-fold>
}
