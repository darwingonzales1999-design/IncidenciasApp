package com.ucenm.incidenciasapp.api;

import com.ucenm.incidenciasapp.BuildConfig;

import java.util.concurrent.TimeUnit;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class ApiClient {

    private static IncidenciaApi api;

    private ApiClient() {}

    public static synchronized IncidenciaApi getApi() {
        if (api == null) {
            final HttpLoggingInterceptor logCuerpo = new HttpLoggingInterceptor();
            final HttpLoggingInterceptor logCabeceras = new HttpLoggingInterceptor();
            logCuerpo.setLevel(BuildConfig.DEBUG
                    ? HttpLoggingInterceptor.Level.BODY : HttpLoggingInterceptor.Level.NONE);
            logCabeceras.setLevel(BuildConfig.DEBUG
                    ? HttpLoggingInterceptor.Level.HEADERS : HttpLoggingInterceptor.Level.NONE);

            Interceptor registro = chain -> {
                String ruta = chain.request().url().encodedPath();
                boolean multimedia = ruta.endsWith("/imagen-base64")
                        || ruta.endsWith("/video") || ruta.endsWith("/imagen");
                return (multimedia ? logCabeceras : logCuerpo).intercept(chain);
            };

            OkHttpClient client = new OkHttpClient.Builder()
                    .addInterceptor(registro)
                    .connectTimeout(10, TimeUnit.SECONDS)
                    .readTimeout(60, TimeUnit.SECONDS)
                    .writeTimeout(120, TimeUnit.SECONDS)
                    .build();

            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl(BuildConfig.BASE_URL)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();

            api = retrofit.create(IncidenciaApi.class);
        }
        return api;
    }
}