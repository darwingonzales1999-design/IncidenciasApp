package com.ucenm.incidenciasapp.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class ResultadoPaginado<T> {

    @SerializedName("items")
    private List<T> items;

    @SerializedName("total")
    private int total;

    @SerializedName("page")
    private int page;

    @SerializedName("pageSize")
    private int pageSize;

    public List<T> getItems() { return items; }
    public int getTotal() { return total; }
    public int getPage() { return page; }
    public int getPageSize() { return pageSize; }
}