package com.example.canteen.respositories

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.canteen.models.User
import com.example.canteen.network.ApiClient
import com.example.canteen.network.UserApiService
import com.example.canteen.responses.BaseResponse
import com.example.canteen.utilities.showLog
import com.example.canteen.utilities.showToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.http.Body

class UserRepository {

    private val userApiService = ApiClient.getRetrofit()?.create(UserApiService::class.java)!!
    private var _userLiveData: MutableLiveData<User> = MutableLiveData()
    val userLiveData: LiveData<User> get() = _userLiveData
    private val _userLoadError = MutableLiveData<String?>()
    val userLoadError: LiveData<String?> get() = _userLoadError
    private val _userListLiveData = MutableLiveData<List<User>>()
    val userListLiveData: LiveData<List<User>> get() = _userListLiveData


    fun getUserById(userId: String) {
        _userLoadError.value = null
        userApiService.getUerById(userId).enqueue(object : Callback<BaseResponse<User>> {
            override fun onResponse(
                call: Call<BaseResponse<User>>,
                response: Response<BaseResponse<User>>
            ) {
                val body = response.body()
                if (!response.isSuccessful || body == null) {
                    _userLoadError.value = "Failed to load profile (HTTP ${response.code()})"
                    return
                }
                if (body.code == -1 || body.data == null) {
                    val msg = body.msg.ifBlank { "User does not exist" }
                    _userLoadError.value = msg
                    msg.showToast()
                    return
                }
                _userLoadError.value = null
                _userLiveData.value = body.data
            }

            override fun onFailure(call: Call<BaseResponse<User>>, t: Throwable) {
                val msg = t.message ?: "Network error loading profile"
                _userLoadError.value = msg
                msg.showToast()
            }
        })
    }

    fun getAllUsers() {
        userApiService.getAllUsers().enqueue(object : Callback<BaseResponse<List<User>>> {
            override fun onResponse(
                call: Call<BaseResponse<List<User>>>,
                response: Response<BaseResponse<List<User>>>
            ) {
                if (response.isSuccessful && response.body() != null) {
                    _userListLiveData.value = response.body()?.data ?: emptyList()
                } else {
                    _userListLiveData.value = emptyList()
                }
            }

            override fun onFailure(call: Call<BaseResponse<List<User>>>, t: Throwable) {
                t.message?.showToast()
                _userListLiveData.value = emptyList()
            }
        })
    }

    suspend fun updateUser(user: User): BaseResponse<String>? {
        return withContext(Dispatchers.IO) {
            val result = userApiService.updateUser(user)
            if (result.isSuccessful) {
                return@withContext result.body()
            } else {
                val errorMessage = "出错了，状态码：${result.code()},信息：${result.message()}"
                throw Exception(errorMessage)
            }
        }
    }

    suspend fun deleteUser(id: String): BaseResponse<String>? {
        return withContext(Dispatchers.IO) {
            val result = userApiService.deleteUser(id)
            if (result.isSuccessful) {
                return@withContext result.body()
            } else {
                val errorMessage = "出错了，状态码：${result.code()},信息：${result.message()}"
                throw Exception(errorMessage)
            }
        }
    }
}
