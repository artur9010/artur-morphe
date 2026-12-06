package app.artur9010.patches.glovo.maps

import app.artur9010.patches.shared.Constants.COMPATIBILITY_GLOVO
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patcher.util.smali.ExternalLabel
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import org.w3c.dom.Element
import org.w3c.dom.Node

/** MicroG-RE's application id. Its Java namespace stays `com.google.android.gms`. */
private const val MICROG_PACKAGE = "app.revanced.android.gms"

private const val EXTENSION_CLASS = "Lapp/artur9010/extension/glovo/MicroGMaps;"
private const val CONTEXT_TYPE = "Landroid/content/Context;"

/**
 * Glovo's Maps SDK module loader. It tries the Maps Dynamite modules in turn, falls back to Play
 * Services' own context and caches the result. Every map surface goes through it.
 */
private const val MAPS_LOADER_CLASS = "Lms30;"
private const val MAPS_LOADER_METHOD = "b"

private const val MAPS_DYNAMITE = "com.google.android.gms.maps_dynamite"
private const val MAPS_CORE_DYNAMITE = "com.google.android.gms.maps_core_dynamite"

/**
 * Lets the app see MicroG-RE. Apps targeting SDK 30+ get "package not found" for packages that are
 * not declared in `<queries>`, so without this the extension cannot even create MicroG-RE's context.
 *
 * Nameless, so it stays an internal dependency and not an entry of its own in the patch list.
 */
private val microGPackageVisibilityPatch = patch {
    execute {
        document("AndroidManifest.xml").use { document ->
            val manifest = document.getElementsByTagName("manifest").item(0) as Element

            fun Node.hasPackage(name: String) =
                (0 until childNodes.length)
                    .map { childNodes.item(it) }
                    .any { it is Element && it.tagName == "package" && it.getAttribute("android:name") == name }

            val queries = (0 until manifest.childNodes.length)
                .map { manifest.childNodes.item(it) }
                .firstOrNull { it is Element && it.tagName == "queries" }
                ?: manifest.appendChild(document.createElement("queries"))

            // Other patches may add the same entry, so check before appending.
            if (!queries.hasPackage(MICROG_PACKAGE)) {
                queries.appendChild(
                    document.createElement("package").apply {
                        setAttribute("android:name", MICROG_PACKAGE)
                    },
                )
            }
        }
    }
}

/**
 * Draws Google Maps with MicroG-RE's renderer instead of the Google one, which needs no API key and
 * does not check the app's signing certificate. Fixes the black map in a re-signed app.
 *
 * MicroG-RE must be installed. If it is missing or too old, the extension lets the original loader
 * run, so the app falls back to Play Services and the map stays black rather than crashing.
 *
 * The Mapbox (MapLibre) renderer crashes on Glovo's `setMapStyle` call, so the extension forces
 * MicroG-RE's VTM renderer.
 */
@Suppress("unused")
val microGMapsPatch = patch(
    name = "MicroG-RE maps support",
    description = "Draws Google Maps with MicroG-RE's VTM renderer, which needs no API key and " +
        "does not check the app's signing certificate. Fixes the black map in a re-signed app. " +
        "Needs MicroG-RE 7.0.0 or later installed. Without it the app keeps using Google Play Services.",
) {
    compatibleWith(COMPATIBILITY_GLOVO)

    dependsOn(microGPackageVisibilityPatch)

    extendWith("extensions/extension.mpe")

    execute {
        val loader = mutableClassDefBy(MAPS_LOADER_CLASS).methods.singleOrNull { method ->
            method.name == MAPS_LOADER_METHOD &&
                method.returnType == CONTEXT_TYPE &&
                method.parameterTypes.map { it.toString() } == listOf(CONTEXT_TYPE, "Laoh;")
        } ?: throw PatchException(
            "Could not find the Maps module loader $MAPS_LOADER_CLASS->$MAPS_LOADER_METHOD($CONTEXT_TYPE, Laoh;)$CONTEXT_TYPE. " +
                "The app version is probably not supported.",
        )

        if (!loader.containsString(MAPS_DYNAMITE) && !loader.containsString(MAPS_CORE_DYNAMITE)) {
            throw PatchException(
                "The Maps module loader $MAPS_LOADER_CLASS->$MAPS_LOADER_METHOD does not reference the Maps " +
                    "Dynamite modules. The app version is probably not supported.",
            )
        }

        // p0 is the Context parameter and v0 is free: the original body assigns it before reading it.
        loader.addInstructionsWithLabels(
            0,
            """
                invoke-static { p0 }, $EXTENSION_CLASS->getMapsContext($CONTEXT_TYPE)$CONTEXT_TYPE
                move-result-object v0
                if-eqz v0, :original
                return-object v0
            """.trimIndent(),
            ExternalLabel("original", loader.getInstruction(0)),
        )
    }
}

private fun MutableMethod.containsString(value: String) =
    implementation?.instructions?.any { instruction ->
        (instruction as? ReferenceInstruction)?.reference.let { reference ->
            reference is StringReference && reference.string == value
        }
    } == true
