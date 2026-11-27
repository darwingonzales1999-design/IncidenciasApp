package com.ucenm.incidenciasapp.ui;


public final class Formato {

    private Formato() {}

    public static String fecha(String iso) {
        if (iso == null) return "";
        if (iso.length() >= 16 && iso.charAt(10) == 'T') {
            return iso.substring(8, 10) + "/" + iso.substring(5, 7) + "/" + iso.substring(0, 4)
                    + " " + iso.substring(11, 16);
        }
        return iso;
    }
}
