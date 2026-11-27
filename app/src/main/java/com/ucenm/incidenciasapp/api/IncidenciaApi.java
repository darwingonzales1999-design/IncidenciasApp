package com.ucenm.incidenciasapp.api;

import com.ucenm.incidenciasapp.model.Departamento;
import com.ucenm.incidenciasapp.model.Incidencia;
import com.ucenm.incidenciasapp.model.IncidenciaRequest;
import com.ucenm.incidenciasapp.model.ResultadoPaginado;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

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
}
