package com.ucenm.incidenciasapp.ui;

import android.content.ContentResolver;
import android.content.res.AssetFileDescriptor;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.webkit.MimeTypeMap;

import com.ucenm.incidenciasapp.api.ProgresoRequestBody;

import okhttp3.MediaType;
import okhttp3.MultipartBody;

public final class Archivos {

    private Archivos() {}

    public static MultipartBody.Part parteDeVideo(ContentResolver resolver, Uri uri,
                                                  ProgresoRequestBody.Listener listener) {
        String mime = resolver.getType(uri);
        if (mime == null || mime.isEmpty()) mime = "video/mp4";

        String nombre = nombre(resolver, uri);
        if (!nombre.contains(".")) {
            String extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime);
            nombre += "." + (extension != null ? extension : "mp4");
        }

        ProgresoRequestBody cuerpo = new ProgresoRequestBody(
                resolver, uri, MediaType.parse(mime), tamano(resolver, uri), listener);
        return MultipartBody.Part.createFormData("archivo", nombre, cuerpo);
    }

    public static String nombre(ContentResolver resolver, Uri uri) {
        try (Cursor c = resolver.query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int columna = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (columna >= 0 && !c.isNull(columna)) return c.getString(columna);
            }
        } catch (RuntimeException ignorada) {
            // Se usa el nombre de respaldo.
        }
        String ultimo = uri.getLastPathSegment();
        return ultimo != null ? ultimo : "video";
    }

    public static long tamano(ContentResolver resolver, Uri uri) {
        try (Cursor c = resolver.query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int columna = c.getColumnIndex(OpenableColumns.SIZE);
                if (columna >= 0 && !c.isNull(columna)) return c.getLong(columna);
            }
        } catch (RuntimeException ignorada) {
        }
        try (AssetFileDescriptor afd = resolver.openAssetFileDescriptor(uri, "r")) {
            if (afd != null) return afd.getLength();
        } catch (Exception ignorada) {
        }
        return -1;
    }
}
