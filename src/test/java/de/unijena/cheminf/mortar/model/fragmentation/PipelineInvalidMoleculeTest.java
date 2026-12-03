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
import de.unijena.cheminf.mortar.model.fragmentation.algorithm.ScaffoldGeneratorFragmenter;
import de.unijena.cheminf.mortar.model.util.ChemUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

/**
 * Test class for pipeline fragmentation via {@link FragmentationService#startPipelineFragmentation} of input that
 * contains a molecule whose atom container cannot be created.
 *
 * @author Jonas Schaub
 */
class PipelineInvalidMoleculeTest {
    /**
     * Constructor that sets the default locale to British English, which is needed because the fragmenters load their
     * settings tooltips from the message bundle.
     */
    public PipelineInvalidMoleculeTest() {
        Locale.setDefault(Locale.of("en", "GB"));
    }
    //
    /**
     * Runs an Ertl-then-Scaffold pipeline over two valid molecules and one molecule whose atom container cannot be
     * created. The pipeline must not throw a NullPointerException when it processes the results of the invalid
     * molecule; instead, the invalid molecule ends up with empty results and the valid molecules with non-null
     * results.
     *
     * @throws Exception if anything goes wrong
     */
    @Test
    void pipelineWithInvalidMoleculeDoesNotCrashTest() throws Exception {
        FragmentationService tmpService = new FragmentationService();
        tmpService.setPipelineFragmenter(new IMoleculeFragmenter[] {
                new ErtlFunctionalGroupsFinderFragmenter(),
                new ScaffoldGeneratorFragmenter()
        });
        tmpService.setPipeliningFragmentationName("InvalidMoleculePipeline");
        List<MoleculeDataModel> tmpMolecules = new ArrayList<>(3);
        //non-aromatic input, the Scaffold Generator fails on un-kekulized aromatic input
        for (String tmpSmiles : List.of("O=C(O)CCC1CCCCC1", "OCCCC1CCC1")) {
            tmpMolecules.add(new MoleculeDataModel(ChemUtil.parseSmilesToAtomContainer(tmpSmiles, false, false), false));
        }
        //unclosed ring bond, the atom container cannot be created from this SMILES code
        MoleculeDataModel tmpInvalidMolecule = new MoleculeDataModel("C1CC", "invalid", new HashMap<>());
        tmpMolecules.add(tmpInvalidMolecule);
        Assertions.assertDoesNotThrow(() -> tmpService.startPipelineFragmentation(tmpMolecules, 1, false, false));
        String tmpFragmentationName = tmpService.getCurrentFragmentationName();
        for (MoleculeDataModel tmpMolecule : tmpMolecules) {
            Assertions.assertTrue(tmpMolecule.hasMoleculeUndergoneSpecificFragmentation(tmpFragmentationName),
                    tmpMolecule.getUniqueSmiles());
            Assertions.assertNotNull(tmpMolecule.getFragmentFrequencyOfSpecificFragmentation(tmpFragmentationName),
                    tmpMolecule.getUniqueSmiles());
        }
        Assertions.assertTrue(tmpInvalidMolecule.getFragmentsOfSpecificFragmentation(tmpFragmentationName).isEmpty());
    }
}
