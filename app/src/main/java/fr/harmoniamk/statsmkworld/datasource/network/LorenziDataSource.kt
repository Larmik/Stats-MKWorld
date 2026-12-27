package fr.harmoniamk.statsmkworld.datasource.network

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.api.LorenziApi
import fr.harmoniamk.statsmkworld.api.RetrofitUtils
import fr.harmoniamk.statsmkworld.model.network.NetworkResponse
import fr.harmoniamk.statsmkworld.model.network.lorenzi.LorenziTableRequest
import okhttp3.ResponseBody
import javax.inject.Inject
import javax.inject.Singleton

interface LorenziDataSourceInterface {
    suspend fun getTable(request: LorenziTableRequest): NetworkResponse<ResponseBody>
}

@Module
@InstallIn(SingletonComponent::class)
interface LorenziDataSourceModule {
    @Binds
    @Singleton
    fun bind(impl: LorenziDataSource): LorenziDataSourceInterface
}

class LorenziDataSource @Inject constructor() : LorenziDataSourceInterface {

    override suspend fun getTable(request: LorenziTableRequest): NetworkResponse<ResponseBody> =
        RetrofitUtils.createRetrofit(LorenziApi::class.java, LorenziApi.BASE_URL, timeout = 30).getTable(request)
}
