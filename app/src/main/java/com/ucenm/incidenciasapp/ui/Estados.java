package com.ucenm.incidenciasapp.ui;

import android.graphics.Color;

public final class Estados {

    public static final String[] VALORES = {"Abierta", "EnProceso", "Cerrada"};
    public static final String[] ETIQUETAS = {"Abierta", "En proceso", "Cerrada"};

    private Estados() {}

    public static String etiqueta(String valor) {
        for (int i = 0; i < VALORES.length; i++) {
            if (VALORES[i].equalsIgnoreCase(valor)) return ETIQUETAS[i];
        }
        return valor == null ? "" : valor;
    }

    public static int indice(String valor) {
        for (int i = 0; i < VALORES.length; i++) {
            if (VALORES[i].equalsIgnoreCase(valor)) return i;
        }
        return 0;
    }

    public static int color(String valor) {
        if ("EnProceso".equalsIgnoreCase(valor)) return Color.parseColor("#EF6C00");
        if ("Cerrada".equalsIgnoreCase(valor)) return Color.parseColor("#2E7D32");
        return Color.parseColor("#C62828"); // Abierta
    }
}
