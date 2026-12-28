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
import de.unijena.cheminf.mortar.model.fragmentation.algorithm.ErtlFunctionalGroupsFinderFragmenter;
import de.unijena.cheminf.mortar.model.fragmentation.algorithm.IMoleculeFragmenter;
import de.unijena.cheminf.mortar.model.util.ChemUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Test class for the cleanup of fragmentation results that is done when both result tabs of a fragmentation are
 * closed, i.e. {@link FragmentationService#clearFragmentationsNotDisplayedAnymore(Set, Set, List, Map)}.
 *
 * @author Jonas Schaub
 */
class FragmentationCleanupTest {
    /**
     * Constructor that sets the default locale to british english, which is needed because the fragmenters load their
     * settings tooltips from the message bundle.
     */
    public FragmentationCleanupTest() {
        Locale.setDefault(Locale.of("en", "GB"));
    }
    //
    /**
     * Fragments a few molecules, cleans the results up as it is done when both result tabs are closed, and checks that
     * no references to the fragments are left and that the next fragmentation gets the freed name again.
     *
     * @throws Exception if anything goes wrong
     */
    @Test
    void clearCurrentFragmentationTest() throws Exception {
        FragmentationService tmpService = FragmentationCleanupTest.createServiceWithErtlFragmenter();
        List<MoleculeDataModel> tmpMolecules = FragmentationCleanupTest.createMolecules();
        tmpService.startSingleFragmentation(tmpMolecules, 1, false);
        String tmpFragmentationName = tmpService.getCurrentFragmentationName();
        Assertions.assertNotNull(tmpService.getFragments());
        for (MoleculeDataModel tmpMolecule : tmpMolecules) {
            Assertions.assertTrue(tmpMolecule.hasMoleculeUndergoneSpecificFragmentation(tmpFragmentationName));
        }
        tmpService.clearFragmentationsNotDisplayedAnymore(Set.of(tmpFragmentationName), Set.of(), tmpMolecules, new HashMap<>());
        Assertions.assertNull(tmpService.getFragments());
        for (MoleculeDataModel tmpMolecule : tmpMolecules) {
            Assertions.assertFalse(tmpMolecule.hasMoleculeUndergoneSpecificFragmentation(tmpFragmentationName));
            Assertions.assertNull(tmpMolecule.getFragmentsOfSpecificFragmentation(tmpFragmentationName));
            Assertions.assertFalse(tmpMolecule.getFragmentFrequencies().containsKey(tmpFragmentationName));
        }
        tmpService.startSingleFragmentation(tmpMolecules, 1, false);
        Assertions.assertEquals(tmpFragmentationName, tmpService.getCurrentFragmentationName());
    }
    //
    /**
     * Fragments the molecules twice and cleans up the results of the first fragmentation. The results of the second
     * (current) fragmentation must be kept, and the name of the first one must be given to the next fragmentation.
     *
     * @throws Exception if anything goes wrong
     */
    @Test
    void clearOlderFragmentationKeepsCurrentOneTest() throws Exception {
        FragmentationService tmpService = FragmentationCleanupTest.createServiceWithErtlFragmenter();
        List<MoleculeDataModel> tmpMolecules = FragmentationCleanupTest.createMolecules();
        tmpService.startSingleFragmentation(tmpMolecules, 1, false);
        String tmpFirstFragmentationName = tmpService.getCurrentFragmentationName();
        tmpService.startSingleFragmentation(tmpMolecules, 1, false);
        String tmpSecondFragmentationName = tmpService.getCurrentFragmentationName();
        Assertions.assertNotEquals(tmpFirstFragmentationName, tmpSecondFragmentationName);
        tmpService.clearFragmentationsNotDisplayedAnymore(Set.of(tmpFirstFragmentationName),
                Set.of(tmpSecondFragmentationName), tmpMolecules, new HashMap<>());
        Assertions.assertNotNull(tmpService.getFragments());
        Assertions.assertFalse(tmpService.getFragments().isEmpty());
        Assertions.assertEquals(tmpSecondFragmentationName, tmpService.getCurrentFragmentationName());
        for (MoleculeDataModel tmpMolecule : tmpMolecules) {
            Assertions.assertFalse(tmpMolecule.hasMoleculeUndergoneSpecificFragmentation(tmpFirstFragmentationName));
            Assertions.assertTrue(tmpMolecule.hasMoleculeUndergoneSpecificFragmentation(tmpSecondFragmentationName));
        }
        tmpService.startSingleFragmentation(tmpMolecules, 1, false);
        Assertions.assertEquals(tmpFirstFragmentationName, tmpService.getCurrentFragmentationName());
    }
    //
    /**
     * Closes the two result tabs of a fragmentation one after the other while another fragmentation stays open. The
     * results must be kept as long as one of the tabs is open and be removed everywhere, including the map of fragment
     * lists, when the last one is closed. The other fragmentation must not be affected.
     *
     * @throws Exception if anything goes wrong
     */
    @Test
    void clearOnlyWhenNoResultTabIsLeftTest() throws Exception {
        FragmentationService tmpService = FragmentationCleanupTest.createServiceWithErtlFragmenter();
        List<MoleculeDataModel> tmpMolecules = FragmentationCleanupTest.createMolecules();
        Map<String, List<FragmentDataModel>> tmpFragmentsMap = new HashMap<>();
        tmpService.startSingleFragmentation(tmpMolecules, 1, false);
        String tmpFirstFragmentationName = tmpService.getCurrentFragmentationName();
        tmpFragmentsMap.put(tmpFirstFragmentationName, List.copyOf(tmpService.getFragments().values()));
        tmpService.startSingleFragmentation(tmpMolecules, 1, false);
        String tmpSecondFragmentationName = tmpService.getCurrentFragmentationName();
        tmpFragmentsMap.put(tmpSecondFragmentationName, List.copyOf(tmpService.getFragments().values()));
        //first tab of the pair closed, the other one is still open
        tmpService.clearFragmentationsNotDisplayedAnymore(Set.of(tmpFirstFragmentationName),
                Set.of(tmpFirstFragmentationName, tmpSecondFragmentationName), tmpMolecules, tmpFragmentsMap);
        Assertions.assertEquals(Set.of(tmpFirstFragmentationName, tmpSecondFragmentationName), tmpFragmentsMap.keySet());
        for (MoleculeDataModel tmpMolecule : tmpMolecules) {
            Assertions.assertTrue(tmpMolecule.hasMoleculeUndergoneSpecificFragmentation(tmpFirstFragmentationName));
        }
        //second tab of the pair closed, too
        tmpService.clearFragmentationsNotDisplayedAnymore(Set.of(tmpFirstFragmentationName),
                Set.of(tmpSecondFragmentationName), tmpMolecules, tmpFragmentsMap);
        Assertions.assertEquals(Set.of(tmpSecondFragmentationName), tmpFragmentsMap.keySet());
        for (MoleculeDataModel tmpMolecule : tmpMolecules) {
            Assertions.assertFalse(tmpMolecule.hasMoleculeUndergoneSpecificFragmentation(tmpFirstFragmentationName));
            Assertions.assertTrue(tmpMolecule.hasMoleculeUndergoneSpecificFragmentation(tmpSecondFragmentationName));
        }
        Assertions.assertNotNull(tmpService.getFragments());
    }
    //
    /**
     * Creates a fragmentation service with the Ertl fragmenter selected.
     *
     * @return the created service
     */
    private static FragmentationService createServiceWithErtlFragmenter() {
        FragmentationService tmpService = new FragmentationService();
        for (IMoleculeFragmenter tmpFragmenter : tmpService.getFragmenters()) {
            if (tmpFragmenter.getFragmentationAlgorithmName().equals(ErtlFunctionalGroupsFinderFragmenter.ALGORITHM_NAME)) {
                tmpService.setSelectedFragmenter(tmpFragmenter.getFragmentationAlgorithmDisplayName());
                return tmpService;
            }
        }
        throw new IllegalStateException("the Ertl fragmenter is not registered");
    }
    //
    /**
     * Creates a few molecules that all yield fragments with the Ertl fragmenter.
     *
     * @return list of molecules
     * @throws Exception if a SMILES code cannot be parsed
     */
    private static List<MoleculeDataModel> createMolecules() throws Exception {
        List<MoleculeDataModel> tmpMolecules = new ArrayList<>(3);
        for (String tmpSmiles : List.of("O=C(O)CCC1CCCCC1", "OCCCC1CCC1", "CCOCCCC")) {
            tmpMolecules.add(new MoleculeDataModel(ChemUtil.parseSmilesToAtomContainer(tmpSmiles, false, false), false));
        }
        return tmpMolecules;
    }
}
