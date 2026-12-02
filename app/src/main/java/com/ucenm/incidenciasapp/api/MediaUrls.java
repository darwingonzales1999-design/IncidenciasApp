package com.ucenm.incidenciasapp.api;

import com.bumptech.glide.signature.ObjectKey;
import com.ucenm.incidenciasapp.BuildConfig;


public final class MediaUrls {

    private static volatile long version = System.currentTimeMillis();

    private MediaUrls() {}

    public static String imagen(int id) {
        return BuildConfig.BASE_URL + "api/incidencias/" + id + "/imagen";
    }

    public static String video(int id) {
        return BuildConfig.BASE_URL + "api/incidencias/" + id + "/video?v=" + version;
    }

    public static ObjectKey firma() {
        return new ObjectKey(version);
    }

    public static void invalidar() {
        version = System.currentTimeMillis();
    }
}