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

import de.unijena.cheminf.mortar.gradle.util.DeployUtil

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

import java.io.File
import java.nio.file.Files

/**
 * Gradle task that downloads the Windows JRE packaged into the installer and extracts it to [jreDirectory].
 *
 * The JRE URL, its expected SHA-256 checksum, and the name of the top-level directory in the downloaded ZIP file are
 * declared as inputs and the JRE directory as output, so Gradle's up-to-date check decides whether the download is
 * necessary: the task is skipped if the configured JRE has already been downloaded and the JRE directory was not
 * changed since, and runs again if the configured JRE changes or the JRE directory was modified or deleted. The
 * downloaded ZIP file is checked against the expected checksum before it is extracted. An outdated, incomplete, or
 * manipulated JRE is therefore never packaged.
 *
 * @author Jonas Schaub
 */
@DisableCachingByDefault(because = "The JRE is large and can simply be downloaded again")
abstract class DownloadWinJre : DefaultTask() {
    //<editor-fold desc="properties">
    /**
     * URL of the JRE ZIP file to download.
     */
    @get:Input
    abstract val jreUrl: Property<String>

    /**
     * Expected SHA-256 checksum of the JRE ZIP file (hexadecimal, as published by Adoptium next to the ZIP file).
     */
    @get:Input
    abstract val jreSha256: Property<String>

    /**
     * Name of the top-level directory in the downloaded ZIP file that contains the JRE.
     */
    @get:Input
    abstract val extractedDirName: Property<String>

    /**
     * Directory that the JRE is extracted to; its content is the content of the top-level directory of the ZIP file.
     */
    @get:OutputDirectory
    abstract val jreDirectory: DirectoryProperty
    //</editor-fold>
    //
    //<editor-fold desc="public methods">
    /**
     * Downloads the JRE ZIP file to this task's temporary directory, extracts it there, and moves the extracted JRE to
     * [jreDirectory], replacing its previous content.
     *
     * @throws IllegalStateException if the checksum of the ZIP file does not match [jreSha256], or the ZIP file does not
     *     contain the expected directory or it is empty
     * @throws RuntimeException if the download, the extraction, or deleting the previous JRE directory fails
     * @throws java.io.IOException if moving the extracted JRE to [jreDirectory] fails
     */
    @TaskAction
    fun download() {
        val tmpJreDir = jreDirectory.get().asFile
        val tmpWorkDir = temporaryDir
        //remove leftovers of an earlier, interrupted run
        tmpWorkDir.deleteRecursively()
        tmpWorkDir.mkdirs()
        val tmpJreZip = File(tmpWorkDir, "jre.zip")
        val tmpExtractionDir = File(tmpWorkDir, "extracted")
        logger.lifecycle("Downloading JRE from ${jreUrl.get()}...")
        DeployUtil.downloadFile(jreUrl.get(), tmpJreZip)
        //a truncated or tampered download must never be packaged into the installer
        val tmpActualSha256 = DeployUtil.sha256(tmpJreZip)
        check(tmpActualSha256.equals(jreSha256.get().trim(), ignoreCase = true)) {
            "The SHA-256 checksum of the downloaded JRE ZIP file ($tmpActualSha256) does not match the expected " +
                    "checksum (${jreSha256.get().trim()}); the download may be incomplete or manipulated"
        }
        DeployUtil.extractZip(tmpJreZip, tmpExtractionDir)
        val tmpExtractedJreDir = File(tmpExtractionDir, extractedDirName.get())
        check(!tmpExtractedJreDir.listFiles().isNullOrEmpty()) {
            "The downloaded JRE ZIP file does not contain the expected non-empty directory ${extractedDirName.get()}"
        }
        if (!tmpJreDir.deleteRecursively()) {
            throw RuntimeException("Could not delete the previous JRE directory ${tmpJreDir.absolutePath}")
        }
        //unlike File.renameTo, Files.move throws an exception that names the cause, e.g. a file still locked by a
        //virus scanner
        Files.move(tmpExtractedJreDir.toPath(), tmpJreDir.toPath())
        tmpWorkDir.deleteRecursively()
        logger.lifecycle("JRE download completed")
    }
    //</editor-fold>
}
