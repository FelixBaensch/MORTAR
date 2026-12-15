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
import de.unijena.cheminf.mortar.model.util.ChemUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.openscience.cdk.interfaces.IAtom;
import org.openscience.cdk.interfaces.IAtomContainer;
import org.openscience.cdk.interfaces.IElement;
import org.openscience.cdk.silent.SilentChemObjectBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * Test class for the result counters of {@link FragmentationTask} and their check in {@link FragmentationService}.
 *
 * @author Jonas Schaub
 */
class FragmentationTaskMoleculeCountersTest {
    /**
     * Constructor that sets the default locale to British English, which is needed because the fragmenters load their
     * settings tooltips from the message bundle.
     */
    public FragmentationTaskMoleculeCountersTest() {
        Locale.setDefault(Locale.of("en", "GB"));
    }
    //
    /**
     * Fragments one molecule for each of the outcomes "produced fragments", "produced no fragments", "filtered", and
     * "failed to create an atom container" and checks that each molecule is counted exactly once, i.e. that the
     * molecule counters sum up to the number of molecules, and that every molecule received results for the
     * fragmentation.
     *
     * @throws Exception if anything goes wrong
     */
    @Test
    void moleculeCountersSumUpToNumberOfMoleculesTest() throws Exception {
        ErtlFunctionalGroupsFinderFragmenter tmpFragmenter = new ErtlFunctionalGroupsFinderFragmenter();
        tmpFragmenter.setReturnedFragmentsSetting(
                ErtlFunctionalGroupsFinderFragmenter.EFGFFragmenterReturnedFragmentsOption.ONLY_FUNCTIONAL_GROUPS);
        tmpFragmenter.setFilterSingleAtomsSetting(true);
        tmpFragmenter.setApplyInputRestrictionsSetting(false);
        List<MoleculeDataModel> tmpMolecules = List.of(
                //two hydroxy groups, produces fragments
                new MoleculeDataModel(ChemUtil.parseSmilesToAtomContainer("OCCO", false, false), false),
                //no functional groups, produces no fragments
                new MoleculeDataModel(ChemUtil.parseSmilesToAtomContainer("CCCC", false, false), false),
                //single atom, filtered
                new MoleculeDataModel(ChemUtil.parseSmilesToAtomContainer("C", false, false), false),
                //unclosed ring bond, the atom container cannot be created from this SMILES code
                new MoleculeDataModel("C1CC", "invalid", new HashMap<>())
        );
        String tmpFragmentationName = "CounterTest";
        FragmentationTask tmpTask = new FragmentationTask(tmpMolecules, tmpFragmenter,
                new ConcurrentHashMap<String, FragmentDataModel>(), tmpFragmentationName, false);
        FragmentationTaskResult tmpResult = tmpTask.call();
        Assertions.assertNotNull(tmpResult);
        Assertions.assertEquals(1, tmpResult.moleculeProducedFragmentsCount());
        Assertions.assertEquals(1, tmpResult.moleculeProducedNoFragmentsCount());
        Assertions.assertEquals(1, tmpResult.filteredMoleculesCount());
        Assertions.assertEquals(1, tmpResult.moleculeFailedGetAtomContainerCount());
        Assertions.assertEquals(0, tmpResult.exceptionsCount());
        Assertions.assertEquals(0, tmpResult.unexpectedExceptionsCount());
        Assertions.assertEquals(0, tmpResult.fragmentFailedSmilesGenerationCount());
        int tmpCountedMolecules = tmpResult.moleculeProducedFragmentsCount()
                + tmpResult.moleculeProducedNoFragmentsCount()
                + tmpResult.filteredMoleculesCount()
                + tmpResult.moleculeFailedGetAtomContainerCount()
                + tmpResult.exceptionsCount()
                + tmpResult.unexpectedExceptionsCount();
        Assertions.assertEquals(tmpMolecules.size(), tmpCountedMolecules);
        for (MoleculeDataModel tmpMolecule : tmpMolecules) {
            Assertions.assertTrue(tmpMolecule.hasMoleculeUndergoneSpecificFragmentation(tmpFragmentationName),
                    tmpMolecule.getUniqueSmiles());
            Assertions.assertNotNull(tmpMolecule.getFragmentFrequencyOfSpecificFragmentation(tmpFragmentationName),
                    tmpMolecule.getUniqueSmiles());
        }
        Assertions.assertFalse(tmpMolecules.getFirst().getFragmentsOfSpecificFragmentation(tmpFragmentationName).isEmpty());
    }
    //
    /**
     * Fragments a molecule with a fragmenter that returns only fragments for which no SMILES code can be generated
     * (a carbon atom with an unset implicit hydrogen count) and checks that the molecule is counted as having produced
     * no fragments, not as having produced fragments, and that it received empty results.
     *
     * @throws Exception if anything goes wrong
     */
    @Test
    void allFragmentsFailSmilesGenerationCountsAsProducedNoFragmentsTest() throws Exception {
        IAtomContainer tmpBrokenFragment = SilentChemObjectBuilder.getInstance().newAtomContainer();
        IAtom tmpAtom = SilentChemObjectBuilder.getInstance().newAtom();
        tmpAtom.setAtomicNumber(IElement.C);
        tmpAtom.setSymbol("C");
        tmpAtom.setImplicitHydrogenCount(null);
        tmpBrokenFragment.addAtom(tmpAtom);
        Assertions.assertNull(ChemUtil.createUniqueSmiles(tmpBrokenFragment, false));
        ErtlFunctionalGroupsFinderFragmenter tmpFragmenter = new ErtlFunctionalGroupsFinderFragmenter() {
            @Override
            public List<IAtomContainer> fragmentMolecule(IAtomContainer aMolecule) {
                return List.of(tmpBrokenFragment, tmpBrokenFragment);
            }
        };
        tmpFragmenter.setApplyInputRestrictionsSetting(false);
        MoleculeDataModel tmpMolecule = new MoleculeDataModel(ChemUtil.parseSmilesToAtomContainer("OCCO", false, false), false);
        String tmpFragmentationName = "SmilesFailureTest";
        FragmentationTask tmpTask = new FragmentationTask(List.of(tmpMolecule), tmpFragmenter,
                new ConcurrentHashMap<String, FragmentDataModel>(), tmpFragmentationName, false);
        FragmentationTaskResult tmpResult = tmpTask.call();
        Assertions.assertNotNull(tmpResult);
        Assertions.assertEquals(1, tmpResult.moleculeProducedNoFragmentsCount());
        Assertions.assertEquals(0, tmpResult.moleculeProducedFragmentsCount());
        Assertions.assertEquals(2, tmpResult.fragmentFailedSmilesGenerationCount());
        Assertions.assertEquals(0, tmpResult.unexpectedExceptionsCount());
        Assertions.assertTrue(tmpMolecule.hasMoleculeUndergoneSpecificFragmentation(tmpFragmentationName));
        Assertions.assertTrue(tmpMolecule.getFragmentsOfSpecificFragmentation(tmpFragmentationName).isEmpty());
        Assertions.assertTrue(tmpMolecule.getFragmentFrequencyOfSpecificFragmentation(tmpFragmentationName).isEmpty());
    }
    //
    /**
     * Checks that the molecule counter check of {@link FragmentationService} logs fewer counted molecules than
     * submitted ones as a warning, more counted molecules as severe, and nothing if the numbers match.
     */
    @Test
    void checkMoleculeCountersLogsDiscrepanciesTest() {
        Logger tmpLogger = Logger.getLogger(FragmentationService.class.getName());
        List<LogRecord> tmpRecords = new ArrayList<>(3);
        Handler tmpHandler = new Handler() {
            @Override
            public void publish(LogRecord aRecord) {
                tmpRecords.add(aRecord);
            }
            @Override
            public void flush() {
                //nothing to flush
            }
            @Override
            public void close() {
                //nothing to close
            }
        };
        tmpLogger.addHandler(tmpHandler);
        try {
            Assertions.assertEquals(0, FragmentationService.checkMoleculeCounters(4, 4));
            Assertions.assertTrue(tmpRecords.isEmpty());
            Assertions.assertEquals(1, FragmentationService.checkMoleculeCounters(4, 3));
            Assertions.assertEquals(1, tmpRecords.size());
            Assertions.assertEquals(Level.WARNING, tmpRecords.getLast().getLevel());
            Assertions.assertEquals(-2, FragmentationService.checkMoleculeCounters(4, 6));
            Assertions.assertEquals(2, tmpRecords.size());
            Assertions.assertEquals(Level.SEVERE, tmpRecords.getLast().getLevel());
        } finally {
            tmpLogger.removeHandler(tmpHandler);
        }
    }
}
