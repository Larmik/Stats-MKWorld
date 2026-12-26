package fr.harmoniamk.statsmkworld.serializers

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStore
import fr.harmoniamk.statsmkworld.proto.WarProto

val WarSerializer = ProtoSerializer(WarProto.getDefaultInstance(), WarProto::parseFrom)

val Context.warDataStore: DataStore<WarProto> by dataStore(
    fileName = "war.pb",
    serializer = WarSerializer,
    corruptionHandler = ReplaceFileCorruptionHandler { WarSerializer.defaultValue }
)