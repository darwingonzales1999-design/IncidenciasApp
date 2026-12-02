package com.ucenm.incidenciasapp.api;

import com.ucenm.incidenciasapp.model.Departamento;
import com.ucenm.incidenciasapp.model.ImagenBase64Request;
import com.ucenm.incidenciasapp.model.Incidencia;
import com.ucenm.incidenciasapp.model.IncidenciaRequest;
import com.ucenm.incidenciasapp.model.ResultadoPaginado;

import java.util.List;

import okhttp3.MultipartBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Headers;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.Streaming;

public interface IncidenciaApi {

    @GET("api/incidencias")
    Call<ResultadoPaginado<Incidencia>> listar(
            @Query("search") String search,
            @Query("estado") String estado,
            @Query("departamentoId") Integer departamentoId,
            @Query("page") int page,
            @Query("pageSize") int pageSize);

    @GET("api/incidencias/{id}")
    Call<Incidencia> obtener(@Path("id") int id);

    @POST("api/incidencias")
    Call<Void> crear(@Body IncidenciaRequest cuerpo);

    @PUT("api/incidencias/{id}")
    Call<Void> actualizar(@Path("id") int id, @Body IncidenciaRequest cuerpo);

    @DELETE("api/incidencias/{id}")
    Call<Void> eliminar(@Path("id") int id);

    @GET("api/departamentos")
    Call<List<Departamento>> departamentos();

    @PUT("api/incidencias/{id}/imagen-base64")
    Call<Void> subirImagenBase64(@Path("id") int id, @Body ImagenBase64Request cuerpo);

    @Multipart
    @PUT("api/incidencias/{id}/video")
    Call<Void> subirVideo(@Path("id") int id, @Part MultipartBody.Part archivo);

    @DELETE("api/incidencias/{id}/imagen")
    Call<Void> eliminarImagen(@Path("id") int id);

    @DELETE("api/incidencias/{id}/video")
    Call<Void> eliminarVideo(@Path("id") int id);

    @Streaming
    @Headers("Range: bytes=0-0")
    @GET("api/incidencias/{id}/video")
    Call<ResponseBody> comprobarVideo(@Path("id") int id);
}