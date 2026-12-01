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
import de.unijena.cheminf.mortar.gradle.util.DeployUtil

import org.gradle.api.DefaultTask
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations

import java.io.File
import java.util.UUID
import javax.inject.Inject

/**
 * Gradle task for local Windows deployment using Inno Setup 6.
 *
 * This task automates the process of preparing a Windows installer for the application.
 * It performs the following steps:
 * 1. Checks for Inno Setup 6 installation.
 * 2. Checks that the distribution, start scripts, icon, license file, and Inno Setup script exist.
 * 3. Creates the required directory structure under the build directory.
 * 4. Copies application binaries, libraries, tutorials, and the icon file.
 * 5. Copies the Inno Setup script and license file.
 * 6. Downloads and extracts the JRE if not already present.
 * 7. Compiles the Inno Setup script to generate the installer.
 *
 * Note: This task requires Inno Setup 6 to be installed at the default location
 * (`C:\Program Files (x86)\Inno Setup 6\iscc.exe`).
 *
 * @author Martin Urban
 */
open class LocalWinDeploy @Inject constructor(
    private val execOperations: ExecOperations
): DefaultTask() {

    //<editor-fold desc="public methods">
    init {
        description = MortarBundle.message(PropertyNames.LOCAL_DEPLOY_WIN_DESC)
        group = MortarBundle.message(PropertyNames.LOCAL_DEPLOY_GRADLE_GROUP)
    }

    /**
     * Deploys the application locally for Windows.
     *
     * This task performs the following steps:
     * 1. Checks if Inno Setup 6 is installed.
     * 2. Checks that all input files exist, before any staged files are deleted.
     * 3. Creates the required directory structure.
     * 4. Copies necessary files for deployment.
     * 5. Copies the Inno Setup script and license file.
     * 6. Downloads and extracts the JRE if not present.
     * 7. Compiles the Inno Setup script to build the installer.
     *
     */
    @TaskAction
    fun deploy() {
        require(DeployUtil.isWindows()) { MortarBundle.message(PropertyNames.MSG_LOCAL_DEPLOY_RUN_ON_WINDOWS) }
        ensureInnoSetupIsAvailable()
        ensureInputFilesAreAvailable()
        createDirectories()
        copyFiles()
        copyInnoScript()
        downloadJRE()
        compileInnoScript()
        logger.lifecycle("Local Windows deployment completed")
    }
    //</editor-fold>
    //
    //<editor-fold desc="private methods">
    /**
     * Checks if Inno Setup 6 is installed by verifying the existence of `iscc.exe`.
     *
     * Note: This method assumes that Inno Setup 6 is installed in the default location.
     *
     * @throws RuntimeException if Inno Setup 6 is not found
     */
    private fun ensureInnoSetupIsAvailable() {
        val tmpInnoPath = File(MortarBundle.message(PropertyNames.LOCAL_DEPLOY_WIN_INNO_SETUP_COMPILER_PATH))
        if (!tmpInnoPath.exists()) {
            throw RuntimeException(MortarBundle.message(PropertyNames.MSG_INNO_SETUP_NOT_FOUND))
        }
    }

    /**
     * Checks that the files copied by [copyFiles] and [copyInnoScript] exist: the `bin`, `lib`, and `tutorial`
     * directories of the installed distribution, which must not be empty, the Windows start scripts `MORTAR.bat` and
     * `MORTAR_20GB.bat` that the installer's shortcuts point to, the Windows icon file, the license file, and the
     * Inno Setup script.
     *
     * This runs before [createDirectories] empties the staging directories, so that a run with missing inputs fails
     * without deleting the files staged by an earlier run. Without this check, a missing or empty distribution
     * directory, or a missing icon or license file, would make the Inno Setup compiler fail late with an unclear
     * error, since the script requires all of them, and a missing start script would silently produce an installer
     * with a broken shortcut.
     *
     * @throws IllegalStateException if one of the directories is missing or empty, or one of the files is missing
     * @throws RuntimeException if no Inno Setup script is found, see [findInnoScript]
     */
    private fun ensureInputFilesAreAvailable() {
        findInnoScript()
        val tmpInstallDir = getInstallDir()
        listOf("bin", "lib", "tutorial").forEach { tmpDirName ->
            val tmpDir = File(tmpInstallDir, tmpDirName)
            //installDist has already run as a dependency of this task, so a missing directory means that it did not
            //produce the expected layout, not that it has to be run first
            check(tmpDir.isDirectory) { "The installDist task did not produce the expected distribution directory: ${tmpDir.absolutePath}" }
            check(!tmpDir.listFiles().isNullOrEmpty()) { "Distribution directory is empty: ${tmpDir.absolutePath}" }
        }
        listOf("MORTAR.bat", "MORTAR_20GB.bat").forEach { tmpScriptName ->
            val tmpScript = File(tmpInstallDir, "bin/$tmpScriptName")
            check(tmpScript.isFile) { "Windows start script not found: ${tmpScript.absolutePath}" }
        }
        val tmpIconFile = getWindowsIconFile()
        check(tmpIconFile.isFile) { "Windows icon file not found: ${tmpIconFile.absolutePath}" }
        val tmpLicenseFile = getLicenseFile()
        check(tmpLicenseFile.isFile) { "License file not found: ${tmpLicenseFile.absolutePath}" }
    }

    /**
     * Returns the directory that `installDist` installs the distribution to.
     *
     * It is resolved against the build directory, not the working directory of the Gradle daemon.
     *
     * @return the `install/MORTAR` directory under the build directory
     */
    private fun getInstallDir(): File = File(project.layout.buildDirectory.asFile.get(), "install/MORTAR")

    /**
     * Returns the Windows icon file.
     *
     * It is resolved against the project root, not the working directory of the Gradle daemon.
     *
     * @return the icon file `Images/Mortar_Logo_Icon1.ico` in the project root
     */
    private fun getWindowsIconFile(): File = File(project.rootDir, MortarBundle.message(PropertyNames.ICON_PATH_WINDOWS))

    /**
     * Returns the license file that the Inno Setup script shows in the installer (`LicenseFile=LICENSE.txt`).
     *
     * @return the file `LICENSE.txt` in the project root
     */
    private fun getLicenseFile(): File = File(project.rootDir, "LICENSE.txt")

    /**
     * Creates the required directory structure for Windows deployment.
     *
     * The following directories are created under the build directory:
     * - winDeploy
     * - winDeploy/in
     * - winDeploy/in/bin
     * - winDeploy/in/lib
     * - winDeploy/in/tutorial
     * - winDeploy/in/icon
     * - winDeploy/out
     *
     * The staging directories `in/bin`, `in/lib`, and `in/tutorial` are emptied first, so that no stale files from an
     * earlier deployment run without `clean` (e.g. the filtered-out non-Windows JavaFX jars or jars of outdated
     * dependency versions) end up in the installer.
     *
     * Note: The JRE directory is created when the JRE is downloaded. It is kept here and checked in [downloadJRE].
     */
    private fun createDirectories() {
        val tmpBuildDir = project.layout.buildDirectory.asFile.get()
        listOf("winDeploy/in/bin", "winDeploy/in/lib", "winDeploy/in/tutorial").forEach { tmpStagingDirName ->
            val tmpStagingDir = File(tmpBuildDir, tmpStagingDirName)
            if (!tmpStagingDir.deleteRecursively()) {
                throw RuntimeException("Could not empty the staging directory ${tmpStagingDir.absolutePath}")
            }
        }
        // The directory for the JRE is created when the JRE is downloaded
        listOf(
            "winDeploy",
            "winDeploy/in",
            "winDeploy/in/bin",
            "winDeploy/in/lib",
            "winDeploy/in/tutorial",
            "winDeploy/in/icon",
            "winDeploy/out"
        ).forEach { File(tmpBuildDir, it).mkdirs() }
    }

    /**
     * Copies the necessary files for Windows deployment.
     *
     * The target subdirectories `in/bin`, `in/lib`, and `in/tutorial` have already been emptied by [createDirectories].
     *
     * Copies the following from `build/install/MORTAR` to the corresponding `winDeploy/in` subdirectories:
     * - `bin` directory to `in/bin`, minus the Unix start scripts `MORTAR` and `MORTAR_20GB`
     * - `lib` directory to `in/lib`, minus the JavaFX artifacts of the non-Windows platforms
     * - `tutorial` directory to `in/tutorial`
     *
     * Also copies the icon file `Images/Mortar_Logo_Icon1.ico` from the project root to `in/icon/Mortar_Logo_Icon1.ico`.
     *
     * The existence of all these inputs has already been checked by [ensureInputFilesAreAvailable].
     */
    private fun copyFiles() {
        logger.lifecycle("Copying files...")

        val tmpBuildDir = project.layout.buildDirectory.asFile.get()
        val tmpInstallDir = getInstallDir()
        val tmpWinDeployDir = File(tmpBuildDir, "winDeploy")

        //the Unix start scripts are not needed in a Windows installer; they are left out while copying instead of being
        //deleted, so that the output of installDist stays intact for other tasks and later runs
        val tmpUnixStartScriptNames = setOf("MORTAR", "MORTAR_20GB")
        DeployUtil.copyDir(File(tmpInstallDir, "bin"), File(tmpWinDeployDir, "in/bin")) { tmpFile ->
            tmpFile.name !in tmpUnixStartScriptNames
        }
        //the distribution carries the JavaFX natives of every supported platform so it stays portable; a Windows
        //installer only ever loads the Windows ones, so the other four classifiers are dead weight in the .exe
        DeployUtil.copyDir(File(tmpInstallDir, "lib"), File(tmpWinDeployDir, "in/lib")) { tmpFile ->
            !tmpFile.name.startsWith("javafx-") || tmpFile.name.endsWith("-win.jar")
        }
        DeployUtil.copyDir(File(tmpInstallDir, "tutorial"), File(tmpWinDeployDir, "in/tutorial"))

        getWindowsIconFile().copyTo(File(tmpWinDeployDir, "in/icon/Mortar_Logo_Icon1.ico"), true)
    }

    /**
     * Copies the Inno Setup script and license file to the `winDeploy` directory.
     *
     * - Finds the `.iss` script file using [findInnoScript] and copies it to `winDeploy`.
     * - Copies `LICENSE.txt` from the project root to `winDeploy`. Its existence has already been checked by
     *   [ensureInputFilesAreAvailable], since the script requires it.
     *
     * This step is important because the paths in the Inno Setup script are relative to the
     * script's location.
     */
    private fun copyInnoScript() {
        logger.lifecycle("Copying Inno Setup script...")
        val tmpScriptFile = findInnoScript()
        val tmpBuildDir = project.layout.buildDirectory.asFile.get()
        val tmpWinDeployDir = File(tmpBuildDir, "winDeploy")
        val tmpTargetScript = File(tmpWinDeployDir, tmpScriptFile.name)

        tmpScriptFile.copyTo(tmpTargetScript, true)

        getLicenseFile().copyTo(File(tmpWinDeployDir, "LICENSE.txt"), true)
    }

    /**
     * Compiles the Inno Setup script using the Inno Setup 6 compiler `iscc.exe`.
     *
     * This method searches for a `.iss` script file in the `winDeploy` directory,
     * then invokes the Inno Setup compiler (`iscc.exe`) to build the installer.
     *
     * Note: A pre-installed Inno Setup 6 is required for this task to succeed. In addition, the
     * Inno Setup 6 installation path must be the default one located at
     * `C:\Program Files (x86)\Inno Setup 6\iscc.exe`.
     *
     * @throws RuntimeException if no `.iss` script is found in the `winDeploy` directory.
     */
    private fun compileInnoScript() {
        logger.lifecycle("Compiling Inno Setup script...")
        val tmpBuildDir = project.layout.buildDirectory.asFile.get()
        val tmpWinDeployDir = File(tmpBuildDir, "winDeploy")
        val tmpScriptFile = tmpWinDeployDir.listFiles()?.firstOrNull { it.extension == "iss" }
            ?: throw RuntimeException("No .iss script found in winDeploy directory")

        val appVersion = MortarBundle.message(PropertyNames.APP_VERSION)
        // Resolve AppId from YAML (create file and mapping if missing)
        val appGuid = getOrCreateAppIdForVersion(appVersion)
        // The JRE directory name is passed in, so that the script packages exactly the directory that downloadJRE()
        // prepared and the start scripts point to, instead of a hard-coded name that can go out of sync
        val tmpJreDirName = MortarBundle.message(PropertyNames.LOCAL_DEPLOY_WIN_JRE_DIR_NAME)
        // Call Inno Setup, passing the defines via command line
        execOperations.exec {
            workingDir = tmpWinDeployDir
            commandLine(
                MortarBundle.message(PropertyNames.LOCAL_DEPLOY_WIN_INNO_SETUP_COMPILER_PATH),
                "/DthisAppVersion=$appVersion",
                "/DthisAppId=$appGuid",
                "/DthisJreDirName=$tmpJreDirName",
                tmpScriptFile.absolutePath
            )
        }
    }

    //<editor-fold desc="Windows-specific utilities">
    // YAML helpers: keep YAML handling encapsulated and reusable
    /**
     * Ensures the existence of the `app-ids.yml` file used for holding application version IDs.
     *
     * If the file does not exist at the specified path within the project directory, it:
     * 1. Creates the necessary directory structure.
     * 2. Initializes the file with a default comment indicating that it is auto-generated.
     *
     * @return the `app-ids.yml` file within the project's `build-logic/resources/innoSetup` directory
     */
    private fun getAppIdsYamlFile(): File {
        val tmpFile = File(project.rootDir, MortarBundle.message(PropertyNames.LOCAL_DEPLOY_WIN_APP_ID_YAML_PATH))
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

    /**
     * Finds the first Inno Setup script file (`.iss`) in the `build-logic/src/main/resources/inno_setup` directory.
     *
     * @return the `.iss` script file found in the resources directory.
     * @throws RuntimeException if no `.iss` script is found in the directory.
     */
    private fun findInnoScript(): File {
        val tmpResourcesDir = File(project.rootDir, "${MortarBundle.message(PropertyNames.LOCAL_DEPLOY_WIN_RESOURCES_DIR)}/inno_setup")
        val tmpScriptFile = tmpResourcesDir.listFiles()?.firstOrNull { it.extension == "iss" }
            ?: throw RuntimeException("No .iss script found in build-logic/src/main/resources/inno_setup")
        return tmpScriptFile
    }

    /**
     * Downloads and extracts the JRE required for Windows deployment.
    *
    * - Checks if the JRE directory already exists, is not empty, and was downloaded from the currently configured
    *   JRE URL (recorded in the marker file `winDeploy/jre-source-url.txt`). If so, skips the download.
    * - Otherwise, deletes an existing (outdated or incomplete) JRE directory
    * - Downloads the JRE ZIP from Adoptium Temurin
    * - Extracts the ZIP to `winDeploy/in`
    * - Renames the extracted directory
    * - Deletes the ZIP file after extraction
    * - Records the JRE URL in the marker file
    *
    * @throws RuntimeException if the download or extraction fails.
    */
    private fun downloadJRE() {
        val tmpBuildDir = project.layout.buildDirectory.asFile.get()
        val tmpInnoSetupInputDir = File(tmpBuildDir, "winDeploy/in/")
        val tmpJreDeploymentDir = File(tmpInnoSetupInputDir, MortarBundle.message(PropertyNames.LOCAL_DEPLOY_WIN_JRE_DIR_NAME))
        val tmpJreUrl = MortarBundle.message(PropertyNames.LOCAL_DEPLOY_WIN_JRE_URL)
        //the marker lives outside of winDeploy/in, so that it does not end up in the installer
        val tmpJreSourceMarkerFile = File(tmpBuildDir, "winDeploy/jre-source-url.txt")

        if (tmpJreDeploymentDir.exists() && tmpJreDeploymentDir.listFiles()?.isNotEmpty() == true) {
            if (tmpJreSourceMarkerFile.isFile && tmpJreSourceMarkerFile.readText().trim() == tmpJreUrl) {
                logger.lifecycle("JRE already exists, skipping download")
                return
            }
            //JRE downloaded from a different (outdated) URL, by a version of this task without the marker file, or
            //incompletely, so it must not be packaged into the installer
            logger.lifecycle("Existing JRE does not match the configured JRE URL, replacing it")
            if (!tmpJreDeploymentDir.deleteRecursively()) {
                throw RuntimeException("Could not delete the outdated JRE directory ${tmpJreDeploymentDir.absolutePath}")
            }
        }
        tmpJreSourceMarkerFile.delete()

        logger.lifecycle("Downloading JRE...")
        val tmpTempDir = File(tmpBuildDir, "tmp")
        val tmpJreZip = File(tmpTempDir, "jre.zip")
        val tmpInnoInputsJreExtractDir = File(tmpInnoSetupInputDir, MortarBundle.message(PropertyNames.LOCAL_DEPLOY_WIN_JRE_EXTRACTED_DIR_NAME))
        val tmpInnoInputsJreDir = File(tmpInnoSetupInputDir, MortarBundle.message(PropertyNames.LOCAL_DEPLOY_WIN_JRE_DIR_NAME))

        try {
            //remove leftovers of an earlier, interrupted extraction
            tmpInnoInputsJreExtractDir.deleteRecursively()
            DeployUtil.downloadFile(tmpJreUrl, tmpJreZip)
            DeployUtil.extractZip(tmpJreZip, tmpInnoSetupInputDir)
            if (!tmpInnoInputsJreExtractDir.renameTo(tmpInnoInputsJreDir)) {
                throw RuntimeException("Could not rename ${tmpInnoInputsJreExtractDir.absolutePath} to ${tmpInnoInputsJreDir.absolutePath}")
            }
            tmpJreZip.delete()
            tmpJreSourceMarkerFile.writeText(tmpJreUrl)
            logger.lifecycle("JRE download completed")
        } catch (e: Exception) {
            throw RuntimeException("Failed to download or extract JRE: ${e.message}", e)
        }
    }
    //</editor-fold>
    //</editor-fold>
}
