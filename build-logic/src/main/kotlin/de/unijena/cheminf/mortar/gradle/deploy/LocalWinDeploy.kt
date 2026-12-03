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

import de.unijena.cheminf.mortar.gradle.bundle.MortarBundle
import de.unijena.cheminf.mortar.gradle.bundle.gen.PropertyNames

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import org.gradle.work.DisableCachingByDefault

import java.io.File
import java.util.UUID
import javax.inject.Inject

/**
 * Gradle task for local Windows deployment using Inno Setup 6.
 *
 * This task only compiles the installer. The files packaged into it are prepared by other tasks that the
 * [de.unijena.cheminf.mortar.gradle.plugins.WindowsDeploymentPlugin] registers and wires to this task's inputs:
 * - `downloadWinJre` downloads the JRE ([DownloadWinJre]).
 * - `stageWinInstallerInput` (a Sync task) copies the distribution of `installDist` without the Unix start scripts
 *   and the non-Windows JavaFX jars, the icon, and the JRE to [stagingDirectory] and removes everything else there.
 *
 * This task depends on `checkWinDeployPreconditions` ([CheckWinDeployPreconditions]), which checks that the build runs
 * on Windows and that Inno Setup 6 is installed before the JRE is downloaded and the files are staged.
 *
 * Since all inputs and outputs are declared, Gradle skips the task if nothing changed since the last run and it does
 * not access the project at execution time, as required by the configuration cache. The Inno Setup installation is an
 * input as well, so an upgraded Inno Setup builds the installer again. The installer's AppId is read from
 * [appIdsYamlFile], which is not an input; see there why a changed AppId still builds the installer again.
 *
 * Steps of this task:
 * 1. Checks that the staging directory contains everything the installer needs.
 * 2. Copies the Inno Setup script and the license file to [workingDirectory], because the paths in the script are
 *    relative to its location.
 * 3. Looks up the installer's AppId for [appVersion] in [appIdsYamlFile], adding a new one for a new version.
 * 4. Empties [outputDirectory] and compiles the Inno Setup script into it.
 *
 * Note: This task requires Inno Setup 6 to be installed at the default location
 * (`C:\Program Files (x86)\Inno Setup 6\iscc.exe`).
 *
 * @author Martin Urban
 * @author Jonas Schaub
 */
@DisableCachingByDefault(because = "The installer is large and only built for releases")
abstract class LocalWinDeploy @Inject constructor(
    private val execOperations: ExecOperations
): DefaultTask() {
    //<editor-fold desc="properties">
    /**
     * Directory with the files packaged into the installer (`winDeploy/in`), filled by `stageWinInstallerInput`.
     */
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val stagingDirectory: DirectoryProperty

    /**
     * The Inno Setup script.
     */
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val innoScript: RegularFileProperty

    /**
     * The license file that the installer shows (`LicenseFile=LICENSE.txt` in the Inno Setup script).
     */
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val licenseFile: RegularFileProperty

    /**
     * The application version, used in the installer's file name and to look up the installer's AppId.
     */
    @get:Input
    abstract val appVersion: Property<String>

    /**
     * Name of the JRE directory in the staging directory; passed to the Inno Setup script.
     */
    @get:Input
    abstract val jreDirName: Property<String>

    /**
     * The Inno Setup compiler `iscc.exe`; it is part of [innoSetupDirectory], which is tracked as an input.
     */
    @get:Internal
    abstract val innoSetupCompiler: RegularFileProperty

    /**
     * The Inno Setup installation directory that contains [innoSetupCompiler]. Its whole content is an input, because
     * not only the compiler but also e.g. the installer stub `Setup.e32` determines the generated installer.
     */
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val innoSetupDirectory: DirectoryProperty

    /**
     * The YAML file that maps application versions to installer AppIds. It is read and, for a new version, extended
     * by this task, so it is neither an input nor an output. A changed AppId still builds the installer again: the
     * file is a resource of the build logic, so changing it rebuilds the build-logic jar, and Gradle then reruns every
     * task implemented in it.
     */
    @get:Internal
    abstract val appIdsYamlFile: RegularFileProperty

    /**
     * Directory that the Inno Setup script and the license file are copied to before compiling (`winDeploy`); it
     * contains the staging and the output directory.
     */
    @get:Internal
    abstract val workingDirectory: DirectoryProperty

    /**
     * Directory that the installer is written to (`winDeploy/out`, as set in the Inno Setup script).
     */
    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty
    //</editor-fold>
    //
    //<editor-fold desc="public methods">
    init {
        description = MortarBundle.message(PropertyNames.LOCAL_DEPLOY_WIN_DESC)
        group = MortarBundle.message(PropertyNames.LOCAL_DEPLOY_GRADLE_GROUP)
    }

    /**
     * Compiles the Windows installer from the staged files.
     */
    @TaskAction
    fun deploy() {
        ensureStagedFilesAreComplete()
        copyInnoScript()
        compileInnoScript()
        logger.lifecycle("Local Windows deployment completed")
    }
    //</editor-fold>
    //
    //<editor-fold desc="private methods">
    /**
     * Checks that the staging directory contains everything the installer needs: the non-empty `bin`, `lib`,
     * `tutorial`, and JRE directories, the Windows start scripts `MORTAR.bat` and `MORTAR_20GB.bat` that the
     * installer's shortcuts point to, and the icon file.
     *
     * Without this check, a missing or empty directory or a missing icon would make the Inno Setup compiler fail late
     * with an unclear error, since the script requires all of them, and a missing start script would silently produce
     * an installer with a broken shortcut. A Sync task silently copies nothing from a missing source, so an incomplete
     * `installDist` output or a missing icon file would otherwise go unnoticed.
     *
     * @throws IllegalStateException if one of the directories is missing or empty, or one of the files is missing
     */
    private fun ensureStagedFilesAreComplete() {
        val tmpStagingDir = stagingDirectory.get().asFile
        listOf("bin", "lib", "tutorial", jreDirName.get()).forEach { tmpDirName ->
            val tmpDir = File(tmpStagingDir, tmpDirName)
            check(!tmpDir.listFiles().isNullOrEmpty()) { "Staged directory is missing or empty: ${tmpDir.absolutePath}" }
        }
        listOf("bin/MORTAR.bat", "bin/MORTAR_20GB.bat", "icon/Mortar_Logo_Icon1.ico").forEach { tmpFileName ->
            val tmpFile = File(tmpStagingDir, tmpFileName)
            check(tmpFile.isFile) { "Staged file not found: ${tmpFile.absolutePath}" }
        }
    }

    /**
     * Copies the Inno Setup script and the license file to the working directory, because the paths in the Inno Setup
     * script are relative to the script's location.
     */
    private fun copyInnoScript() {
        logger.lifecycle("Copying Inno Setup script...")
        val tmpWorkingDir = workingDirectory.get().asFile
        innoScript.get().asFile.copyTo(File(tmpWorkingDir, innoScript.get().asFile.name), true)
        licenseFile.get().asFile.copyTo(File(tmpWorkingDir, "LICENSE.txt"), true)
    }

    /**
     * Looks up the installer's AppId, empties the output directory, so that no installers of earlier runs (e.g. of
     * other versions) remain, and compiles the Inno Setup script into it using the Inno Setup 6 compiler `iscc.exe`.
     */
    private fun compileInnoScript() {
        logger.lifecycle("Compiling Inno Setup script...")
        val tmpAppVersion = appVersion.get()
        val tmpAppGuid = getOrCreateAppIdForVersion(tmpAppVersion)
        val tmpOutputDir = outputDirectory.get().asFile
        tmpOutputDir.listFiles()?.forEach { tmpFile ->
            if (!tmpFile.deleteRecursively()) {
                throw RuntimeException("Could not delete ${tmpFile.absolutePath} from the output directory")
            }
        }
        val tmpScriptFile = File(workingDirectory.get().asFile, innoScript.get().asFile.name)
        // The JRE directory name is passed in, so that the script packages exactly the directory that downloadWinJre
        // prepared and the start scripts point to, instead of a hard-coded name that can go out of sync
        execOperations.exec {
            workingDir = workingDirectory.get().asFile
            commandLine(
                innoSetupCompiler.get().asFile.absolutePath,
                "/DthisAppVersion=$tmpAppVersion",
                "/DthisAppId=$tmpAppGuid",
                "/DthisJreDirName=${jreDirName.get()}",
                tmpScriptFile.absolutePath
            )
        }
    }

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
     * @return a read-only map containing the application IDs as key-value pairs
     */
    private fun loadAppIds(aFile: File): Map<String, String> {
        if (!aFile.exists()) {
            return emptyMap()
        }
        return buildMap {
            aFile.forEachLine { tmpLine ->
                val trimmed = tmpLine.trim()
                if (trimmed.isEmpty() || trimmed.startsWith("#")) return@forEachLine
                val tmpIdx = trimmed.indexOf(':')
                if (tmpIdx > 0) {
                    val tmpKey = trimmed.substring(0, tmpIdx).trim()
                    val tmpValue = trimmed.substring(tmpIdx + 1).trim().trim('"')
                    if (tmpKey.isNotEmpty() && tmpValue.isNotEmpty()) put(tmpKey, tmpValue)
                }
            }
        }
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
