package com.ucenm.incidenciasapp.repository;

import com.google.gson.Gson;
import com.ucenm.incidenciasapp.model.ProblemDetails;

import java.io.IOException;
import java.net.SocketTimeoutException;

public class ApiError {

    public enum Tipo {
        SIN_CONEXION,
        DATOS_INVALIDOS,   // 400
        NO_ENCONTRADO,     // 404
        CONFLICTO,         // 409
        SERVIDOR,          // 5xx
        ARCHIVO_GRANDE,    // 413
        FORMATO_NO_PERMITIDO, // 415
        DESCONOCIDO
    }

    private final Tipo tipo;
    private final int codigo;
    private final String mensaje;

    private ApiError(Tipo tipo, int codigo, String mensaje) {
        this.tipo = tipo;
        this.codigo = codigo;
        this.mensaje = mensaje;
    }

    public Tipo getTipo() { return tipo; }
    public int getCodigo() { return codigo; }
    public String getMensaje() { return mensaje; }


    public String getTitulo() {
        switch (tipo) {
            case SIN_CONEXION: return "Sin conexión";
            case DATOS_INVALIDOS: return "Datos no válidos";
            case NO_ENCONTRADO: return "No encontrado";
            case CONFLICTO: return "Registro duplicado";
            case ARCHIVO_GRANDE: return "Archivo demasiado grande";
            case FORMATO_NO_PERMITIDO: return "Formato no permitido";
            case SERVIDOR: return "Error del servidor";
            default: return "Error";
        }
    }

    public boolean permiteReintento() {
        return tipo == Tipo.SIN_CONEXION || tipo == Tipo.SERVIDOR;
    }


    public static ApiError desdeRespuesta(int codigo, String cuerpo) {
        String detalle = null;
        if (cuerpo != null && !cuerpo.trim().isEmpty()) {
            try {
                ProblemDetails pd = new Gson().fromJson(cuerpo, ProblemDetails.class);
                if (pd != null) detalle = pd.mensaje();
            } catch (Exception ignorada) {

            }
        }

        switch (codigo) {
            case 400:
                return new ApiError(Tipo.DATOS_INVALIDOS, codigo,
                        detalle != null ? detalle : "Los datos enviados no son válidos.");
            case 404:
                return new ApiError(Tipo.NO_ENCONTRADO, codigo,
                        "El registro no existe o ya fue eliminado.");
            case 409:
                return new ApiError(Tipo.CONFLICTO, codigo,
                        detalle != null ? detalle
                                : "Ya existe un registro con esos datos.");
            case 413:
                return new ApiError(Tipo.ARCHIVO_GRANDE, codigo,
                        detalle != null ? detalle
                                : "El archivo es demasiado grande. La imagen puede pesar hasta 5 MB y el video hasta 30 MB.");
            case 415:
                return new ApiError(Tipo.FORMATO_NO_PERMITIDO, codigo,
                        detalle != null ? detalle
                                : "Formato no permitido. Imagen: JPG, PNG o WebP. Video: MP4.");
            default:
                if (codigo >= 500) {
                    return new ApiError(Tipo.SERVIDOR, codigo,
                            "El servidor tuvo un problema. Intenta de nuevo en unos minutos.");
                }
                return new ApiError(Tipo.DESCONOCIDO, codigo,
                        "Ocurrió un error inesperado (código " + codigo + ").");
        }
    }

    public static ApiError deRed(Throwable t) {
        if (t instanceof SocketTimeoutException) {
            return new ApiError(Tipo.SIN_CONEXION, 0,
                    "El servidor tardó demasiado en responder. Revisa que la API esté en ejecución.");
        }
        if (t instanceof IOException) {
            return new ApiError(Tipo.SIN_CONEXION, 0,
                    "No se pudo conectar con el servidor. Revisa la conexión y que la API esté en ejecución.");
        }
        return new ApiError(Tipo.DESCONOCIDO, 0,
                "No se pudo interpretar la respuesta del servidor.");
    }
}
