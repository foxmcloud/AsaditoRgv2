package com.appasadito.AsaditoRg.services;

public final class PresupuestoCreado {
    final int id;
    final String email;
    final String local;
    final double total;

    public PresupuestoCreado(int id, String email, String local, double total) {
        this.id = id;
        this.email = email;
        this.local = local;
        this.total = total;
    }
}
