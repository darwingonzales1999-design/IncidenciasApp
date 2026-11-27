package com.ucenm.incidenciasapp.model;

import com.google.gson.annotations.SerializedName;

public class IncidenciaRequest {

    @SerializedName("titulo")
    private final String titulo;

    @SerializedName("descripcion")
    private final String descripcion;

    @SerializedName("departamentoId")
    private final int departamentoId;

    @SerializedName("estado")
    private final String estado;

    public IncidenciaRequest(String titulo, String descripcion, int departamentoId, String estado) {
        this.titulo = titulo;
        this.descripcion = descripcion;
        this.departamentoId = departamentoId;
        this.estado = estado;
    }
}
