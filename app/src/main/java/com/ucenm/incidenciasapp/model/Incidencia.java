package com.ucenm.incidenciasapp.model;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

public class Incidencia implements Serializable {

    @SerializedName("id")
    private int id;

    @SerializedName("titulo")
    private String titulo;

    @SerializedName("descripcion")
    private String descripcion;

    /** Abierta, EnProceso o Cerrada. */
    @SerializedName("estado")
    private String estado;

    @SerializedName("fechaReporte")
    private String fechaReporte;

    @SerializedName("departamentoId")
    private int departamentoId;

    @SerializedName("departamentoNombre")
    private String departamentoNombre;

    public int getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getDescripcion() { return descripcion; }
    public String getEstado() { return estado; }
    public String getFechaReporte() { return fechaReporte; }
    public int getDepartamentoId() { return departamentoId; }
    public String getDepartamentoNombre() { return departamentoNombre; }
}
