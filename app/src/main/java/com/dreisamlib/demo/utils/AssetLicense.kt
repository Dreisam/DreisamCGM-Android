package com.dreisamlib.demo.utils

import android.content.Context
import java.util.Base64

/** Reads the Demo's packaged license file; SDK signature and package checks remain owned by the SDK. */
object AssetLicense {
    const val FILE_NAME = "license.pem"

    /**
     * Load the development platform's existing license content from app/src/main/assets/license.pem.
     * The file is UTF-8 text containing the original license, without an additional PEM wrapper.
     * Throws if the file cannot be read or its content is not a license payload and signature.
     */
    fun read(context: Context): String {
        val contents = context.assets.open(FILE_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
        return parse(contents)
    }

    /** Normalize a UTF-8 BOM and formatting whitespace without changing the signed content. */
    internal fun parse(contents: String): String {
        val license = contents.removePrefix("\uFEFF").filterNot { it.isWhitespace() }
        val parts = license.split('.')
        require(parts.size == 2 && parts.all { it.isNotEmpty() }) {
            "license.pem must contain the SDK license payload and signature"
        }
        // This checks the file representation only. Authenticity and application matching are SDK checks.
        require(parts.all { Base64.getDecoder().decode(it).isNotEmpty() }) {
            "license.pem contains invalid license data"
        }
        return license
    }
}
