package com.example.myshop;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface MpesaApi {
    @POST("api/stkpush")
    Call<StkPushResponse> stkPush(@Body StkPushRequest request);
}