package com.example.myshop;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitClient {

    // Emulator -> http://10.0.2.2:3000/   |  Real device -> http://<your-pc-lan-ip>:3000/
    private static final String BASE_URL = "https://mpesa-daraja-backend-ak1u.onrender.com/";

    private static Retrofit retrofit;

    public static Retrofit getInstance() {
        if (retrofit == null) {
            retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit;
    }
}
