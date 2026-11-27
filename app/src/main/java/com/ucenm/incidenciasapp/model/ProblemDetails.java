package com.ucenm.incidenciasapp.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;
import java.util.Map;

public class ProblemDetails {

    @SerializedName("title")
    private String title;

    @SerializedName("status")
    private Integer status;

    @SerializedName("detail")
    private String detail;

    @SerializedName("errors")
    private Map<String, List<String>> errors;

    public String mensaje() {
        if (errors != null && !errors.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (List<String> lista : errors.values()) {
                if (lista == null) continue;
                for (String m : lista) {
                    if (sb.length() > 0) sb.append("\n");
                    sb.append("• ").append(m);
                }
            }
            if (sb.length() > 0) return sb.toString();
        }
        if (detail != null && !detail.trim().isEmpty()) return detail;
        return null;
    }
}
