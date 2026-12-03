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
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask

/**
 * Gradle task that checks that the Windows installer can be built on this machine: the build must run on Windows and
 * the Inno Setup 6 compiler must be installed.
 *
 * `localWinDeploy` and the tasks that prepare the installer's files (the JRE download, the staging, and the AppId
 * lookup) depend on this task, so a build on the wrong operating system or without Inno Setup fails before anything is
 * downloaded, staged, or added to `app-ids.yml`, also with `--continue`.
 *
 * @author Jonas Schaub
 */
@UntrackedTask(because = "The checked conditions are outside of the build and must be checked every time")
abstract class CheckWinDeployPreconditions : DefaultTask() {
    //<editor-fold desc="properties">
    /**
     * The Inno Setup compiler `iscc.exe` that must exist.
     */
    @get:Internal
    abstract val innoSetupCompiler: RegularFileProperty
    //</editor-fold>
    //
    //<editor-fold desc="public methods">
    /**
     * Checks that the build runs on Windows and that the Inno Setup compiler exists.
     *
     * @throws IllegalArgumentException if the build does not run on Windows
     * @throws RuntimeException if the Inno Setup compiler is not found
     */
    @TaskAction
    fun checkPreconditions() {
        require(DeployUtil.isWindows()) { MortarBundle.message(PropertyNames.MSG_LOCAL_DEPLOY_RUN_ON_WINDOWS) }
        if (!innoSetupCompiler.get().asFile.isFile) {
            throw RuntimeException(MortarBundle.message(PropertyNames.MSG_INNO_SETUP_NOT_FOUND))
        }
    }
    //</editor-fold>
}
