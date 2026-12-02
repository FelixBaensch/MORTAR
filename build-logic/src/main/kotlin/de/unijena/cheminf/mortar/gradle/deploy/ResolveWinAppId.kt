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
package de.unijena.cheminf.mortar.gradle.deploy

import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask

import java.io.File
import java.util.UUID

/**
 * Gradle task that looks up the Windows installer's AppId for [appVersion] in [appIdsYamlFile], adds a new random
 * AppId for a version that is not listed yet, and writes the AppId to [appIdFile].
 *
 * The AppId is what Windows uses to recognise an installed version for upgrades and uninstalls, so `localWinDeploy`
 * takes [appIdFile] as an input: if the AppId of the version changes in [appIdsYamlFile], the installer is built again.
 * The YAML file is read and possibly extended by this task, so it cannot be declared as an input or output; the task
 * is therefore untracked and runs every time, which only means reading a small file. Gradle compares the content of
 * [appIdFile], so `localWinDeploy` stays up to date as long as the AppId does not change.
 *
 * @author Martin Urban
 * @author Jonas Schaub
 */
@UntrackedTask(because = "The YAML file with the AppIds is read and extended by this task, so it is neither an input nor an output")
abstract class ResolveWinAppId : DefaultTask() {
    //<editor-fold desc="properties">
    /**
     * The application version to look up the AppId for.
     */
    @get:Input
    abstract val appVersion: Property<String>

    /**
     * The YAML file that maps application versions to installer AppIds; created if it does not exist.
     */
    @get:Internal
    abstract val appIdsYamlFile: RegularFileProperty

    /**
     * File that the AppId of [appVersion] is written to, without a line break.
     */
    @get:OutputFile
    abstract val appIdFile: RegularFileProperty
    //</editor-fold>
    //
    //<editor-fold desc="public methods">
    /**
     * Looks up or creates the AppId for [appVersion] and writes it to [appIdFile].
     */
    @TaskAction
    fun resolve() {
        appIdFile.get().asFile.writeText(getOrCreateAppIdForVersion(appVersion.get()))
    }
    //</editor-fold>
    //
    //<editor-fold desc="private methods">
    /**
     * Ensures the existence of the `app-ids.yml` file used for holding application version IDs.
     *
     * If the file does not exist, it:
     * 1. Creates the necessary directory structure.
     * 2. Initializes the file with a default comment indicating that it is auto-generated.
     *
     * @return the `app-ids.yml` file
     */
    private fun getAppIdsYamlFile(): File {
        val tmpFile = appIdsYamlFile.get().asFile
        if (!tmpFile.exists()) {
            tmpFile.parentFile?.mkdirs()
            tmpFile.writeText("# App IDs by version (auto-generated)" + System.lineSeparator())
        }
        return tmpFile
    }

    /**
     * Loads application IDs from the specified file.
     *
     * This method reads each line of the `app-ids.yaml` file, ignoring empty lines and lines starting with '#'.
     * Each valid line should contain a key (version number) and value (app id) separated by a colon (':').
     * Leading and trailing whitespace around keys and values are trimmed, and values enclosed in quotes are also unquoted.
     * The resulting key-value pairs are stored in a map.
     *
     * @param aFile the file from which application IDs are loaded. If the file does not exist, an empty map is returned.
     * @return a mutable map containing the application IDs as key-value pairs
     */
    private fun loadAppIds(aFile: File): MutableMap<String, String> {
        val tmpIds = mutableMapOf<String, String>()
        if (!aFile.exists()) {
            return tmpIds
        }
        aFile.forEachLine { tmpLine ->
            val trimmed = tmpLine.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) return@forEachLine
            val tmpIdx = trimmed.indexOf(':')
            if (tmpIdx > 0) {
                val tmpKey = trimmed.substring(0, tmpIdx).trim()
                val tmpValue = trimmed.substring(tmpIdx + 1).trim().trim('"')
                if (tmpKey.isNotEmpty() && tmpValue.isNotEmpty()) tmpIds.set(tmpKey, tmpValue)
            }
        }
        return tmpIds
    }

    /**
     * Retrieves or creates a unique application ID for a given version.
     *
     * If an application ID corresponding to the specified version exists in the `app-ids.yml` file,
     * it is retrieved. If no such ID is found, a new one is generated using `UUID.randomUUID()`,
     * stored in the `app-ids.yml` file, and then returned.
     *
     * @param aVersion the application version for which an ID is required
     * @return the application ID associated with the specified version
     */
    private fun getOrCreateAppIdForVersion(aVersion: String): String {
        val tmpYamlFile = getAppIdsYamlFile()
        val tmpIds = loadAppIds(tmpYamlFile)
        var tmpGuid = tmpIds[aVersion]
        if (tmpGuid.isNullOrBlank()) {
            tmpGuid = UUID.randomUUID().toString()
            val tmpText = tmpYamlFile.readText()
            val tmpEndsWithNewline = tmpText.isNotEmpty() && (tmpText.last() == '\n' || tmpText.last() == '\r')
            if (!tmpEndsWithNewline) {
                tmpYamlFile.appendText(System.lineSeparator())
            }
            tmpYamlFile.appendText("$aVersion: $tmpGuid${System.lineSeparator()}")
            logger.lifecycle("Updated app-ids.yml with new AppId for version $aVersion")
        }
        return tmpGuid
    }
    //</editor-fold>
}
