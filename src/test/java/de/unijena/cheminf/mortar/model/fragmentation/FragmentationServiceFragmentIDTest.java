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

package de.unijena.cheminf.mortar.model.fragmentation;

import de.unijena.cheminf.mortar.model.data.FragmentDataModel;
import de.unijena.cheminf.mortar.model.data.MoleculeDataModel;
import de.unijena.cheminf.mortar.model.fragmentation.algorithm.CDKExhaustiveFragmenter;
import de.unijena.cheminf.mortar.model.fragmentation.algorithm.ErtlFunctionalGroupsFinderFragmenter;
import de.unijena.cheminf.mortar.model.fragmentation.algorithm.IMoleculeFragmenter;
import de.unijena.cheminf.mortar.model.fragmentation.algorithm.ScaffoldGeneratorFragmenter;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tests the sorting of fragments and the assignment of fragment IDs of the {@link FragmentationService} class.
 *
 * @author Manuel Schauer
 */
public class FragmentationServiceFragmentIDTest {
    //<editor-fold desc="static initializer">
    /**
     * Sets the default locale to British English.
     */
    static {
        Locale.setDefault(Locale.of("en", "GB"));
    }
    //</editor-fold>
    //
    /**
     * Tests that fragments are sorted by molecule frequency (descending, ties by SMILES) and assigned IDs consisting of
     * the given ID prefix and their rank, independent of the order of the given map.
     */
    @Test
    public void testSortFragmentsAndAssignIDs() {
        Map<String, FragmentDataModel> tmpFragments = new HashMap<>();
        for (String tmpSmiles : new String[]{"CO", "CCO", "c1ccccc1", "CN"}) {
            tmpFragments.put(tmpSmiles, new FragmentDataModel(tmpSmiles, null, new HashMap<>()));
        }
        tmpFragments.get("CO").setMoleculeFrequency(2);
        tmpFragments.get("CCO").setMoleculeFrequency(5);
        tmpFragments.get("c1ccccc1").setMoleculeFrequency(2);
        tmpFragments.get("CN").setMoleculeFrequency(1);
        Map<String, FragmentDataModel> tmpSorted = FragmentationService.sortFragmentsAndAssignIDs(tmpFragments, "Ertl_algorithm_1");
        List<String> tmpSortedSmiles = new ArrayList<>(tmpSorted.keySet());
        Assertions.assertEquals(List.of("CCO", "CO", "c1ccccc1", "CN"), tmpSortedSmiles);
        Assertions.assertEquals("Ertl_algorithm_1_1", tmpSorted.get("CCO").getId());
        Assertions.assertEquals("Ertl_algorithm_1_2", tmpSorted.get("CO").getId());
        Assertions.assertEquals("Ertl_algorithm_1_3", tmpSorted.get("c1ccccc1").getId());
        Assertions.assertEquals("Ertl_algorithm_1_4", tmpSorted.get("CN").getId());
        //fragments without name return their ID as name
        Assertions.assertEquals("Ertl_algorithm_1_1", tmpSorted.get("CCO").getName());
        Assertions.assertThrows(NullPointerException.class, () -> FragmentationService.sortFragmentsAndAssignIDs(null, "Ertl_algorithm"));
    }
    //
    /**
     * Tests that after a real single fragmentation and a real pipeline fragmentation, every fragment in the fragment
     * lists of the molecules is the same instance as the respective fragment in the fragments map of the service,
     * has an ID, and has the right molecule frequency.
     *
     * @throws Exception if anything goes wrong
     */
    @Test
    public void testFragmentInstancesAndIDsOfRealFragmentations() throws Exception {
        List<MoleculeDataModel> tmpMolecules = FragmentationServiceFragmentIDTest.createTestMolecules();
        FragmentationService tmpService = new FragmentationService();
        tmpService.startSingleFragmentation(tmpMolecules, 3, false);
        FragmentationServiceFragmentIDTest.assertFragmentInstancesAndIDs(tmpService, tmpMolecules);
        tmpService.setPipelineFragmenter(new IMoleculeFragmenter[] {new ScaffoldGeneratorFragmenter(), new CDKExhaustiveFragmenter()});
        tmpService.setPipeliningFragmentationName("Pipeline");
        tmpService.startPipelineFragmentation(tmpMolecules, 3, false, false);
        FragmentationServiceFragmentIDTest.assertFragmentInstancesAndIDs(tmpService, tmpMolecules);
        tmpService.setPipelineFragmenter(new IMoleculeFragmenter[] {new CDKExhaustiveFragmenter(), new CDKExhaustiveFragmenter()});
        tmpService.setPipeliningFragmentationName("Pipeline");
        tmpService.startPipelineFragmentation(tmpMolecules, 3, false, false);
        FragmentationServiceFragmentIDTest.assertFragmentInstancesAndIDs(tmpService, tmpMolecules);
    }
    //
    /**
     * Tests that the fragment IDs of two fragmentations whose names only differ after the maximum length of the ID
     * prefix do not collide.
     *
     * @throws Exception if anything goes wrong
     */
    @Test
    public void testUniqueIDPrefixesOfLongFragmentationNames() throws Exception {
        List<MoleculeDataModel> tmpMolecules = FragmentationServiceFragmentIDTest.createTestMolecules();
        FragmentationService tmpService = new FragmentationService();
        Set<String> tmpIDs = new HashSet<>();
        int tmpNumberOfFragments = 0;
        for (String tmpName : new String[] {"A_very_long_pipeline_name_that_exceeds_the_1", "A_very_long_pipeline_name_that_exceeds_the_2"}) {
            tmpService.setPipelineFragmenter(new IMoleculeFragmenter[] {new ErtlFunctionalGroupsFinderFragmenter()});
            tmpService.setPipeliningFragmentationName(tmpName);
            tmpService.startPipelineFragmentation(tmpMolecules, 1, false, false);
            Assertions.assertFalse(tmpService.getFragments().isEmpty());
            for (FragmentDataModel tmpFragment : tmpService.getFragments().values()) {
                tmpIDs.add(tmpFragment.getId());
                tmpNumberOfFragments++;
            }
        }
        Assertions.assertEquals(tmpNumberOfFragments, tmpIDs.size());
    }
    //
    /**
     * Asserts that every fragment in the fragment lists of the given molecules for the current fragmentation of the
     * given service is the same instance as the respective fragment in the fragments map of the service and has an ID,
     * and that the molecule frequency of every fragment equals the number of molecules whose lists contain it.
     *
     * @param aService fragmentation service that ran the fragmentation
     * @param aMoleculeList fragmented molecules
     */
    private static void assertFragmentInstancesAndIDs(FragmentationService aService, List<MoleculeDataModel> aMoleculeList) {
        String tmpFragmentationName = aService.getCurrentFragmentationName();
        Map<String, FragmentDataModel> tmpFragments = aService.getFragments();
        Assertions.assertFalse(tmpFragments.isEmpty());
        for (MoleculeDataModel tmpMolecule : aMoleculeList) {
            if (!tmpMolecule.hasMoleculeUndergoneSpecificFragmentation(tmpFragmentationName)) {
                continue;
            }
            for (FragmentDataModel tmpFragment : tmpMolecule.getFragmentsOfSpecificFragmentation(tmpFragmentationName)) {
                Assertions.assertSame(tmpFragments.get(tmpFragment.getUniqueSmiles()), tmpFragment,
                        tmpFragmentationName + ": " + tmpFragment.getUniqueSmiles());
                Assertions.assertNotNull(tmpFragment.getId(), tmpFragmentationName + ": " + tmpFragment.getUniqueSmiles());
            }
        }
        //the molecule frequency of every fragment equals the number of molecules whose fragment list contains it
        for (FragmentDataModel tmpFragment : tmpFragments.values()) {
            long tmpNumberOfMolecules = aMoleculeList.stream()
                    .filter(aMolecule -> aMolecule.hasMoleculeUndergoneSpecificFragmentation(tmpFragmentationName)
                            && aMolecule.getFragmentsOfSpecificFragmentation(tmpFragmentationName).contains(tmpFragment))
                    .count();
            Assertions.assertEquals(tmpNumberOfMolecules, tmpFragment.getMoleculeFrequency(),
                    tmpFragmentationName + ": " + tmpFragment.getUniqueSmiles());
        }
    }
    //
    /**
     * Creates the molecules used for the fragmentations in the tests.
     *
     * @return list of molecule data models
     */
    private static List<MoleculeDataModel> createTestMolecules() {
        String[] tmpSmilesCodes = new String[] {
                "CN1C=NC2=C1C(=O)N(C(=O)N2C)C",
                "CC(C)CC1=CC=C(C=C1)C(C)C(=O)O",
                "CC(=O)OC1=CC=CC=C1C(=O)O",
                "COC1=CC2=CC(=CC=C2C=C1)C(C)C(=O)O",
                "CC(=O)NC1=CC=C(O)C=C1",
                "CN(C)CCOC(C1=CC=CC=C1)C2=CC=CC=C2",
                "O=C1C(O)=C(OC2=CC(O)=CC(O)=C12)C3=CC(O)=C(O)C=C3",
                "CN1CCCC1C2=CN=CC=C2",
                "C1=CC=C(C=C1)C2=CC=CC=C2",
                "C1=CC=C2C(=C1)C=CN2",
                "CN1C(=O)CN=C(C2=C1C=CC(=C2)Cl)C3=CC=CC=C3",
                "CNCCC(C1=CC=CC=C1)OC2=CC=C(C=C2)C(F)(F)F"
        };
        List<MoleculeDataModel> tmpMolecules = new ArrayList<>(tmpSmilesCodes.length);
        for (int i = 0; i < tmpSmilesCodes.length; i++) {
            MoleculeDataModel tmpMolecule = new MoleculeDataModel(tmpSmilesCodes[i], "Molecule_" + (i + 1), new HashMap<>());
            tmpMolecule.setId("Test_" + (i + 1));
            tmpMolecules.add(tmpMolecule);
        }
        return tmpMolecules;
    }
}
