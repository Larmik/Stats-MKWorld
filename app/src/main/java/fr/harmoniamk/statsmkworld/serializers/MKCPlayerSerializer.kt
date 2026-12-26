package fr.harmoniamk.statsmkworld.serializers

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStore
import fr.harmoniamk.statsmkworld.proto.MKCPlayerProto

val MKCPlayerSerializer = ProtoSerializer(MKCPlayerProto.getDefaultInstance(), MKCPlayerProto::parseFrom)

val Context.mkcPlayerDataStore: DataStore<MKCPlayerProto> by dataStore(
    fileName = "mkc_player.pb",
    serializer = MKCPlayerSerializer,
    corruptionHandler = ReplaceFileCorruptionHandler { MKCPlayerSerializer.defaultValue }
)
