package com.rotacerta.model;

// Bairros principais de Vitoria da Conquista - BA com CEP base e distancia media aproximada
public enum BairroConquista {
    CENTRO("Centro", "45000-000", 1.5),
    CANDEIAS("Candeias", "45028-000", 3.5),
    RECREIO("Recreio", "45020-000", 2.0),
    BRASIL("Bairro Brasil", "45051-000", 3.0),
    PATAGONIA("Patagônia", "45065-000", 4.5),
    BOA_VISTA("Boa Vista", "45026-000", 4.0),
    FELICIA("Felícia", "45055-000", 4.5),
    ALTO_MARON("Alto Maron", "45045-000", 2.5),
    PRIMAVERA("Primavera", "45030-000", 3.5),
    UNIVERSIDADE("Universidade / UESB", "45031-000", 5.5),
    JUREMA("Jurema", "45023-000", 2.5),
    URBIS_VI("Urbis VI", "45038-000", 6.0),
    IBIRAPUERA("Ibirapuera", "45075-000", 4.0),
    LAGOA_DAS_BATEIAS("Lagoa das Bateias", "45053-000", 4.5),
    GUARANI("Guarani", "45010-000", 2.5),
    SAO_VICENTE("São Vicente", "45000-000", 1.5);

    private String nome, cepBase;
    private double distanciaMediaKm;

    BairroConquista(String nome, String cepBase, double distanciaMediaKm) {
        this.nome = nome;
        this.cepBase = cepBase;
        this.distanciaMediaKm = distanciaMediaKm;
    }

    public String getNome() {
        return nome;
    }

    public String getCepBase() {
        return cepBase;
    }

    public double getDistanciaMediaKm() {
        return distanciaMediaKm;
    }

    @Override
    public String toString() {
        return nome + " (CEP " + cepBase + ")";
    }
}
