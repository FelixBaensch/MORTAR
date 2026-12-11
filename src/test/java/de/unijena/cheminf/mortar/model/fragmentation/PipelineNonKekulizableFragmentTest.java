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

import de.unijena.cheminf.mortar.model.data.MoleculeDataModel;
import de.unijena.cheminf.mortar.model.fragmentation.algorithm.ErtlFunctionalGroupsFinderFragmenter;
import de.unijena.cheminf.mortar.model.fragmentation.algorithm.IMoleculeFragmenter;
import de.unijena.cheminf.mortar.model.fragmentation.algorithm.SugarRemovalUtilityFragmenter;
import de.unijena.cheminf.mortar.model.util.ChemUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Test class for pipeline fragmentation via {@link FragmentationService#startPipelineFragmentation} with
 * stereochemistry of fragments that have no Kekulé structure once a following step re-creates them from their SMILES.
 *
 * @author Manuel Schauer
 */
class PipelineNonKekulizableFragmentTest {
    /**
     * Constructor that sets the default locale to british english, which is needed because the fragmenters load their
     * settings tooltips from the message bundle.
     */
    public PipelineNonKekulizableFragmentTest() {
        Locale.setDefault(Locale.of("en", "GB"));
    }
    //
    /**
     * Runs the pipeline Ertl algorithm -> Sugar Removal Utility on C1CC[C@H]2Cc3cnccc3C[C@@H]2C1 with stereochemistry
     * regarded (issue #281). The Ertl algorithm leaves the remnant ccc1C[C@@H]2CCCC[C@H]2Cc1c, an opened aromatic ring
     * with an odd number of aromatic atoms, which the second step re-creates from its SMILES without a Kekulé
     * structure. The remnant must not be dropped, and its unique SMILES must be the same as the one the Ertl algorithm
     * alone creates from the fragment with bond orders.
     *
     * @throws Exception if anything goes wrong
     */
    @Test
    void nonKekulizableRemnantKeepsStereoInPipelineTest() throws Exception {
        String tmpInputSmiles = "C1CC[C@H]2Cc3cnccc3C[C@@H]2C1";
        FragmentationService tmpErtlService = new FragmentationService();
        tmpErtlService.setPipelineFragmenter(new IMoleculeFragmenter[] {
                PipelineNonKekulizableFragmentTest.fragmenterCopy(tmpErtlService, ErtlFunctionalGroupsFinderFragmenter.ALGORITHM_NAME)
        });
        tmpErtlService.startPipelineFragmentation(PipelineNonKekulizableFragmentTest.molecules(tmpInputSmiles), 1, true, false);
        Set<String> tmpErtlFragments = tmpErtlService.getFragments().keySet();
        Assertions.assertEquals(Set.of("*n(*)*", "ccc1C[C@@H]2CCCC[C@H]2Cc1c"), tmpErtlFragments);
        FragmentationService tmpPipelineService = new FragmentationService();
        tmpPipelineService.setPipelineFragmenter(new IMoleculeFragmenter[] {
                PipelineNonKekulizableFragmentTest.fragmenterCopy(tmpPipelineService, ErtlFunctionalGroupsFinderFragmenter.ALGORITHM_NAME),
                PipelineNonKekulizableFragmentTest.fragmenterCopy(tmpPipelineService, SugarRemovalUtilityFragmenter.ALGORITHM_NAME)
        });
        tmpPipelineService.startPipelineFragmentation(PipelineNonKekulizableFragmentTest.molecules(tmpInputSmiles), 1, true, false);
        //the Sugar Removal Utility returns both fragments unchanged
        Assertions.assertEquals(tmpErtlFragments, tmpPipelineService.getFragments().keySet());
    }
    //
    /**
     * Returns a list with the data model of the given molecule as the import creates it, i.e. only from its unique
     * SMILES with stereochemistry, without retaining the atom container.
     *
     * @param aSmiles SMILES of the molecule
     * @return list with the data model of the molecule
     * @throws Exception if the SMILES cannot be parsed
     */
    private static List<MoleculeDataModel> molecules(String aSmiles) throws Exception {
        String tmpUniqueSmiles = ChemUtil.createUniqueSmiles(ChemUtil.parseSmilesToAtomContainer(aSmiles, true, true), true);
        return List.of(new MoleculeDataModel(tmpUniqueSmiles, "issue281", new HashMap<>()));
    }
    //
    /**
     * Returns a fresh copy of the registered fragmenter carrying the given algorithm name.
     *
     * @param aService the service whose registered fragmenters are searched
     * @param anAlgorithmName the algorithm name to look up
     * @return an independent copy of that fragmenter
     */
    private static IMoleculeFragmenter fragmenterCopy(FragmentationService aService, String anAlgorithmName) {
        for (IMoleculeFragmenter tmpFragmenter : aService.getFragmenters()) {
            if (tmpFragmenter.getFragmentationAlgorithmName().equals(anAlgorithmName)) {
                return tmpFragmenter.copy();
            }
        }
        throw new IllegalStateException("no fragmenter is registered under the algorithm name " + anAlgorithmName);
    }
}
