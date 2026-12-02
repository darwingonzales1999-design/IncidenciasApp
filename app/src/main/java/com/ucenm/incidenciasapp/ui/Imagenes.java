package com.ucenm.incidenciasapp.ui;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

public final class Imagenes {

    private static final int LADO_MAXIMO = 1280;            // píxeles del lado más largo
    private static final int PESO_MAXIMO = 4 * 1024 * 1024; // la API acepta 5 MB: dejamos margen

    private Imagenes() {}

    public static byte[] prepararJpeg(ContentResolver resolver, Uri uri) throws IOException {
        BitmapFactory.Options medidas = new BitmapFactory.Options();
        medidas.inJustDecodeBounds = true;
        try (InputStream entrada = resolver.openInputStream(uri)) {
            if (entrada == null) throw new IOException("No se pudo abrir la imagen");
            BitmapFactory.decodeStream(entrada, null, medidas);
        }
        if (medidas.outWidth <= 0 || medidas.outHeight <= 0) {
            throw new IOException("El archivo no es una imagen válida");
        }

        BitmapFactory.Options opciones = new BitmapFactory.Options();
        opciones.inSampleSize = calcularMuestreo(medidas.outWidth, medidas.outHeight);
        Bitmap original;
        try (InputStream entrada = resolver.openInputStream(uri)) {
            original = BitmapFactory.decodeStream(entrada, null, opciones);
        }
        if (original == null) throw new IOException("No se pudo decodificar la imagen");

        float escala = Math.min(1f,
                (float) LADO_MAXIMO / Math.max(original.getWidth(), original.getHeight()));
        Matrix matriz = new Matrix();
        matriz.postScale(escala, escala);
        int rotacion = leerRotacion(resolver, uri);
        if (rotacion != 0) matriz.postRotate(rotacion);
        Bitmap listo = Bitmap.createBitmap(original, 0, 0,
                original.getWidth(), original.getHeight(), matriz, true);

        if (listo.hasAlpha()) {
            Bitmap sobreBlanco = Bitmap.createBitmap(
                    listo.getWidth(), listo.getHeight(), Bitmap.Config.ARGB_8888);
            Canvas lienzo = new Canvas(sobreBlanco);
            lienzo.drawColor(Color.WHITE);
            lienzo.drawBitmap(listo, 0, 0, null);
            listo = sobreBlanco;
        }

        int calidad = 85;
        byte[] datos;
        do {
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            listo.compress(Bitmap.CompressFormat.JPEG, calidad, salida);
            datos = salida.toByteArray();
            calidad -= 15;
        } while (datos.length > PESO_MAXIMO && calidad >= 25);
        return datos;
    }

    private static int calcularMuestreo(int ancho, int alto) {
        int muestreo = 1;
        while (ancho / (muestreo * 2) >= LADO_MAXIMO || alto / (muestreo * 2) >= LADO_MAXIMO) {
            muestreo *= 2;
        }
        return muestreo;
    }

    private static int leerRotacion(ContentResolver resolver, Uri uri) {
        try (InputStream entrada = resolver.openInputStream(uri)) {
            if (entrada == null) return 0;
            int orientacion = new ExifInterface(entrada).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            switch (orientacion) {
                case ExifInterface.ORIENTATION_ROTATE_90: return 90;
                case ExifInterface.ORIENTATION_ROTATE_180: return 180;
                case ExifInterface.ORIENTATION_ROTATE_270: return 270;
                default: return 0;
            }
        } catch (IOException e) {
            return 0;
        }
    }
}
