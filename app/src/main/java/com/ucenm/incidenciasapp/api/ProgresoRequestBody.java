package com.ucenm.incidenciasapp.api;

import android.content.ContentResolver;
import android.net.Uri;

import java.io.IOException;
import java.io.InputStream;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import okio.BufferedSink;


public class ProgresoRequestBody extends RequestBody {

    public interface Listener {
        void alAvanzar(int porcentaje);
    }

    private final ContentResolver resolver;
    private final Uri uri;
    private final MediaType tipo;
    private final long tamano;
    private final Listener listener;

    public ProgresoRequestBody(ContentResolver resolver, Uri uri, MediaType tipo,
                               long tamano, Listener listener) {
        this.resolver = resolver;
        this.uri = uri;
        this.tipo = tipo;
        this.tamano = tamano;
        this.listener = listener;
    }

    @Override
    public MediaType contentType() {
        return tipo;
    }

    @Override
    public long contentLength() {
        return tamano;
    }

    @Override
    public void writeTo(BufferedSink sink) throws IOException {
        byte[] buffer = new byte[16 * 1024];
        long enviados = 0;
        int ultimo = -1;
        try (InputStream entrada = resolver.openInputStream(uri)) {
            if (entrada == null) throw new IOException("No se pudo abrir el archivo");
            int leidos;
            while ((leidos = entrada.read(buffer)) != -1) {
                sink.write(buffer, 0, leidos);
                enviados += leidos;
                if (tamano > 0 && listener != null) {
                    int porcentaje = (int) (enviados * 100 / tamano);
                    if (porcentaje != ultimo) {
                        ultimo = porcentaje;
                        listener.alAvanzar(porcentaje);
                    }
                }
            }
        }
    }
}
