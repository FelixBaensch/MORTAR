/*
 * MORTAR - MOlecule fRagmenTAtion fRamework
 * Copyright (C) 2026
 */
package de.unijena.cheminf.mortar.gradle.plugins

import de.unijena.cheminf.mortar.gradle.bundle.MortarBundle
import de.unijena.cheminf.mortar.gradle.bundle.gen.PropertyNames
import de.unijena.cheminf.mortar.gradle.deploy.CheckWinDeployPreconditions
import de.unijena.cheminf.mortar.gradle.deploy.DownloadWinJre
import de.unijena.cheminf.mortar.gradle.deploy.LocalWinDeploy
import de.unijena.cheminf.mortar.gradle.deploy.ResolveWinAppId

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.Sync

import java.io.File

/**
 * A custom Gradle plugin designed for handling Windows-specific deployment tasks within a project.
 *
 * It registers five tasks that are wired through their declared inputs and outputs, so that Gradle runs only what is
 * necessary and skips everything that is up to date:
 * - `checkWinDeployPreconditions` ([CheckWinDeployPreconditions]) checks that the build runs on Windows and that Inno
 *   Setup 6 is installed. All other tasks depend on it, so building the installer fails on the wrong OS or without
 *   Inno Setup before anything is downloaded, staged, or added to `app-ids.yml`, also with `--continue`.
 * - `downloadWinJre` ([DownloadWinJre]) downloads the JRE packaged into the installer to `winDeploy/jre` and checks its
 *   SHA-256 checksum. It only runs again if the configured JRE changes or the downloaded JRE was modified or deleted.
 * - `stageWinInstallerInput` (a [Sync] task) fills `winDeploy/in` with the files packaged into the installer: the
 *   `bin`, `lib`, and `tutorial` directories of the `installDist` output, without the Unix start scripts and the
 *   JavaFX jars of the non-Windows platforms, the icon, and the JRE. As a Sync task, it removes everything else from
 *   `winDeploy/in`, so no stale files of earlier runs (e.g. jars of outdated dependency versions) end up in the
 *   installer. It runs every time, because Gradle would not notice files added to `winDeploy/in` by something else.
 * - `resolveWinAppId` ([ResolveWinAppId]) looks up the installer's AppId for the application version in `app-ids.yml`
 *   (adding a new one for a new version) and writes it to `winDeploy/app-id.txt`. It runs every time, because it
 *   reads and extends `app-ids.yml`, so a changed AppId makes `localWinDeploy` build the installer again.
 * - `localWinDeploy` ([LocalWinDeploy]) compiles the installer from the staged files to `winDeploy/out`. It runs again
 *   if the Inno Setup installation changes, e.g. after an upgrade.
 *
 * Preconditions for running `localWinDeploy`:
 * - The operating system must be Windows.
 * - A valid installation of `Inno Setup 6` must be installed in its default location.
 * - An application icon file in the expected format must be available.
 *
 * This plugin is part of a series of deployment plugins in the MORTAR framework, designed for various platforms including macOS and Windows.
 *
 * @author Martin Urban
 * @author Jonas Schaub
 */
class WindowsDeploymentPlugin : Plugin<Project> {
    /**
     * Applies the custom plugin logic to the specified Gradle project by registering the
     * `checkWinDeployPreconditions`, `downloadWinJre`, `stageWinInstallerInput`, `resolveWinAppId`, and
     * `localWinDeploy` tasks.
     *
     * @param project the Gradle project to which the plugin is applied
     */
    override fun apply(project: Project) {
        with(project) {
            val tmpGroup = MortarBundle.message(PropertyNames.LOCAL_DEPLOY_GRADLE_GROUP)
            val tmpJreDirName = MortarBundle.message(PropertyNames.LOCAL_DEPLOY_WIN_JRE_DIR_NAME)
            val tmpInnoSetupCompiler = File(MortarBundle.message(PropertyNames.LOCAL_DEPLOY_WIN_INNO_SETUP_COMPILER_PATH))
            val tmpCheckPreconditions = tasks.register(
                "checkWinDeployPreconditions", CheckWinDeployPreconditions::class.java
            ) {
                group = tmpGroup
                description = MortarBundle.message(PropertyNames.LOCAL_DEPLOY_WIN_CHECK_DESC)
                innoSetupCompiler.set(tmpInnoSetupCompiler)
            }
            val tmpDownloadJre = tasks.register("downloadWinJre", DownloadWinJre::class.java) {
                group = tmpGroup
                description = MortarBundle.message(PropertyNames.LOCAL_DEPLOY_WIN_JRE_DOWNLOAD_DESC)
                //a dependency, not only an ordering, so that the JRE is not downloaded on the wrong OS or without Inno
                //Setup, also with --continue, where Gradle still runs tasks that do not depend on the failed check
                dependsOn(tmpCheckPreconditions)
                jreUrl.set(MortarBundle.message(PropertyNames.LOCAL_DEPLOY_WIN_JRE_URL))
                jreSha256.set(MortarBundle.message(PropertyNames.LOCAL_DEPLOY_WIN_JRE_SHA256))
                extractedDirName.set(MortarBundle.message(PropertyNames.LOCAL_DEPLOY_WIN_JRE_EXTRACTED_DIR_NAME))
                jreDirectory.set(layout.buildDirectory.dir("winDeploy/jre/$tmpJreDirName"))
            }
            val tmpStageInput = tasks.register("stageWinInstallerInput", Sync::class.java) {
                group = tmpGroup
                description = MortarBundle.message(PropertyNames.LOCAL_DEPLOY_WIN_STAGE_DESC)
                dependsOn(tmpCheckPreconditions)
                //Gradle does not notice files that something else adds to a task's output directory, so a Sync task
                //that is up to date would leave them in place and they would end up in the installer; syncing every
                //time takes only a few seconds, and localWinDeploy still only runs if the staged content changed
                doNotTrackState("Files added to the staging directory by something else must be removed every time")
                into(layout.buildDirectory.dir("winDeploy/in"))
                from(tasks.named("installDist")) {
                    include("bin/**", "lib/**", "tutorial/**")
                    //the Unix start scripts are not needed in a Windows installer
                    exclude("bin/MORTAR", "bin/MORTAR_20GB")
                    //the distribution carries the JavaFX natives of every supported platform so it stays portable; a
                    //Windows installer only ever loads the Windows ones, so the other classifiers are dead weight
                    exclude { tmpElement ->
                        tmpElement.name.startsWith("javafx-") && !tmpElement.name.endsWith("-win.jar")
                    }
                }
                from(layout.projectDirectory.file(MortarBundle.message(PropertyNames.ICON_PATH_WINDOWS))) {
                    into("icon")
                }
                from(tmpDownloadJre) {
                    into(tmpJreDirName)
                }
            }
            val tmpAppVersion = MortarBundle.message(PropertyNames.APP_VERSION)
            val tmpResolveAppId = tasks.register("resolveWinAppId", ResolveWinAppId::class.java) {
                group = tmpGroup
                description = MortarBundle.message(PropertyNames.LOCAL_DEPLOY_WIN_APP_ID_DESC)
                //do not add an AppId for a new version to app-ids.yml if the installer cannot be built anyway
                dependsOn(tmpCheckPreconditions)
                appVersion.set(tmpAppVersion)
                appIdsYamlFile.set(layout.projectDirectory.file(
                    MortarBundle.message(PropertyNames.LOCAL_DEPLOY_WIN_APP_ID_YAML_PATH)))
                appIdFile.set(layout.buildDirectory.file("winDeploy/app-id.txt"))
            }
            tasks.register("localWinDeploy", LocalWinDeploy::class.java) {
                dependsOn(tmpCheckPreconditions)
                stagingDirectory.fileProvider(tmpStageInput.map { it.destinationDir })
                innoScript.set(layout.projectDirectory.file(
                    "${MortarBundle.message(PropertyNames.LOCAL_DEPLOY_WIN_RESOURCES_DIR)}/inno_setup/setup.iss"))
                licenseFile.set(layout.projectDirectory.file("LICENSE.txt"))
                appVersion.set(tmpAppVersion)
                jreDirName.set(tmpJreDirName)
                innoSetupCompiler.set(tmpInnoSetupCompiler)
                innoSetupDirectory.set(tmpInnoSetupCompiler.parentFile)
                appIdFile.set(tmpResolveAppId.flatMap { it.appIdFile })
                workingDirectory.set(layout.buildDirectory.dir("winDeploy"))
                outputDirectory.set(layout.buildDirectory.dir("winDeploy/out"))
            }
        }
    }
}
