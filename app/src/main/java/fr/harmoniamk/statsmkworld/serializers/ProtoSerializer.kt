package fr.harmoniamk.statsmkworld.serializers

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import com.google.protobuf.InvalidProtocolBufferException
import com.google.protobuf.MessageLite
import java.io.InputStream
import java.io.OutputStream

/** Serializer DataStore générique d'un message Proto : instance par défaut + parseur. */
class ProtoSerializer<T : MessageLite>(
    override val defaultValue: T,
    private val parse: (InputStream) -> T
) : Serializer<T> {

    override suspend fun readFrom(input: InputStream): T {
        try {
            return parse(input)
        } catch (exception: InvalidProtocolBufferException) {
            throw CorruptionException("Cannot read proto.", exception)
        }
    }

    override suspend fun writeTo(t: T, output: OutputStream) = t.writeTo(output)
}
