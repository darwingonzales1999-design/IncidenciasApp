package com.ucenm.incidenciasapp.model;

import com.google.gson.annotations.SerializedName;

public class ImagenBase64Request {

    @SerializedName("nombreArchivo")
    private final String nombreArchivo;

    @SerializedName("imagenBase64")
    private final String imagenBase64;

    public ImagenBase64Request(String nombreArchivo, String imagenBase64) {
        this.nombreArchivo = nombreArchivo;
        this.imagenBase64 = imagenBase64;
    }
}
