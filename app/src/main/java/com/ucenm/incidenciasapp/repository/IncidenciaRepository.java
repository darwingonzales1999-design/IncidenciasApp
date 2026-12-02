package com.ucenm.incidenciasapp.repository;

import com.ucenm.incidenciasapp.api.ApiClient;
import com.ucenm.incidenciasapp.api.IncidenciaApi;
import com.ucenm.incidenciasapp.model.Departamento;
import com.ucenm.incidenciasapp.model.Incidencia;
import com.ucenm.incidenciasapp.model.IncidenciaRequest;
import com.ucenm.incidenciasapp.model.ResultadoPaginado;
import com.ucenm.incidenciasapp.model.ImagenBase64Request;
import okhttp3.MultipartBody;

import java.io.IOException;
import java.util.List;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class IncidenciaRepository {

    private static IncidenciaRepository instancia;

    private final IncidenciaApi api = ApiClient.getApi();
    private List<Departamento> cacheDepartamentos;

    private IncidenciaRepository() {}

    public static synchronized IncidenciaRepository getInstance() {
        if (instancia == null) instancia = new IncidenciaRepository();
        return instancia;
    }

    public Call<ResultadoPaginado<Incidencia>> listar(String search, String estado,
                                                      Integer departamentoId, int pagina, int tamanoPagina,
                                                      ResultCallback<ResultadoPaginado<Incidencia>> callback) {
        String texto = (search == null || search.trim().isEmpty()) ? null : search.trim();
        return ejecutar(api.listar(texto, estado, departamentoId, pagina, tamanoPagina), callback);
    }

    public Call<Incidencia> obtener(int id, ResultCallback<Incidencia> callback) {
        return ejecutar(api.obtener(id), callback);
    }

    public Call<Void> crear(IncidenciaRequest cuerpo, ResultCallback<Void> callback) {
        return ejecutar(api.crear(cuerpo), callback);
    }

    public Call<Void> actualizar(int id, IncidenciaRequest cuerpo, ResultCallback<Void> callback) {
        return ejecutar(api.actualizar(id, cuerpo), callback);
    }

    public Call<Void> eliminar(int id, ResultCallback<Void> callback) {
        return ejecutar(api.eliminar(id), callback);
    }

    public Call<Void> subirImagenBase64(int id, String nombreArchivo, String imagenBase64,
                                        ResultCallback<Void> callback) {
        return ejecutar(api.subirImagenBase64(id, new ImagenBase64Request(nombreArchivo, imagenBase64)),
                callback);
    }

    public Call<Void> subirVideo(int id, MultipartBody.Part archivo, ResultCallback<Void> callback) {
        return ejecutar(api.subirVideo(id, archivo), callback);
    }

    public Call<Void> eliminarImagen(int id, ResultCallback<Void> callback) {
        return ejecutar(api.eliminarImagen(id), callback);
    }

    public Call<Void> eliminarVideo(int id, ResultCallback<Void> callback) {
        return ejecutar(api.eliminarVideo(id), callback);
    }

    public Call<ResponseBody> comprobarVideo(int id, final ResultCallback<Boolean> callback) {
        return ejecutar(api.comprobarVideo(id), new ResultCallback<ResponseBody>() {
            @Override
            public void onSuccess(ResponseBody cuerpo) {
                if (cuerpo != null) cuerpo.close(); // solo importaba el código de respuesta
                callback.onSuccess(true);
            }

            @Override
            public void onError(ApiError error) {
                if (error.getCodigo() == 404) callback.onSuccess(false);
                else callback.onError(error);
            }
        });
    }

    public Call<List<Departamento>> departamentos(boolean forzar,
                                                  final ResultCallback<List<Departamento>> callback) {
        if (!forzar && cacheDepartamentos != null) {
            callback.onSuccess(cacheDepartamentos);
            return null;
        }
        return ejecutar(api.departamentos(), new ResultCallback<List<Departamento>>() {
            @Override
            public void onSuccess(List<Departamento> resultado) {
                cacheDepartamentos = resultado;
                callback.onSuccess(resultado);
            }

            @Override
            public void onError(ApiError error) {
                callback.onError(error);
            }
        });
    }


    private <T> Call<T> ejecutar(Call<T> llamada, final ResultCallback<T> callback) {
        llamada.enqueue(new Callback<T>() {
            @Override
            public void onResponse(Call<T> call, Response<T> respuesta) {
                if (respuesta.isSuccessful()) {
                    callback.onSuccess(respuesta.body());
                } else {
                    callback.onError(ApiError.desdeRespuesta(
                            respuesta.code(), leerCuerpoDeError(respuesta)));
                }
            }

            @Override
            public void onFailure(Call<T> call, Throwable t) {
                if (call.isCanceled()) return;
                callback.onError(ApiError.deRed(t));
            }
        });
        return llamada;
    }

    private static String leerCuerpoDeError(Response<?> respuesta) {
        try {
            ResponseBody cuerpo = respuesta.errorBody();
            return cuerpo != null ? cuerpo.string() : null;
        } catch (IOException e) {
            return null;
        }
    }
}