package de.fluchitconsulting.kuvertdruck.settings

import de.fluchitconsulting.kuvertdruck.kuvert.Einzug
import de.fluchitconsulting.kuvertdruck.kuvert.Versatz
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

const val DEFAULT_TRAY = "Tray1"
const val DEFAULT_MEDIA_TYPE = "Envelope"

/** Der Inhalt von kuvertdruck.yaml. Die Schlüssel sind Deutsch: Menschen lesen und schreiben die Datei. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class Settings(
    @SerialName("standardprofil") @EncodeDefault(EncodeDefault.Mode.NEVER) val defaultProfile: String? = null,
    @SerialName("standardformat") @EncodeDefault(EncodeDefault.Mode.NEVER) val defaultFormat: String? = null,
    @SerialName("profile") val profiles: Map<String, Druckerprofil> = emptyMap(),
    @SerialName("formate") val formats: Map<String, FormatEntry> = emptyMap(),
)

@Serializable
data class Druckerprofil(
    /** Der Name des Druckers in CUPS. */
    @SerialName("drucker") val printer: String,
    /** Die CUPS-Option InputSlot. */
    @SerialName("fach") val tray: String = DEFAULT_TRAY,
    /** Die CUPS-Option MediaType. */
    @SerialName("papiersorte") val mediaType: String = DEFAULT_MEDIA_TYPE,
    @SerialName("ausrichtung") val ausrichtung: Ausrichtung = Ausrichtung.CENTERED,
    @SerialName("formate") val formats: Map<String, EingemessenesFormat> = emptyMap(),
) {
    init {
        requireCupsValue("drucker", printer)
        requireCupsValue("fach", tray)
        requireCupsValue("papiersorte", mediaType)
    }
}

private fun requireCupsValue(key: String, value: String) =
    require(value.isNotBlank() && !value.startsWith("-") && value.none { it.isWhitespace() || it in CUPS_SEPARATORS }) {
        "$key: „$value“ darf weder leer sein noch mit - beginnen noch Leerzeichen oder ${CUPS_SEPARATORS.joinToString(" ")} enthalten."
    }

/** `lp -o` zerlegt seine Werte an diesen Zeichen; aus „Manual Feed“ würden zwei Optionen. */
private val CUPS_SEPARATORS = setOf('"', '\'', '=', ',', '\\')

/** Wie das Kuvert auf der Druckseite liegt (ADR-0001); bisher nur mittig. */
@Serializable
enum class Ausrichtung(val label: String) {
    @SerialName("mittig")
    CENTERED("mittig"),
}

/** Ein im Druckerprofil eingemessenes Kuvertformat. */
@Serializable(with = EingemessenesFormatSerializer::class)
data class EingemessenesFormat(val einzug: Einzug, val versatz: Versatz = Versatz()) {
    init {
        require(versatz.xMm.isFinite() && versatz.yMm.isFinite()) { "Der Versatz muss eine Zahl sein." }
    }
}

/** So steht ein [EingemessenesFormat] in der Datei: der Versatz als zwei Schlüssel, ohne eigene Ebene. */
@Serializable
private data class EingemessenesFormatEntry(
    @Serializable(with = EinzugSerializer::class) val einzug: Einzug,
    @SerialName("versatz-x") val versatzX: Double = 0.0,
    @SerialName("versatz-y") val versatzY: Double = 0.0,
)

private object EingemessenesFormatSerializer : KSerializer<EingemessenesFormat> {
    override val descriptor = EingemessenesFormatEntry.serializer().descriptor

    override fun serialize(encoder: Encoder, value: EingemessenesFormat) =
        encoder.encodeSerializableValue(
            EingemessenesFormatEntry.serializer(),
            EingemessenesFormatEntry(value.einzug, value.versatz.xMm, value.versatz.yMm),
        )

    override fun deserialize(decoder: Decoder): EingemessenesFormat {
        val entry = decoder.decodeSerializableValue(EingemessenesFormatEntry.serializer())
        return EingemessenesFormat(entry.einzug, Versatz(entry.versatzX, entry.versatzY))
    }
}

/** Der Einzug steht in der Datei so, wie er auf der Kommandozeile heißt. */
private object EinzugSerializer : KSerializer<Einzug> {
    override val descriptor = PrimitiveSerialDescriptor("Einzug", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: Einzug) = encoder.encodeString(value.cliName)

    override fun deserialize(decoder: Decoder): Einzug {
        val name = decoder.decodeString()
        return Einzug.ofCliName(name)
            ?: throw SerializationException(
                "Einzug „$name“ gibt es nicht, nur ${Einzug.entries.joinToString { it.cliName }}",
            )
    }
}
