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

import de.unijena.cheminf.mortar.controller.TabNames;
import de.unijena.cheminf.mortar.model.data.FragmentDataModel;
import de.unijena.cheminf.mortar.model.data.MoleculeDataModel;
import de.unijena.cheminf.mortar.model.fragmentation.algorithm.IMoleculeFragmenter;
import de.unijena.cheminf.mortar.model.settings.SettingsContainer;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openscience.cdk.interfaces.IAtom;
import org.openscience.cdk.interfaces.IAtomContainer;
import org.openscience.cdk.io.iterator.IteratingSDFReader;
import org.openscience.cdk.silent.SilentChemObjectBuilder;
import org.openscience.cdk.smiles.SmilesParser;

import java.io.File;
import java.io.FileReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Tests the structure (molecules and fragments) export functionalities of the {@link Exporter} class, especially
 * the export of the MORTAR IDs.
 *
 * @author Manuel Schauer
 */
public class ExporterStructureExportTest {
    //<editor-fold desc="static initializer">
    /**
     * Sets the default locale to British English.
     */
    static {
        Locale.setDefault(Locale.of("en", "GB"));
    }
    //</editor-fold>
    //
    // <editor-fold desc="test methods">
    /**
     * Tests exporting molecules to a CSV file with SMILES, name, and ID columns.
     *
     * @param aTempDir temporary directory provided by JUnit
     * @throws Exception if anything goes wrong
     */
    @Test
    public void testExportMoleculesAsCsvFile(@TempDir Path aTempDir) throws Exception {
        Exporter tmpExporter = new Exporter(new SettingsContainer());
        File tmpFile = aTempDir.resolve("molecules.csv").toFile();
        List<String> tmpFailed = tmpExporter.exportStructuresAsCsvFile(tmpFile, this.getMolecules(), ';', false);
        Assertions.assertNotNull(tmpFailed);
        Assertions.assertTrue(tmpFailed.isEmpty());
        List<String> tmpLines = Files.readAllLines(tmpFile.toPath());
        Assertions.assertEquals(3, tmpLines.size());
        Assertions.assertEquals("SMILES;Name;ID", tmpLines.get(0));
        Assertions.assertEquals("c1ccccc1;Benzene;Test_1", tmpLines.get(1));
        Assertions.assertEquals("CCO;Eth_anol;Test_2", tmpLines.get(2));
    }
    //
    /**
     * Tests exporting fragments to a CSV file including the molecule frequency and molecule percentage columns but
     * without the name column; the ID has to be in the second column instead.
     *
     * @param aTempDir temporary directory provided by JUnit
     * @throws Exception if anything goes wrong
     */
    @Test
    public void testExportFragmentsAsCsvFileWithFrequencies(@TempDir Path aTempDir) throws Exception {
        Exporter tmpExporter = new Exporter(new SettingsContainer());
        File tmpFile = aTempDir.resolve("fragments.csv").toFile();
        List<String> tmpFailed = tmpExporter.exportStructuresAsCsvFile(tmpFile, this.getFragments(), ',', true, false);
        Assertions.assertNotNull(tmpFailed);
        Assertions.assertTrue(tmpFailed.isEmpty());
        List<String> tmpLines = Files.readAllLines(tmpFile.toPath());
        Assertions.assertEquals("SMILES,ID,MoleculeFrequency,MoleculePercentage", tmpLines.get(0));
        Assertions.assertEquals("c1ccccc1,Ertl_algorithm_1,3,0.7500", tmpLines.get(1));
        Assertions.assertEquals("CO,Ertl_algorithm_2,1,0.2500", tmpLines.get(2));
    }
    //
    /**
     * Tests exporting a mixed list of molecules and fragments to a CSV file; fragments have to be written with their
     * ID as name.
     *
     * @param aTempDir temporary directory provided by JUnit
     * @throws Exception if anything goes wrong
     */
    @Test
    public void testExportMixedStructuresAsCsvFile(@TempDir Path aTempDir) throws Exception {
        Exporter tmpExporter = new Exporter(new SettingsContainer());
        List<MoleculeDataModel> tmpList = new ArrayList<>(this.getMolecules());
        tmpList.addAll(this.getFragments());
        File tmpFile = aTempDir.resolve("mixed.csv").toFile();
        tmpExporter.exportStructuresAsCsvFile(tmpFile, tmpList, ';', false);
        List<String> tmpLines = Files.readAllLines(tmpFile.toPath());
        Assertions.assertEquals("c1ccccc1;Ertl_algorithm_1;Ertl_algorithm_1", tmpLines.get(3));
    }
    //
    /**
     * Tests the fragments tab CSV export, which has to contain the fragment IDs in the second column.
     *
     * @param aTempDir temporary directory provided by JUnit
     * @throws Exception if anything goes wrong
     */
    @Test
    public void testExportFragmentsTabCsvFile(@TempDir Path aTempDir) throws Exception {
        Exporter tmpExporter = new Exporter(new SettingsContainer());
        File tmpFile = aTempDir.resolve("fragmentsTab.csv").toFile();
        List<String> tmpFailed = tmpExporter.exportCsvFile(tmpFile, this.getFragments(), "Ertl algorithm", ';', TabNames.FRAGMENTS);
        Assertions.assertNotNull(tmpFailed);
        Assertions.assertTrue(tmpFailed.isEmpty());
        List<String> tmpLines = Files.readAllLines(tmpFile.toPath());
        Assertions.assertEquals("SMILES;ID;Frequency;Percentage;MoleculeFrequency;MoleculePercentage", tmpLines.get(0));
        Assertions.assertTrue(tmpLines.get(1).startsWith("c1ccccc1;Ertl_algorithm_1;"));
    }
    //
    /**
     * Tests that fragments exported from the fragments tab to a CSV file get their IDs as names when the file is
     * re-imported into MORTAR (and not their frequencies, see GitHub issue #47), and that the re-imported molecules
     * get new IDs derived from the file name.
     *
     * @param aTempDir temporary directory provided by JUnit
     * @throws Exception if anything goes wrong
     */
    @Test
    public void testReImportOfExportedFragments(@TempDir Path aTempDir) throws Exception {
        SettingsContainer tmpSettingsContainer = new SettingsContainer();
        Exporter tmpExporter = new Exporter(tmpSettingsContainer);
        File tmpFile = aTempDir.resolve("Exported Fragments.csv").toFile();
        tmpExporter.exportCsvFile(tmpFile, this.getFragments(), "Ertl algorithm", ';', TabNames.FRAGMENTS);
        Importer tmpImporter = new Importer(tmpSettingsContainer);
        List<MoleculeDataModel> tmpReImported = tmpImporter.importMoleculeFile(tmpFile, false, false, false);
        Assertions.assertEquals(2, tmpReImported.size());
        Assertions.assertEquals("Ertl_algorithm_1", tmpReImported.get(0).getName());
        Assertions.assertEquals("Ertl_algorithm_2", tmpReImported.get(1).getName());
        Assertions.assertEquals("Exported_Fragments_1", tmpReImported.get(0).getId());
        Assertions.assertEquals("Exported_Fragments_2", tmpReImported.get(1).getId());
    }
    //
    /**
     * Tests exporting molecules and fragments to a single SD file with generated 2D coordinates, the names (fragments:
     * IDs) as titles, and the IDs as data field.
     *
     * @param aTempDir temporary directory provided by JUnit
     * @throws Exception if anything goes wrong
     */
    @Test
    public void testExportStructuresAsSDFile(@TempDir Path aTempDir) throws Exception {
        Exporter tmpExporter = new Exporter(new SettingsContainer());
        List<MoleculeDataModel> tmpList = new ArrayList<>(this.getMolecules());
        tmpList.addAll(this.getFragments());
        File tmpFile = aTempDir.resolve("structures.sdf").toFile();
        List<String> tmpFailed = tmpExporter.exportStructuresAsSDFile(tmpFile, tmpList, true);
        Assertions.assertNotNull(tmpFailed);
        Assertions.assertTrue(tmpFailed.isEmpty());
        List<IAtomContainer> tmpReadStructures = new ArrayList<>();
        try (IteratingSDFReader tmpReader = new IteratingSDFReader(new FileReader(tmpFile), SilentChemObjectBuilder.getInstance())) {
            while (tmpReader.hasNext()) {
                tmpReadStructures.add(tmpReader.next());
            }
        }
        Assertions.assertEquals(4, tmpReadStructures.size());
        Assertions.assertEquals("Benzene", tmpReadStructures.get(0).getTitle());
        Assertions.assertEquals("Test_1", tmpReadStructures.get(0).getProperty(Exporter.ID_PROPERTY_KEY));
        Assertions.assertEquals(6, tmpReadStructures.get(0).getAtomCount());
        Assertions.assertNotNull(tmpReadStructures.get(0).getAtom(0).getPoint2d());
        Assertions.assertEquals("Eth;anol", tmpReadStructures.get(1).getTitle());
        Assertions.assertEquals("Ertl_algorithm_1", tmpReadStructures.get(2).getTitle());
        Assertions.assertEquals("Ertl_algorithm_1", tmpReadStructures.get(2).getProperty(Exporter.ID_PROPERTY_KEY));
    }
    //
    /**
     * Tests that the fragments tab SD export writes the fragment ID as title and no internal name field, and that it
     * does not change the atom container cached in the data model (kept atom container setting).
     *
     * @param aTempDir temporary directory provided by JUnit
     * @throws Exception if anything goes wrong
     */
    @Test
    public void testFragmentChemicalFileExportKeepsCachedAtomContainer(@TempDir Path aTempDir) throws Exception {
        IAtomContainer tmpCachedContainer = new SmilesParser(SilentChemObjectBuilder.getInstance()).parseSmiles("OC1=CC=CC=C1");
        tmpCachedContainer.setTitle("Glucoside X");
        tmpCachedContainer.setProperty(Importer.MOLECULE_NAME_PROPERTY_KEY, "Glucoside X");
        //keeps the given atom container, like with the respective setting
        FragmentDataModel tmpFragment = new FragmentDataModel(tmpCachedContainer, false);
        tmpFragment.setId("Sugar_Removal_Utility_1");
        Exporter tmpExporter = new Exporter(new SettingsContainer());
        File tmpFile = aTempDir.resolve("fragments.sdf").toFile();
        List<String> tmpFailed = tmpExporter.exportFragmentsAsChemicalFile(tmpFile, List.of(tmpFragment), ChemFileTypes.SDF, false, true);
        Assertions.assertNotNull(tmpFailed);
        Assertions.assertTrue(tmpFailed.isEmpty());
        IAtomContainer tmpReadFragment;
        try (IteratingSDFReader tmpReader = new IteratingSDFReader(new FileReader(tmpFile), SilentChemObjectBuilder.getInstance())) {
            tmpReadFragment = tmpReader.next();
        }
        Assertions.assertEquals("Sugar_Removal_Utility_1", tmpReadFragment.getTitle());
        Assertions.assertEquals("Sugar_Removal_Utility_1", tmpReadFragment.getProperty(Exporter.ID_PROPERTY_KEY));
        Assertions.assertNull(tmpReadFragment.getProperty(Importer.MOLECULE_NAME_PROPERTY_KEY));
        //the cached atom container of the data model is not changed by the export
        Assertions.assertSame(tmpCachedContainer, tmpFragment.getAtomContainer());
        Assertions.assertEquals("Glucoside X", tmpCachedContainer.getTitle());
        Assertions.assertEquals("Glucoside X", tmpCachedContainer.getProperty(Importer.MOLECULE_NAME_PROPERTY_KEY));
        Assertions.assertNull(tmpCachedContainer.getProperty(Exporter.ID_PROPERTY_KEY));
    }
    //
    /**
     * Tests that the actual export destination is the newly created subdirectory for exports into separate files and
     * the chosen file for exports into a single file.
     *
     * @param aTempDir temporary directory provided by JUnit
     * @throws Exception if anything goes wrong
     */
    @Test
    public void testActualExportDestination(@TempDir Path aTempDir) throws Exception {
        File tmpChosenDirectory = aTempDir.toFile();
        Exporter tmpSeparateFilesExporter = new Exporter(new SettingsContainer());
        tmpSeparateFilesExporter.exportFragmentsAsChemicalFile(tmpChosenDirectory, this.getFragments(), ChemFileTypes.SDF, true, false);
        File tmpDestination = tmpSeparateFilesExporter.getActualExportDestination(tmpChosenDirectory);
        Assertions.assertTrue(tmpDestination.isDirectory());
        Assertions.assertEquals(tmpChosenDirectory, tmpDestination.getParentFile());
        //the files are named after the fragment IDs
        Assertions.assertTrue(new File(tmpDestination, "Ertl_algorithm_1.sdf").isFile());
        Assertions.assertTrue(new File(tmpDestination, "Ertl_algorithm_2.sdf").isFile());
        Assertions.assertEquals(2, tmpDestination.listFiles().length);
        Exporter tmpPDBExporter = new Exporter(new SettingsContainer());
        File tmpPDBDirectory = Files.createDirectory(aTempDir.resolve("pdb")).toFile();
        tmpPDBExporter.exportFragmentsAsChemicalFile(tmpPDBDirectory, this.getFragments(), ChemFileTypes.PDB, true);
        File tmpPDBDestination = tmpPDBExporter.getActualExportDestination(tmpPDBDirectory);
        Assertions.assertTrue(new File(tmpPDBDestination, "Ertl_algorithm_1.pdb").isFile());
        Assertions.assertTrue(new File(tmpPDBDestination, "Ertl_algorithm_2.pdb").isFile());
        Exporter tmpSingleFileExporter = new Exporter(new SettingsContainer());
        File tmpFile = aTempDir.resolve("fragments.sdf").toFile();
        tmpSingleFileExporter.exportFragmentsAsChemicalFile(tmpFile, this.getFragments(), ChemFileTypes.SDF, true, true);
        Assertions.assertEquals(tmpFile, tmpSingleFileExporter.getActualExportDestination(tmpFile));
    }
    //
    /**
     * Tests that numbers in the CSV exports are always written with '.' as decimal separator, independent of the
     * default locale.
     *
     * @param aTempDir temporary directory provided by JUnit
     * @throws Exception if anything goes wrong
     */
    @Test
    public void testCsvExportsIndependentOfDefaultLocale(@TempDir Path aTempDir) throws Exception {
        Locale tmpDefaultLocale = Locale.getDefault();
        try {
            Locale.setDefault(Locale.GERMANY);
            Exporter tmpExporter = new Exporter(new SettingsContainer());
            File tmpFragmentsTabFile = aTempDir.resolve("fragmentsTab.csv").toFile();
            tmpExporter.exportCsvFile(tmpFragmentsTabFile, this.getFragments(), "Ertl algorithm", ';', TabNames.FRAGMENTS);
            Assertions.assertTrue(Files.readAllLines(tmpFragmentsTabFile.toPath()).get(1).endsWith(";3;0.7500"));
            File tmpStructuresFile = aTempDir.resolve("structures.csv").toFile();
            tmpExporter.exportStructuresAsCsvFile(tmpStructuresFile, this.getFragments(), ';', true, false);
            Assertions.assertEquals("c1ccccc1;Ertl_algorithm_1;3;0.7500", Files.readAllLines(tmpStructuresFile.toPath()).get(1));
        } finally {
            Locale.setDefault(tmpDefaultLocale);
        }
    }
    //
    /**
     * Tests that only the selected molecules are returned for the molecule export and that only these end up in the
     * exported file.
     *
     * @param aTempDir temporary directory provided by JUnit
     * @throws Exception if anything goes wrong
     */
    @Test
    public void testOnlySelectedMoleculesAreExported(@TempDir Path aTempDir) throws Exception {
        List<MoleculeDataModel> tmpMolecules = this.getMolecules();
        MoleculeDataModel tmpMethanol = new MoleculeDataModel("CO", "Methanol", new HashMap<>());
        tmpMethanol.setId("Test_3");
        tmpMolecules.add(tmpMethanol);
        //molecules are selected by default; deselect the second one
        tmpMolecules.get(1).setSelection(false);
        List<MoleculeDataModel> tmpSelected = Exporter.getSelectedMolecules(tmpMolecules);
        Assertions.assertEquals(List.of(tmpMolecules.get(0), tmpMethanol), tmpSelected);
        Exporter tmpExporter = new Exporter(new SettingsContainer());
        File tmpFile = aTempDir.resolve("selected.csv").toFile();
        tmpExporter.exportStructuresAsCsvFile(tmpFile, tmpSelected, ';', false);
        List<String> tmpLines = Files.readAllLines(tmpFile.toPath());
        Assertions.assertEquals(List.of("SMILES;Name;ID", "c1ccccc1;Benzene;Test_1", "CO;Methanol;Test_3"), tmpLines);
        //no selected molecules and null input
        tmpMolecules.forEach(tmpMolecule -> tmpMolecule.setSelection(false));
        Assertions.assertTrue(Exporter.getSelectedMolecules(tmpMolecules).isEmpty());
        Assertions.assertTrue(Exporter.getSelectedMolecules(null).isEmpty());
    }
    //
    /**
     * Tests that duplicated file extensions (as appended by the native save dialog on macOS) are removed and other
     * file names stay unchanged.
     */
    @Test
    public void testRemoveDuplicatedFileExtension() {
        File tmpDirectory = new File("exports");
        Assertions.assertEquals(new File(tmpDirectory, "Overview.sdf"),
                Exporter.removeDuplicatedFileExtension(new File(tmpDirectory, "Overview.sdf.sdf"), ".sdf"));
        Assertions.assertEquals(new File(tmpDirectory, "Overview.sdf"),
                Exporter.removeDuplicatedFileExtension(new File(tmpDirectory, "Overview.sdf.SDF.sdf"), ".sdf"));
        Assertions.assertEquals(new File(tmpDirectory, "Overview.sdf"),
                Exporter.removeDuplicatedFileExtension(new File(tmpDirectory, "Overview.sdf"), ".sdf"));
        Assertions.assertEquals(new File(tmpDirectory, "Overview.csv.sdf"),
                Exporter.removeDuplicatedFileExtension(new File(tmpDirectory, "Overview.csv.sdf"), ".sdf"));
        Assertions.assertEquals(new File(tmpDirectory, "Overview"),
                Exporter.removeDuplicatedFileExtension(new File(tmpDirectory, "Overview"), ".csv"));
    }
    //
    /**
     * Tests exporting structures to a single SD file without the generation of 2D atom coordinates: all atom
     * coordinates are 0.
     *
     * @param aTempDir temporary directory provided by JUnit
     * @throws Exception if anything goes wrong
     */
    @Test
    public void testExportStructuresAsSDFileWithoutCoordinates(@TempDir Path aTempDir) throws Exception {
        Exporter tmpExporter = new Exporter(new SettingsContainer());
        File tmpFile = aTempDir.resolve("structures.sdf").toFile();
        List<String> tmpFailed = tmpExporter.exportStructuresAsSDFile(tmpFile, this.getMolecules(), false);
        Assertions.assertNotNull(tmpFailed);
        Assertions.assertTrue(tmpFailed.isEmpty());
        int tmpNumberOfStructures = 0;
        try (IteratingSDFReader tmpReader = new IteratingSDFReader(new FileReader(tmpFile), SilentChemObjectBuilder.getInstance())) {
            while (tmpReader.hasNext()) {
                IAtomContainer tmpStructure = tmpReader.next();
                tmpNumberOfStructures++;
                for (IAtom tmpAtom : tmpStructure.atoms()) {
                    Assertions.assertTrue(tmpAtom.getPoint2d() == null
                            || (tmpAtom.getPoint2d().x == 0.0 && tmpAtom.getPoint2d().y == 0.0));
                    Assertions.assertTrue(tmpAtom.getPoint3d() == null
                            || (tmpAtom.getPoint3d().x == 0.0 && tmpAtom.getPoint3d().y == 0.0 && tmpAtom.getPoint3d().z == 0.0));
                }
            }
        }
        Assertions.assertEquals(2, tmpNumberOfStructures);
    }
    //
    /**
     * Tests which data fields are written to an SD file for an imported molecule with an original data field (the
     * original field and the MORTAR ID, but not the internal name field) and that a fragment that got the name of its
     * parent molecule from the fragmenter is written with its ID as title, also as name in a CSV file.
     *
     * @param aTempDir temporary directory provided by JUnit
     * @throws Exception if anything goes wrong
     */
    @Test
    public void testExportedDataFieldsAndFragmentNames(@TempDir Path aTempDir) throws Exception {
        Map<Object, Object> tmpProperties = new HashMap<>();
        tmpProperties.put(Importer.MOLECULE_NAME_PROPERTY_KEY, "Glucoside X");
        tmpProperties.put("ChEBI_ID", "CHEBI:12345");
        MoleculeDataModel tmpMolecule = new MoleculeDataModel("OCC1OC(OC2=CC=CC=C2)C(O)C(O)C1O", "Glucoside X", tmpProperties);
        tmpMolecule.setId("Test_1");
        //like a Sugar Removal Utility fragment, which gets the name and properties of its parent molecule
        FragmentDataModel tmpFragment = new FragmentDataModel("OC1=CC=CC=C1", "Glucoside X", new HashMap<>(tmpProperties));
        tmpFragment.setId("Sugar_Removal_Utility_1");
        tmpFragment.getProperties().put(IMoleculeFragmenter.FRAGMENT_CATEGORY_PROPERTY_KEY, "aglycone");
        Exporter tmpExporter = new Exporter(new SettingsContainer());
        File tmpFile = aTempDir.resolve("structures.sdf").toFile();
        List<String> tmpFailed = tmpExporter.exportStructuresAsSDFile(tmpFile, List.of(tmpMolecule, tmpFragment), false);
        Assertions.assertNotNull(tmpFailed);
        Assertions.assertTrue(tmpFailed.isEmpty());
        List<IAtomContainer> tmpReadStructures = new ArrayList<>(2);
        try (IteratingSDFReader tmpReader = new IteratingSDFReader(new FileReader(tmpFile), SilentChemObjectBuilder.getInstance())) {
            while (tmpReader.hasNext()) {
                tmpReadStructures.add(tmpReader.next());
            }
        }
        Assertions.assertEquals(2, tmpReadStructures.size());
        Assertions.assertEquals("Glucoside X", tmpReadStructures.get(0).getTitle());
        Assertions.assertEquals("Test_1", tmpReadStructures.get(0).getProperty(Exporter.ID_PROPERTY_KEY));
        Assertions.assertEquals("CHEBI:12345", tmpReadStructures.get(0).getProperty("ChEBI_ID"));
        Assertions.assertNull(tmpReadStructures.get(0).getProperty(Importer.MOLECULE_NAME_PROPERTY_KEY));
        Assertions.assertEquals("Sugar_Removal_Utility_1", tmpReadStructures.get(1).getTitle());
        Assertions.assertEquals("Sugar_Removal_Utility_1", tmpReadStructures.get(1).getProperty(Exporter.ID_PROPERTY_KEY));
        Assertions.assertNull(tmpReadStructures.get(1).getProperty(Importer.MOLECULE_NAME_PROPERTY_KEY));
        //the CDK writer replaces characters that are not allowed in data field names
        String tmpCategoryFieldName = IMoleculeFragmenter.FRAGMENT_CATEGORY_PROPERTY_KEY.replace('.', '_');
        //the data field of the parent molecule does not apply to the fragment, but its category assigned by the fragmenter does
        Assertions.assertNull(tmpReadStructures.get(1).getProperty("ChEBI_ID"));
        Assertions.assertEquals("aglycone", tmpReadStructures.get(1).getProperty(tmpCategoryFieldName));
        //same for the fragments tab export
        File tmpFragmentsTabFile = aTempDir.resolve("fragmentsTab.sdf").toFile();
        tmpFailed = tmpExporter.exportFragmentsAsChemicalFile(tmpFragmentsTabFile, List.of(tmpFragment), ChemFileTypes.SDF, true, true);
        Assertions.assertTrue(tmpFailed.isEmpty());
        try (IteratingSDFReader tmpReader = new IteratingSDFReader(new FileReader(tmpFragmentsTabFile), SilentChemObjectBuilder.getInstance())) {
            IAtomContainer tmpReadFragment = tmpReader.next();
            Assertions.assertEquals("Sugar_Removal_Utility_1", tmpReadFragment.getProperty(Exporter.ID_PROPERTY_KEY));
            Assertions.assertNull(tmpReadFragment.getProperty("ChEBI_ID"));
            Assertions.assertEquals("aglycone", tmpReadFragment.getProperty(tmpCategoryFieldName));
        }
        //the data models are not changed by the export
        Assertions.assertEquals("Glucoside X", tmpMolecule.getProperties().get(Importer.MOLECULE_NAME_PROPERTY_KEY));
        Assertions.assertEquals("CHEBI:12345", tmpFragment.getProperties().get("ChEBI_ID"));
        File tmpCsvFile = aTempDir.resolve("structures.csv").toFile();
        tmpExporter.exportStructuresAsCsvFile(tmpCsvFile, List.of(tmpMolecule, tmpFragment), ';', false);
        List<String> tmpLines = Files.readAllLines(tmpCsvFile.toPath());
        Assertions.assertEquals("OCC1OC(OC2=CC=CC=C2)C(O)C(O)C1O;Glucoside X;Test_1", tmpLines.get(1));
        Assertions.assertEquals("OC1=CC=CC=C1;Sugar_Removal_Utility_1;Sugar_Removal_Utility_1", tmpLines.get(2));
    }
    //
    /**
     * Tests that line breaks in molecule names do not corrupt exported files: a molecule without title gets its name
     * from a data field with multiple lines at import. All records must be complete after re-importing the exported SD
     * file (MDL V2000 and V3000), and the CSV files must have one row per molecule.
     *
     * @param aTempDir temporary directory provided by JUnit
     * @throws Exception if anything goes wrong
     */
    @Test
    public void testNamesWithLineBreaks(@TempDir Path aTempDir) throws Exception {
        String tmpMolBlock = "\n  CDK\n\n  1  0  0  0  0  0  0  0  0  0999 V2000\n    0.0000    0.0000    0.0000 C   0  0\nM  END\n";
        File tmpImportFile = aTempDir.resolve("import.sdf").toFile();
        Files.writeString(tmpImportFile.toPath(),
                tmpMolBlock + "> <IUPAC Names>\nmethane\ncarbane\n\n$$$$\nSecond" + tmpMolBlock + "$$$$\n");
        SettingsContainer tmpSettingsContainer = new SettingsContainer();
        List<MoleculeDataModel> tmpImported = new Importer(tmpSettingsContainer).importMoleculeFile(tmpImportFile, true, false, false);
        Assertions.assertEquals(2, tmpImported.size());
        Assertions.assertEquals("methane\ncarbane", tmpImported.getFirst().getName());
        Exporter tmpExporter = new Exporter(tmpSettingsContainer);
        for (boolean tmpIsAlwaysV3000 : new boolean[]{false, true}) {
            tmpSettingsContainer.setAlwaysMDLV3000FormatAtExportSetting(tmpIsAlwaysV3000);
            File tmpSDFile = aTempDir.resolve("export" + tmpIsAlwaysV3000 + ".sdf").toFile();
            Assertions.assertTrue(tmpExporter.exportStructuresAsSDFile(tmpSDFile, tmpImported, true).isEmpty());
            List<MoleculeDataModel> tmpReImported = new Importer(tmpSettingsContainer).importMoleculeFile(tmpSDFile, true, false, false);
            Assertions.assertEquals(List.of("methane carbane", "Second"), tmpReImported.stream().map(MoleculeDataModel::getName).toList());
            Assertions.assertEquals(List.of("C", "C"), tmpReImported.stream().map(MoleculeDataModel::getUniqueSmiles).toList());
        }
        File tmpCsvFile = aTempDir.resolve("export.csv").toFile();
        tmpExporter.exportStructuresAsCsvFile(tmpCsvFile, tmpImported, ';', false);
        Assertions.assertEquals(List.of("SMILES;Name;ID", "C;methane carbane;import_1", "C;Second;import_2"),
                Files.readAllLines(tmpCsvFile.toPath()));
        File tmpItemsTabFile = aTempDir.resolve("itemsTab.csv").toFile();
        tmpExporter.exportCsvFile(tmpItemsTabFile, tmpImported, "Ertl algorithm", ';', TabNames.ITEMIZATION);
        List<String> tmpItemsTabLines = Files.readAllLines(tmpItemsTabFile.toPath());
        Assertions.assertEquals(3, tmpItemsTabLines.size());
        Assertions.assertEquals("methane carbane;C;import_1", tmpItemsTabLines.get(1));
        Assertions.assertEquals("a b c", Exporter.toSingleLine("\r\na\r\nb\n\rc\n"));
    }
    //
    /**
     * Tests that names that are too long for the title line of a molfile are not lost: the title is cut off by the CDK
     * writers, so the full name has to be in a separate data field, which is used as name at re-import unless the title
     * was changed. The data field must not be written for names that fit into the title line.
     *
     * @param aTempDir temporary directory provided by JUnit
     * @throws Exception if anything goes wrong
     */
    @Test
    public void testLongNames(@TempDir Path aTempDir) throws Exception {
        //the second name has a space at the end of the title line
        List<String> tmpNames = List.of("a".repeat(80), "b".repeat(79) + " " + "b".repeat(20), "c".repeat(300));
        List<MoleculeDataModel> tmpMolecules = new ArrayList<>(tmpNames.size());
        for (String tmpName : tmpNames) {
            MoleculeDataModel tmpMolecule = new MoleculeDataModel("CCO", tmpName, new HashMap<>());
            tmpMolecule.setId("Test_" + (tmpMolecules.size() + 1));
            tmpMolecules.add(tmpMolecule);
        }
        SettingsContainer tmpSettingsContainer = new SettingsContainer();
        Exporter tmpExporter = new Exporter(tmpSettingsContainer);
        for (boolean tmpIsAlwaysV3000 : new boolean[]{false, true}) {
            tmpSettingsContainer.setAlwaysMDLV3000FormatAtExportSetting(tmpIsAlwaysV3000);
            File tmpFile = aTempDir.resolve("export" + tmpIsAlwaysV3000 + ".sdf").toFile();
            Assertions.assertTrue(tmpExporter.exportStructuresAsSDFile(tmpFile, tmpMolecules, true).isEmpty());
            List<MoleculeDataModel> tmpReImported = new Importer(tmpSettingsContainer).importMoleculeFile(tmpFile, true, false, false);
            Assertions.assertEquals(tmpNames, tmpReImported.stream().map(MoleculeDataModel::getName).toList());
            Assertions.assertFalse(tmpReImported.get(0).getProperties().containsKey(Exporter.NAME_PROPERTY_KEY));
            Assertions.assertEquals(tmpNames.get(1), tmpReImported.get(1).getProperties().get(Exporter.NAME_PROPERTY_KEY));
            //a title that was changed after the export is used instead of the full name; the outdated full name is not exported again
            Files.writeString(tmpFile.toPath(), Files.readString(tmpFile.toPath()).replaceFirst("(?m)^c{80}$", "Ethanol"));
            tmpReImported = new Importer(tmpSettingsContainer).importMoleculeFile(tmpFile, true, false, false);
            Assertions.assertEquals("Ethanol", tmpReImported.get(2).getName());
            tmpExporter.exportStructuresAsSDFile(tmpFile, tmpReImported.subList(2, 3), true);
            Assertions.assertFalse(Files.readString(tmpFile.toPath()).contains(Exporter.NAME_PROPERTY_KEY));
        }
    }
    //
    /**
     * Tests that the file chosen in the save dialog gets the file extension exactly once: appended if missing (case
     * ignored), and a duplicated extension removed.
     */
    @Test
    public void testGetFileWithExtension() {
        File tmpDirectory = new File("exports");
        Assertions.assertEquals(new File(tmpDirectory, "Export.csv"), Exporter.getFileWithExtension(new File(tmpDirectory, "Export"), ".csv"));
        Assertions.assertEquals(new File(tmpDirectory, "Export.csv"), Exporter.getFileWithExtension(new File(tmpDirectory, "Export.csv"), ".csv"));
        Assertions.assertEquals(new File(tmpDirectory, "Export.CSV"), Exporter.getFileWithExtension(new File(tmpDirectory, "Export.CSV"), ".csv"));
        Assertions.assertEquals(new File(tmpDirectory, "Export.sdf"), Exporter.getFileWithExtension(new File(tmpDirectory, "Export.sdf.sdf"), ".sdf"));
        Assertions.assertEquals(new File(tmpDirectory, "Export.csv.sdf"), Exporter.getFileWithExtension(new File(tmpDirectory, "Export.csv"), ".sdf"));
    }
    //
    /**
     * Tests that a confirmation to replace an existing file is needed if, and only if, the file to export to differs
     * from the file chosen in the save dialog (which has checked only the chosen file) and already exists.
     *
     * @param aTempDir temporary directory provided by JUnit
     * @throws Exception if anything goes wrong
     */
    @Test
    public void testIsReplaceConfirmationNeeded(@TempDir Path aTempDir) throws Exception {
        File tmpExistingFile = Files.createFile(aTempDir.resolve("Export.sdf")).toFile();
        //duplicated extension of the macOS save dialog removed: the existing file would be overwritten without warning
        File tmpChosenFile = new File(aTempDir.toFile(), "Export.sdf.sdf");
        Assertions.assertTrue(Exporter.isReplaceConfirmationNeeded(tmpChosenFile, Exporter.getFileWithExtension(tmpChosenFile, ".sdf")));
        //extension appended to the chosen name
        tmpChosenFile = new File(aTempDir.toFile(), "Export");
        Assertions.assertTrue(Exporter.isReplaceConfirmationNeeded(tmpChosenFile, Exporter.getFileWithExtension(tmpChosenFile, ".sdf")));
        //name unchanged: the save dialog has already asked
        Assertions.assertFalse(Exporter.isReplaceConfirmationNeeded(tmpExistingFile, Exporter.getFileWithExtension(tmpExistingFile, ".sdf")));
        //changed name of a file that does not exist
        tmpChosenFile = new File(aTempDir.toFile(), "New.sdf.sdf");
        Assertions.assertFalse(Exporter.isReplaceConfirmationNeeded(tmpChosenFile, Exporter.getFileWithExtension(tmpChosenFile, ".sdf")));
    }
    //</editor-fold>
    //
    //<editor-fold desc="private methods">
    /**
     * Returns two test molecules with IDs, one of them with a CSV separator char in its name.
     *
     * @return list of molecule data models
     */
    private List<MoleculeDataModel> getMolecules() {
        List<MoleculeDataModel> tmpList = new ArrayList<>(2);
        MoleculeDataModel tmpBenzene = new MoleculeDataModel("c1ccccc1", "Benzene", new HashMap<>());
        tmpBenzene.setId("Test_1");
        tmpList.add(tmpBenzene);
        MoleculeDataModel tmpEthanol = new MoleculeDataModel("CCO", "Eth;anol", new HashMap<>());
        tmpEthanol.setId("Test_2");
        tmpList.add(tmpEthanol);
        return tmpList;
    }
    //
    /**
     * Returns two test fragments without names but with IDs and frequencies.
     *
     * @return list of fragment data models
     */
    private List<FragmentDataModel> getFragments() {
        List<FragmentDataModel> tmpList = new ArrayList<>(2);
        FragmentDataModel tmpBenzene = new FragmentDataModel("c1ccccc1", null, new HashMap<>());
        tmpBenzene.setId("Ertl_algorithm_1");
        tmpBenzene.setMoleculeFrequency(3);
        tmpBenzene.setMoleculePercentage(0.75);
        tmpList.add(tmpBenzene);
        FragmentDataModel tmpMethanol = new FragmentDataModel("CO", null, new HashMap<>());
        tmpMethanol.setId("Ertl_algorithm_2");
        tmpMethanol.setMoleculeFrequency(1);
        tmpMethanol.setMoleculePercentage(0.25);
        tmpList.add(tmpMethanol);
        return tmpList;
    }
    //</editor-fold>
}
