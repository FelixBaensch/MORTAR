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

package de.unijena.cheminf.mortar.model.fragmentation.algorithm;

import de.unijena.cheminf.mortar.gui.util.GuiUtil;
import de.unijena.cheminf.mortar.message.Message;
import de.unijena.cheminf.mortar.model.io.Importer;
import de.unijena.cheminf.mortar.model.util.BasicDefinitions;
import de.unijena.cheminf.mortar.model.util.CollectionUtil;
import de.unijena.cheminf.mortar.model.util.IDisplayEnum;
import de.unijena.cheminf.mortar.model.util.SimpleIDisplayEnumConstantProperty;

import javafx.beans.property.Property;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;

import org.openscience.cdk.fragment.ExhaustiveFragmenter;
import org.openscience.cdk.interfaces.IAtomContainer;
import org.openscience.cdk.smiles.SmiFlavor;
import org.openscience.cdk.smiles.SmilesGenerator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Wrapper class that makes the
 * <a href="https://cdk.github.io/cdk/latest/docs/api/org/openscience/cdk/fragment/ExhaustiveFragmenter.html">
 *    CDK exhaustive fragmentation
 * </a>
 * available in MORTAR. It enumerates all 2<sup>n</sup> - 1 non-empty combinations of the n splittable bonds of a
 * molecule, so its runtime is O(2<sup>n</sup>), i.e. it doubles with every additional splittable bond. Splittable
 * bonds are defined as non-ring, non-terminal single bonds. Non-terminal bonds are those connected to heavy atoms
 * that respectively have another bond to a heavy atom.
 *
 * <p>Example:</p>
 * <pre>
 *
 *    Non-terminal (splittable)
 *                   |
 *      terminal     |       [O]
 *  (not splittable) |      //
 *          |        |     //  &lt;-- double bond and terminal bond (not splittable)
 *          |        |    //
 *     [C]-----[C]-----[C]
 *                        \
 *                         \ &lt;-- terminal bond (not splittable)
 *                          \
 *                          [O-]
 *
 *
 * </pre>
 *
 * Use the splittable bonds limit to exclude large molecules from fragmentation. Molecules with more
 * than {@link CDKExhaustiveFragmenter#MAXIMUM_SPLITTABLE_BONDS} splittable bonds are always filtered, independent of the settings.
 *
 * <p><strong>Minimum fragment size and explicit hydrogen atoms:</strong> The CDK ExhaustiveFragmenter counts all atoms
 * of a fragment except pseudo atoms (e.g. R atoms added by the saturation), including explicit hydrogen atoms but not
 * implicit ones. Since MORTAR converts all explicit hydrogen atoms that can be represented as an implicit hydrogen
 * count to implicit ones at import, the minimum fragment size practically counts heavy atoms only. Only few explicit
 * hydrogen atoms are kept, e.g. isotope-labelled hydrogen atoms like deuterium, so that a fragment with fewer heavy
 * atoms than the minimum fragment size can be included in the results in these rare cases. The same applies to the
 * check whether the whole molecule is smaller than the minimum fragment size.</p>
 *
 * <p><strong>Preserve stereo setting and the global stereochemistry setting:</strong> The CDK ExhaustiveFragmenter
 * returns every distinct fragment of a molecule only once. If the preserve stereo setting is activated, fragments with
 * the same constitution but different stereo configurations count as distinct and are all returned; otherwise, they
 * carry no stereo information and are returned once. MORTAR then generates the unique SMILES codes of the returned
 * fragments according to the global setting for regarding stereochemistry, independently of this fragmenter's
 * setting. This has two consequences if the two settings differ:</p>
 * <ul>
 *     <li>If stereo information is preserved but the global stereochemistry setting is turned off, stereo variants of
 *     a fragment that were returned separately are merged into one fragment by MORTAR. Its frequency in the molecule
 *     then counts every merged stereo variant, while fragments with identical constitution and stereo configuration
 *     at different positions of the molecule are still only counted once.</li>
 *     <li>If stereo information is not preserved, the fragments have no stereo information, so the global
 *     stereochemistry setting has no effect on them.</li>
 * </ul>
 *
 * @author Tom Weiß
 * @version 1.0.0.0
 */
public class CDKExhaustiveFragmenter implements IMoleculeFragmenter {
    //<editor-fold desc="Enum SaturationDisplay">
    /**
     * Specifies whether generated fragments should be saturated (hydrogens added, or R-groups added)
     * or unsaturated.
     */
    public enum SaturationDisplay implements IDisplayEnum {
        /**
         * Fragments will be returned in their saturated form
         * (implicit hydrogen atoms added).
         */
        HYDROGEN_SATURATED_FRAGMENTS(
                ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS,
                Message.get("CDKExhaustiveFragmenter.SaturationSetting.Hydrogen.displayName"),
                Message.get("CDKExhaustiveFragmenter.SaturationSetting.Hydrogen.tooltip")
        ),
        /**
         * Fragments will be saturated with R atoms.
         */
        R_SATURATED_FRAGMENTS(
                ExhaustiveFragmenter.Saturation.R_SATURATED_FRAGMENTS,
                Message.get("CDKExhaustiveFragmenter.SaturationSetting.RGroup.displayName"),
                Message.get("CDKExhaustiveFragmenter.SaturationSetting.RGroup.tooltip")
        ),
        /**
         * Fragments will be returned in their unsaturated form
         * (no additional hydrogen atoms). The unsaturated atoms are the atoms
         * of the split bonds.
         */
        UNSATURATED_FRAGMENTS(
                ExhaustiveFragmenter.Saturation.UNSATURATED_FRAGMENTS,
                Message.get("CDKExhaustiveFragmenter.SaturationSetting.Unsaturated.displayName"),
                Message.get("CDKExhaustiveFragmenter.SaturationSetting.Unsaturated.tooltip")
        );
        /**
         * The actual value of the {@link org.openscience.cdk.fragment.ExhaustiveFragmenter.Saturation}.
         */
        private final ExhaustiveFragmenter.Saturation saturationValue;
        /**
         * Language-specific name for display in GUI.
         */
        private final String displayName;
        /**
         * Language-specific tooltip text for display in GUI.
         */
        private final String tooltip;
        /**
         * Constructor.
         *
         * @param aSaturationValue saturation setting of returned fragments
         * @param aDisplayName display name
         * @param aTooltip tooltip text
         */
        private SaturationDisplay(ExhaustiveFragmenter.Saturation aSaturationValue, String aDisplayName, String aTooltip) {
            this.saturationValue = aSaturationValue;
            this.displayName = aDisplayName;
            this.tooltip = aTooltip;
        }
        /**
         * Gets the wrapped {@link org.openscience.cdk.fragment.ExhaustiveFragmenter.Saturation} value.
         *
         * @return the wrapped {@link org.openscience.cdk.fragment.ExhaustiveFragmenter.Saturation} value.
         */
        public ExhaustiveFragmenter.Saturation getSaturationValue() {
            return this.saturationValue;
        }
        @Override
        public String getDisplayName() {
            return this.displayName;
        }
        @Override
        public String getTooltipText() {
            return this.tooltip;
        }
    }
    //</editor-fold>
    //
    //<editor-fold desc="Public static final constants">
    /**
     * The default activation state of the splittable bonds limit.
     */
    public static final boolean DEFAULT_ACTIVATE_SPLITTABLE_BONDS_LIMIT = true;
    /**
     * The default threshold at which molecules will be filtered out for the fragmentation.
     */
    public static final int DEFAULT_LIMIT_FOR_SPLITTABLE_BONDS = 15;
    /**
     * The default value for the minimum fragment size used for the fragmentation.
     */
    public static final int DEFAULT_MINIMUM_FRAGMENT_SIZE = 6;
    //
    /**
     * The default setting for saturation is {@link CDKExhaustiveFragmenter.SaturationDisplay#HYDROGEN_SATURATED_FRAGMENTS}.
     */
    public static final SaturationDisplay DEFAULT_SATURATION = SaturationDisplay.HYDROGEN_SATURATED_FRAGMENTS;
    //
    /**
     * Default maximum number of bonds that get split in one fragmentation, same as the default of the CDK
     * ExhaustiveFragmenter. Since molecules with more than {@link CDKExhaustiveFragmenter#MAXIMUM_SPLITTABLE_BONDS} splittable bonds are
     * always filtered, this default only restricts the fragmentation of molecules with 28 to 30 splittable bonds.
     */
    public static final int DEFAULT_INCLUSIVE_MAX_TREE_DEPTH = 27;
    /**
     * Do not copy stereochemistry information by default.
     */
    public static final boolean DEFAULT_PRESERVE_STEREO_INFO = false;
    /**
     * Molecules with more splittable bonds than this are always filtered to prevent overflows, even if the splittable
     * bonds limit setting is deactivated or set to a higher value.
     * The CDK ExhaustiveFragmenter iterates over the 2<sup>n</sup> - 1 bond
     * combinations with an int counter, which breaks for n &gt;= 31 splittable bonds: for n = 31 the loop never
     * terminates because the counter overflows, and for n &gt;= 32 the number of combinations itself overflows, so
     * no or incomplete results would be returned silently.
     * <p>
     * Note that this is only the limit for correct results. Molecules close to this limit are not feasible to
     * fragment in practice, because the CDK ExhaustiveFragmenter enumerates 2<sup>n</sup> - 1 combinations and sizes
     * its fragment map accordingly (about 2<sup>30</sup> entries for n = 30). The splittable bonds limit setting
     * should be used to restrict the fragmentation to molecules of reasonable size.
     */
    public static final int MAXIMUM_SPLITTABLE_BONDS = 30;
    /**
     * The highest allowed value for the inclusive maximum tree depth, i.e. the maximum number of bonds split in one
     * fragmentation. The number of bonds split at once cannot exceed the number of splittable bonds of a molecule,
     * which is at most {@link CDKExhaustiveFragmenter#MAXIMUM_SPLITTABLE_BONDS} for all molecules that are not filtered. Higher values would
     * therefore have no effect.
     */
    public static final int INCLUSIVE_MAX_TREE_DEPTH_LIMIT = CDKExhaustiveFragmenter.MAXIMUM_SPLITTABLE_BONDS;
    /**
     * The name of this fragmenter.
     */
    public static final String ALGORITHM_NAME = "Exhaustive Fragmenter";
    //</editor-fold>
    //
    //<editor-fold desc="Private static final constants">
    /**
     * Logger of this class.
     */
    private static final Logger LOGGER = Logger.getLogger(CDKExhaustiveFragmenter.class.getName());
    //</editor-fold>
    //
    //<editor-fold desc="Private final variables">
    /**
     * SMILES generator for the internal deduplication of fragments in the CDK ExhaustiveFragmenter if stereo
     * information is not preserved. It does not encode stereochemistry, which is considerably faster than the stereo
     * encoding generator, and the fragments carry no stereo information anyway. The flavours match
     * {@link de.unijena.cheminf.mortar.model.util.ChemUtil#createUniqueSmiles(IAtomContainer, boolean)} without stereo.
     * It is initialised here, so that it is available before the constructor creates the CDK fragmenter instance.
     */
    private final SmilesGenerator nonStereoSmilesGenerator = new SmilesGenerator(
            SmiFlavor.Unique | SmiFlavor.UseAromaticSymbols);
    /**
     * SMILES generator for the internal deduplication of fragments in the CDK ExhaustiveFragmenter if stereo
     * information is preserved. It encodes stereochemistry, so that fragments with the same constitution but
     * different stereo configurations are not collapsed into one. The flavours match
     * {@link de.unijena.cheminf.mortar.model.util.ChemUtil#createUniqueSmiles(IAtomContainer, boolean)} with stereo.
     * It is initialised here, so that it is available before the constructor creates the CDK fragmenter instance.
     */
    private final SmilesGenerator stereoSmilesGenerator = new SmilesGenerator(
            SmiFlavor.Unique | SmiFlavor.UseAromaticSymbols | SmiFlavor.Stereo);
    /**
     * The boolean setting that allows de/activate the splittable bonds limit.
     */
    private final SimpleBooleanProperty activateSplittableBondsLimitSetting;
    /**
     * The setting for the threshold of splittable bonds.
     * If a molecule has more splittable bonds than the value of this setting,
     * it will not be fragmented.
     */
    private final SimpleIntegerProperty inclusiveSplittableBondsLimitSetting;
    /**
     * The maximum tree depth which represents the maximum number of bonds that will be split in a fragmentation.
     */
    private final SimpleIntegerProperty inclusiveMaxTreeDepthSetting;
    /**
     * The saturation setting specifying the {@link org.openscience.cdk.fragment.ExhaustiveFragmenter.Saturation}
     */
    private final SimpleIDisplayEnumConstantProperty saturationSetting;
    /**
     * Whether to try to conserve the stereochemistry information of the molecules to split. If activated, stereo
     * variants of a fragment are distinguished in the fragment deduplication. See the class documentation for how
     * this setting interacts with the global setting for regarding stereochemistry.
     */
    private final SimpleBooleanProperty preserveStereoSetting;
    /**
     * The minimum size of the returned fragments. This size represents all atoms present, excluding implicit hydrogen
     * atoms and R atoms that might be added in fragmentation. Since MORTAR converts explicit hydrogen atoms to implicit
     * ones at import wherever possible, this practically means only the heavy atoms; in the rare case that explicit
     * hydrogen atoms are kept, e.g. isotope-labelled ones, they are counted as well (see class documentation).
     */
    private final SimpleIntegerProperty minimumFragmentSizeSetting;
    /**
     * All settings of this fragmenter, encapsulated in JavaFX properties for binding in GUI.
     */
    private final List<Property<?>> settings;
    /**
     * Map to store pairs of {@literal <setting name, tooltip text>}.
     */
    private final HashMap<String, String> settingNameTooltipTextMap;
    /**
     * Map to store pairs of {@literal <setting name, display name>}.
     */
    private final HashMap<String, String> settingNameDisplayNameMap;
    //</editor-fold>
    //
    //<editor-fold desc="Private variables">
    /**
     * Instance of ExhaustiveFragmenter class to fragment a molecule. It is replaced whenever the preserve stereo
     * setting changes, because its SMILES generator for the deduplication of fragments depends on that setting and
     * cannot be changed after construction.
     */
    private ExhaustiveFragmenter cdkEFInstance;
    //</editor-fold>
    //
    //<editor-fold desc="Constructor">
    /**
     * Constructor, all settings are initialized with their default values as declared in the respective public constants.
     */
    public CDKExhaustiveFragmenter() {
        int tmpNumberOfSettingsForTooltipMapSize = 6;
        int tmpInitialCapacityForSettingNameTooltipTextMap = CollectionUtil.calculateInitialHashCollectionCapacity(
                tmpNumberOfSettingsForTooltipMapSize,
                BasicDefinitions.DEFAULT_HASH_COLLECTION_LOAD_FACTOR);
        this.settingNameTooltipTextMap = new HashMap<>(tmpInitialCapacityForSettingNameTooltipTextMap,
                BasicDefinitions.DEFAULT_HASH_COLLECTION_LOAD_FACTOR);
        this.settingNameDisplayNameMap = new HashMap<>(tmpInitialCapacityForSettingNameTooltipTextMap,
                BasicDefinitions.DEFAULT_HASH_COLLECTION_LOAD_FACTOR);
        // Keep underlying CDK fragmenter in sync with this wrapper's declared defaults
        this.cdkEFInstance = this.createCdkFragmenterInstance(
                CDKExhaustiveFragmenter.DEFAULT_MINIMUM_FRAGMENT_SIZE,
                CDKExhaustiveFragmenter.DEFAULT_SATURATION.getSaturationValue(),
                CDKExhaustiveFragmenter.DEFAULT_INCLUSIVE_MAX_TREE_DEPTH,
                CDKExhaustiveFragmenter.DEFAULT_PRESERVE_STEREO_INFO);
        this.minimumFragmentSizeSetting = new SimpleIntegerProperty(this,
                "Minimum Size for the returned fragments",
                CDKExhaustiveFragmenter.DEFAULT_MINIMUM_FRAGMENT_SIZE) {
            @Override
            public void set(int newValue) {
                if (newValue > 0) {
                    CDKExhaustiveFragmenter.this.cdkEFInstance.setMinimumFragmentSize(newValue);
                    super.set(newValue);
                } else {
                    IllegalArgumentException tmpException = new IllegalArgumentException("The minimum fragment size must be positive");
                    CDKExhaustiveFragmenter.LOGGER.log(Level.WARNING, tmpException.toString(), tmpException);
                    GuiUtil.guiExceptionAlert(Message.get("Fragmenter.IllegalSettingValue.Title"),
                            Message.get("Fragmenter.IllegalSettingValue.Header"),
                            tmpException.toString(),
                            tmpException);
                    //re-throws the exception to properly reset the binding
                    throw tmpException;
                }
            }
        };

        this.activateSplittableBondsLimitSetting = new SimpleBooleanProperty(this,
                "Activate the splittable bonds limit",
                CDKExhaustiveFragmenter.DEFAULT_ACTIVATE_SPLITTABLE_BONDS_LIMIT);

        this.inclusiveSplittableBondsLimitSetting = new SimpleIntegerProperty(this,
                "Inclusive number of the filter threshold of splittable bonds",
                CDKExhaustiveFragmenter.DEFAULT_LIMIT_FOR_SPLITTABLE_BONDS) {
            @Override
            public void set(int newValue) {
                if (newValue > 0) {
                    super.set(newValue);
                } else {
                    IllegalArgumentException tmpException = new IllegalArgumentException("The threshold of splittable bonds must be positive");
                    CDKExhaustiveFragmenter.LOGGER.log(Level.WARNING, tmpException.toString(), tmpException);
                    GuiUtil.guiExceptionAlert(Message.get("Fragmenter.IllegalSettingValue.Title"),
                            Message.get("Fragmenter.IllegalSettingValue.Header"),
                            tmpException.toString(),
                            tmpException);
                    //re-throws the exception to properly reset the binding
                    throw tmpException;
                }
            }
        };

        this.inclusiveMaxTreeDepthSetting = new SimpleIntegerProperty(this,
                "Inclusive Maximum Tree Depth",
                CDKExhaustiveFragmenter.DEFAULT_INCLUSIVE_MAX_TREE_DEPTH) {
            @Override
            public void set(int newValue) {
                if (newValue > 0 && newValue <= CDKExhaustiveFragmenter.INCLUSIVE_MAX_TREE_DEPTH_LIMIT) {
                    CDKExhaustiveFragmenter.this.cdkEFInstance.setInclusiveMaxTreeDepth(newValue);
                    super.set(newValue);
                } else {
                    IllegalArgumentException tmpException = new IllegalArgumentException(
                            "The inclusive max tree depth must be positive and smaller than or equal to " + CDKExhaustiveFragmenter.INCLUSIVE_MAX_TREE_DEPTH_LIMIT
                    );
                    CDKExhaustiveFragmenter.LOGGER.log(Level.WARNING, tmpException.toString(), tmpException);
                    GuiUtil.guiExceptionAlert(Message.get("Fragmenter.IllegalSettingValue.Title"),
                            Message.get("Fragmenter.IllegalSettingValue.Header"),
                            tmpException.toString(),
                            tmpException);
                    throw tmpException;
                }
            }
        };

        this.saturationSetting = new SimpleIDisplayEnumConstantProperty(this,
                "Saturation Display Setting",
                CDKExhaustiveFragmenter.DEFAULT_SATURATION,
                CDKExhaustiveFragmenter.SaturationDisplay.class) {

            @Override
            public void set(IDisplayEnum newValue) throws NullPointerException, IllegalArgumentException {
                try {
                    CDKExhaustiveFragmenter.this.cdkEFInstance.setSaturationSetting(((SaturationDisplay) newValue).getSaturationValue());
                    super.set(newValue);
                } catch (NullPointerException | IllegalArgumentException anException) {
                    CDKExhaustiveFragmenter.LOGGER.log(Level.WARNING, anException.toString(), anException);
                    GuiUtil.guiExceptionAlert(Message.get("Fragmenter.IllegalSettingValue.Title"),
                            Message.get("Fragmenter.IllegalSettingValue.Header"),
                            anException.toString(),
                            anException);
                    throw anException;
                }
            }
        };

        this.preserveStereoSetting = new SimpleBooleanProperty(this,
                "Preserve Stereo Information",
                CDKExhaustiveFragmenter.DEFAULT_PRESERVE_STEREO_INFO) {
            @Override
            public void set(boolean newValue) {
                if (newValue != this.get()) {
                    //the SMILES generator of the CDK fragmenter cannot be exchanged, so a new instance is created with
                    // the current values of all other settings
                    CDKExhaustiveFragmenter.this.cdkEFInstance = CDKExhaustiveFragmenter.this.createCdkFragmenterInstance(
                            CDKExhaustiveFragmenter.this.minimumFragmentSizeSetting.get(),
                            ((SaturationDisplay) CDKExhaustiveFragmenter.this.saturationSetting.get()).getSaturationValue(),
                            CDKExhaustiveFragmenter.this.inclusiveMaxTreeDepthSetting.get(),
                            newValue);
                }
                super.set(newValue);
            }
        };

        this.settingNameTooltipTextMap.put(this.minimumFragmentSizeSetting.getName(),
                Message.get("CDKExhaustiveFragmenter.minFragmentSizeSetting.tooltip"));
        this.settingNameDisplayNameMap.put(this.minimumFragmentSizeSetting.getName(),
                Message.get("CDKExhaustiveFragmenter.minFragmentSizeSetting.displayName"));

        this.settingNameTooltipTextMap.put(this.activateSplittableBondsLimitSetting.getName(),
                Message.get("CDKExhaustiveFragmenter.activateSplittableBondsLimitSetting.tooltip"));
        this.settingNameDisplayNameMap.put(this.activateSplittableBondsLimitSetting.getName(),
                Message.get("CDKExhaustiveFragmenter.activateSplittableBondsLimitSetting.displayName"));

        this.settingNameTooltipTextMap.put(this.inclusiveMaxTreeDepthSetting.getName(),
                Message.get("CDKExhaustiveFragmenter.inclusiveMaxTreeDepthSetting.tooltip"));
        this.settingNameDisplayNameMap.put(this.inclusiveMaxTreeDepthSetting.getName(),
                Message.get("CDKExhaustiveFragmenter.inclusiveMaxTreeDepthSetting.displayName"));

        this.settingNameTooltipTextMap.put(this.inclusiveSplittableBondsLimitSetting.getName(),
                Message.get("CDKExhaustiveFragmenter.splittableBondsLimitSetting.tooltip"));
        this.settingNameDisplayNameMap.put(this.inclusiveSplittableBondsLimitSetting.getName(),
                Message.get("CDKExhaustiveFragmenter.splittableBondsLimitSetting.displayName"));

        this.settingNameTooltipTextMap.put(this.saturationSetting.getName(),
                Message.get("CDKExhaustiveFragmenter.saturationSetting.tooltip"));
        this.settingNameDisplayNameMap.put(this.saturationSetting.getName(),
                Message.get("CDKExhaustiveFragmenter.saturationSetting.displayName"));

        this.settingNameTooltipTextMap.put(this.preserveStereoSetting.getName(),
                Message.get("CDKExhaustiveFragmenter.preserveStereoSetting.tooltip"));
        this.settingNameDisplayNameMap.put(this.preserveStereoSetting.getName(),
                Message.get("CDKExhaustiveFragmenter.preserveStereoSetting.displayName"));

        this.settings = new ArrayList<>(tmpNumberOfSettingsForTooltipMapSize);
        this.settings.add(this.minimumFragmentSizeSetting);
        this.settings.add(this.activateSplittableBondsLimitSetting);
        this.settings.add(this.inclusiveSplittableBondsLimitSetting);
        this.settings.add(this.inclusiveMaxTreeDepthSetting);
        this.settings.add(this.saturationSetting);
        this.settings.add(this.preserveStereoSetting);
    }
    //</editor-fold>
    //
    //<editor-fold desc="Public properties get">

    public SimpleIntegerProperty inclusiveSplittableBondsLimitSettingProperty() {
        return this.inclusiveSplittableBondsLimitSetting;
    }

    /**
     * Returns the limit of splittable bonds for the filtering.
     *
     * @return the currently set limit. Molecules above this limit will be excluded from fragmentation.
     */
    public int getInclusiveLimitForSplittableBonds() {
        return this.inclusiveSplittableBondsLimitSetting.get();
    }

    /**
     * Indicates whether the splittable bonds limit should be enforced before fragmentation.
     *
     * @return true if splittable bonds limit should be regarded.
     */
    public boolean getActivateSplittableBondsLimitSetting() {
        return this.activateSplittableBondsLimitSetting.get();
    }

    public SimpleBooleanProperty activateSplittableBondsLimitSettingProperty() {
        return this.activateSplittableBondsLimitSetting;
    }

    public SimpleIntegerProperty minimumFragmentSizeSettingProperty() {
        return this.minimumFragmentSizeSetting;
    }

    /**
     * Returns the minimum fragment size currently set.
     *
     * @return the currently set minimum fragment size.
     */
    public int getMinimumFragmentSize() {
        return this.minimumFragmentSizeSetting.get();
    }

    /**
     * Indicates whether stereochemistry should be preserved when generating SMILES/fragments.
     *
     * @return true if stereochemistry preservation is enabled; false otherwise.
     */
    public boolean getPreserveStereoSetting() {
        return this.preserveStereoSetting.get();
    }

    public SimpleBooleanProperty preserveStereoSettingProperty() {
        return this.preserveStereoSetting;
    }

    /**
     * Gets the currently selected saturation display option.
     *
     * @return the selected {@link SaturationDisplay}.
     */
    public SaturationDisplay getSaturationSetting() {
        return (SaturationDisplay) this.saturationSetting.get();
    }

    public SimpleIDisplayEnumConstantProperty saturationSettingProperty() {
        return this.saturationSetting;
    }

    /**
     * Gets the inclusive maximum tree depth used by the exhaustive fragmenter. This value is inclusive:
     * a value of N means the fragmenter will include nodes at depth N.
     *
     * @return the inclusive maximum tree depth.
     */
    public int getInclusiveMaxTreeDepthSetting() {
        return this.inclusiveMaxTreeDepthSetting.get();
    }

    public SimpleIntegerProperty inclusiveMaxTreeDepthSettingProperty() {
        return this.inclusiveMaxTreeDepthSetting;
    }
    //</editor-fold>
    //
    //<editor-fold desc="Public properties set">
    /**
     * Sets the minimum fragment size.
     *
     * @param aMinimumFragmentSize the new minimum fragment size.
     * @throws IllegalArgumentException if the fragment size is negative or zero.
     */
    public void setMinimumFragmentSize(int aMinimumFragmentSize) {
        if (aMinimumFragmentSize > 0) {
            this.minimumFragmentSizeSetting.set(aMinimumFragmentSize);
        } else {
            throw new IllegalArgumentException("Minimum fragment size must be positive");
        }
    }

    /**
     * Activate or deactivate the splittable bonds limit.
     *
     * @param anActivation true if the setting should be activated, false otherwise.
     */
    public void setActivateSplittableBondsLimitSetting(boolean anActivation) {
        this.activateSplittableBondsLimitSetting.set(anActivation);
    }

    /**
     * Sets the threshold for filtering. Molecules with more than the specified number here
     * will not be fragmented.
     *
     * @param aLimitForSplittableBonds the maximum number of splittable bonds to still be fragmented.
     * @throws IllegalArgumentException if the value is less than or equal to zero.
     */
    public void setLimitForSplittableBonds(int aLimitForSplittableBonds) {
        if (aLimitForSplittableBonds > 0) {
            this.inclusiveSplittableBondsLimitSetting.set(aLimitForSplittableBonds);
        } else {
            throw new IllegalArgumentException(
                    "Threshold for splittable bonds must be positive");
        }
    }

    /**
     * Enable or disable stereochemistry preservation when generating SMILES/fragments.
     *
     * @param aDoPreserveStereo true to preserve stereochemistry; false to ignore it.
     */
    public void setPreserveStereoSetting(boolean aDoPreserveStereo) {
        this.preserveStereoSetting.set(aDoPreserveStereo);
    }

    /**
     * Set the saturation display option using the according {@link SaturationDisplay} enum value.
     *
     * @param aSaturation the {@link SaturationDisplay} wrapper which holds the {@link ExhaustiveFragmenter.Saturation}
     *                    as well as the display name.
     * @throws NullPointerException if saturation is null.
     */
    public void setSaturationSetting(SaturationDisplay aSaturation) {
        Objects.requireNonNull(aSaturation, "saturation must not be null");
        this.saturationSetting.set(aSaturation);
    }

    /**
     * Set the inclusive maximum tree depth for the exhaustive fragmenter.
     * The value is inclusive: a value of N means nodes at depth N are included.
     *
     * @param aDepth the new inclusive maximum tree depth; must be positive and smaller or equal to {@link CDKExhaustiveFragmenter#INCLUSIVE_MAX_TREE_DEPTH_LIMIT}.
     * @throws IllegalArgumentException if depth is zero, negative, or bigger than {@link CDKExhaustiveFragmenter#INCLUSIVE_MAX_TREE_DEPTH_LIMIT}.
     */
    public void setInclusiveMaxTreeDepthSetting(int aDepth) {
        if (aDepth > 0 && aDepth <= CDKExhaustiveFragmenter.INCLUSIVE_MAX_TREE_DEPTH_LIMIT) {
            this.inclusiveMaxTreeDepthSetting.set(aDepth);
        } else {
            throw new IllegalArgumentException(
                    "inclusiveMaxTreeDepth must be > 0 and <= " + CDKExhaustiveFragmenter.INCLUSIVE_MAX_TREE_DEPTH_LIMIT);
        }
    }
    //</editor-fold>
    //
    //<editor-fold desc="IMoleculeFragmenter methods">

    @Override
    public List<Property<?>> settingsProperties() {
        return this.settings;
    }

    @Override
    public Map<String, String> getSettingNameToTooltipTextMap() {
        return this.settingNameTooltipTextMap;
    }

    @Override
    public Map<String, String> getSettingNameToDisplayNameMap() {
        return this.settingNameDisplayNameMap;
    }

    @Override
    public String getFragmentationAlgorithmName() {
        return CDKExhaustiveFragmenter.ALGORITHM_NAME;
    }

    @Override
    public String getFragmentationAlgorithmDisplayName() {
        return Message.get("CDKExhaustiveFragmenter.displayName");
    }
    //
    @Override
    public IMoleculeFragmenter copy() {
        CDKExhaustiveFragmenter tmpCopy = new CDKExhaustiveFragmenter();
        tmpCopy.minimumFragmentSizeSetting.set(this.minimumFragmentSizeSetting.get());
        tmpCopy.activateSplittableBondsLimitSetting.set(this.activateSplittableBondsLimitSetting.get());
        tmpCopy.inclusiveSplittableBondsLimitSetting.set(this.inclusiveSplittableBondsLimitSetting.get());
        tmpCopy.inclusiveMaxTreeDepthSetting.set(this.inclusiveMaxTreeDepthSetting.get());
        tmpCopy.saturationSetting.set(this.saturationSetting.get());
        tmpCopy.preserveStereoSetting.set(this.preserveStereoSetting.get());
        return tmpCopy;
    }

    @Override
    public void restoreDefaultSettings() {
        this.minimumFragmentSizeSetting.set(CDKExhaustiveFragmenter.DEFAULT_MINIMUM_FRAGMENT_SIZE);
        this.activateSplittableBondsLimitSetting.set(CDKExhaustiveFragmenter.DEFAULT_ACTIVATE_SPLITTABLE_BONDS_LIMIT);
        this.inclusiveSplittableBondsLimitSetting.set(CDKExhaustiveFragmenter.DEFAULT_LIMIT_FOR_SPLITTABLE_BONDS);
        this.inclusiveMaxTreeDepthSetting.set(CDKExhaustiveFragmenter.DEFAULT_INCLUSIVE_MAX_TREE_DEPTH);
        this.saturationSetting.set(CDKExhaustiveFragmenter.DEFAULT_SATURATION);
        this.preserveStereoSetting.set(CDKExhaustiveFragmenter.DEFAULT_PRESERVE_STEREO_INFO);
    }

    @Override
    public List<IAtomContainer> fragmentMolecule(IAtomContainer aMolecule) throws NullPointerException, IllegalArgumentException, CloneNotSupportedException {
        //<editor-fold desc="Parameter tests">
        Objects.requireNonNull(aMolecule, "Given molecule is null.");
        boolean tmpCanBeFragmented = this.canBeFragmented(aMolecule);
        if (!tmpCanBeFragmented) {
            throw new IllegalArgumentException("Given molecule cannot be fragmented but should be filtered or preprocessed first.");
        }
        //</editor-fold>
        IAtomContainer tmpMoleculeClone = aMolecule.clone();
        try {
            this.cdkEFInstance.generateFragments(tmpMoleculeClone);
        } catch (Exception anException) {
            throw new IllegalArgumentException("An error occurred during fragmentation of molecule "
                    + aMolecule.getProperty(Importer.MOLECULE_NAME_PROPERTY_KEY), anException);
        }
        return List.of(this.cdkEFInstance.getFragmentsAsContainers());
    }

    /**
     * {@inheritDoc}
     *
     * Molecules with more than {@link CDKExhaustiveFragmenter#MAXIMUM_SPLITTABLE_BONDS} splittable bonds are always filtered out, independent
     * of the settings. Otherwise, checks if {@link CDKExhaustiveFragmenter#activateSplittableBondsLimitSetting} is true to determine if
     * molecules should be filtered based on the {@link CDKExhaustiveFragmenter#inclusiveSplittableBondsLimitSetting} so that molecules with
     * more splittable bonds will be filtered out.
     *
     * @param aMolecule the molecule to check.
     * @return true if the molecule should be filtered out, false otherwise.
     */
    @Override
    public boolean shouldBeFiltered(IAtomContainer aMolecule) {
        if (Objects.isNull(aMolecule) || aMolecule.isEmpty()) {
            return true;
        }
        int tmpNumberOfSplittableBonds = ExhaustiveFragmenter.getSplittableBonds(aMolecule).length;
        if (tmpNumberOfSplittableBonds > CDKExhaustiveFragmenter.MAXIMUM_SPLITTABLE_BONDS) {
            return true;
        }
        return this.activateSplittableBondsLimitSetting.get()
                && tmpNumberOfSplittableBonds > this.inclusiveSplittableBondsLimitSetting.get();
    }

    @Override
    public boolean shouldBePreprocessed(IAtomContainer aMolecule) throws NullPointerException {
        Objects.requireNonNull(aMolecule, "Given molecule is null.");
        return false;
    }

    @Override
    public boolean canBeFragmented(IAtomContainer aMolecule) throws NullPointerException {
        Objects.requireNonNull(aMolecule, "Given molecule is null.");
        boolean tmpShouldBeFiltered = this.shouldBeFiltered(aMolecule);
        boolean tmpShouldBePreprocessed = this.shouldBePreprocessed(aMolecule);
        return !(tmpShouldBeFiltered || tmpShouldBePreprocessed);
    }

    @Override
    public IAtomContainer applyPreprocessing(IAtomContainer aMolecule) throws NullPointerException, IllegalArgumentException, CloneNotSupportedException {
        Objects.requireNonNull(aMolecule, "Given molecule is null.");
        boolean tmpShouldBeFiltered = this.shouldBeFiltered(aMolecule);
        if (tmpShouldBeFiltered) {
            throw new IllegalArgumentException("The given molecule cannot be preprocessed but should be filtered.");
        }
        return aMolecule.clone();
    }
    //</editor-fold>
    //
    //<editor-fold desc="Private methods">
    /**
     * Creates a CDK ExhaustiveFragmenter instance with the given settings. Its SMILES generator for the internal
     * deduplication of fragments only encodes stereochemistry if stereo information is preserved, because encoding
     * stereochemistry slows down the fragmentation considerably and the fragments carry no stereo information
     * otherwise.
     *
     * @param aMinimumFragmentSize minimum fragment size
     * @param aSaturation saturation of the returned fragments
     * @param anInclusiveMaxTreeDepth inclusive maximum tree depth
     * @param isStereoPreserved whether stereo information should be preserved in the fragments
     * @return a new CDK ExhaustiveFragmenter instance
     */
    private ExhaustiveFragmenter createCdkFragmenterInstance(int aMinimumFragmentSize,
                                                             ExhaustiveFragmenter.Saturation aSaturation,
                                                             int anInclusiveMaxTreeDepth,
                                                             boolean isStereoPreserved) {
        return new ExhaustiveFragmenter(
                isStereoPreserved ? this.stereoSmilesGenerator : this.nonStereoSmilesGenerator,
                aMinimumFragmentSize,
                aSaturation,
                anInclusiveMaxTreeDepth,
                isStereoPreserved);
    }
    //</editor-fold>
}
