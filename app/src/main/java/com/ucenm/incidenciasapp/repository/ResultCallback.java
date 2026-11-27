package com.ucenm.incidenciasapp.repository;

public interface ResultCallback<T> {
    void onSuccess(T resultado);

    void onError(ApiError error);
}
