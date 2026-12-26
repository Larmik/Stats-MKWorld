
package fr.harmoniamk.statsmkworld.serializers

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStore
import fr.harmoniamk.statsmkworld.proto.MKCTeamProto

val MKCTeamSerializer = ProtoSerializer(MKCTeamProto.getDefaultInstance(), MKCTeamProto::parseFrom)

val Context.mkcTeamDataStore: DataStore<MKCTeamProto> by dataStore(
    fileName = "mkc_team.pb",
    serializer = MKCTeamSerializer,
    corruptionHandler = ReplaceFileCorruptionHandler { MKCTeamSerializer.defaultValue }
)