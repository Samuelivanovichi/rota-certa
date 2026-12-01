package com.rotacerta.service;

import com.rotacerta.algorithm.GrafoConquista;
import com.rotacerta.model.Aresta;
import com.rotacerta.model.PontoMapa;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Locale;
import java.util.zip.GZIPInputStream;

// Carrega o mapa de Vitoria da Conquista salvo no arquivo compactado do projeto
public class MapaConquistaData {

    public enum TipoArea {
        WATER, PARK, STREAM
    }

    public static class AreaMapa {
        private TipoArea tipo;
        private String nome;
        private double[] latLon;

        public AreaMapa(TipoArea tipo, String nome, double[] latLon) {
            this.tipo = tipo;
            this.nome = nome;
            this.latLon = latLon;
        }

        public TipoArea getTipo() {
            return tipo;
        }

        public String getNome() {
            return nome;
        }

        public double[] getLatLon() {
            return latLon;
        }
    }

    private static final String ARQUIVO_MAPA = "/com/rotacerta/data/vca_mapa.txt.gz";
    // Deixa os 34 pontos principais dos bairros e escolhe no maximo 16 cruzamentos extras
    private static final int MAX_PONTOS_EXTRAS = 16;
    private static final double DISTANCIA_MINIMA_ENTRE_PONTOS_KM = 0.55;

    private static GrafoConquista grafo = new GrafoConquista();
    private static ArrayList<PontoMapa> pontosPrincipais = new ArrayList<>();
    private static ArrayList<PontoMapa> pontosEntrega = new ArrayList<>();
    private static ArrayList<AreaMapa> areasMapa = new ArrayList<>();

    static {
        carregarArquivoMapa();
        selecionarPontosDeEntrega();
    }

    private MapaConquistaData() {
    }

    public static GrafoConquista getGrafo() {
        return grafo;
    }

    public static ArrayList<PontoMapa> getPontosPrincipais() {
        return new ArrayList<>(pontosPrincipais);
    }

    public static ArrayList<PontoMapa> getPontosOrdenados() {
        return new ArrayList<>(pontosEntrega);
    }

    public static ArrayList<AreaMapa> getAreasMapa() {
        return new ArrayList<>(areasMapa);
    }

    public static PontoMapa buscarPorId(int id) {
        return grafo.getPonto(id);
    }

    public static PontoMapa buscarPorIdObrigatorio(int id) {
        return grafo.getPontoObrigatorio(id);
    }

    // Filtra pontos por nome, bairro ou cep digitado pelo usuario
    public static ArrayList<PontoMapa> buscarPontos(String termo) {
        if (termo == null || termo.isBlank()) {
            return getPontosOrdenados();
        }
        String busca = limparTexto(termo);
        String digitos = termo.replaceAll("\\D", "");

        ArrayList<PontoMapa> resultado = new ArrayList<>();
        for (PontoMapa ponto : pontosEntrega) {
            boolean bateNome = limparTexto(ponto.getNome()).contains(busca)
                    || limparTexto(ponto.getBairro()).contains(busca)
                    || limparTexto(ponto.getCep()).contains(busca);
            boolean bateCep = !digitos.isEmpty() && ponto.getCep().replace("-", "").contains(digitos);
            if (bateNome || bateCep) {
                resultado.add(ponto);
            }
        }
        return resultado;
    }

    public static PontoMapa buscarPontoMaisProximo(double lat, double lon) {
        PontoMapa alvo = new PontoMapa(-1, "", "", lat, lon);
        PontoMapa melhor = pontosEntrega.get(0);
        double menorDistancia = Double.MAX_VALUE;

        for (PontoMapa ponto : pontosEntrega) {
            double dist = GrafoConquista.calcularHaversineKm(alvo, ponto);
            if (dist < menorDistancia) {
                menorDistancia = dist;
                melhor = ponto;
            }
        }
        return melhor;
    }

    private static void carregarArquivoMapa() {
        InputStream stream = MapaConquistaData.class.getResourceAsStream(ARQUIVO_MAPA);
        if (stream == null) {
            throw new IllegalStateException("Arquivo do mapa nao encontrado: " + ARQUIVO_MAPA);
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new GZIPInputStream(stream), StandardCharsets.UTF_8))) {
            String linha;
            while ((linha = reader.readLine()) != null) {
                if (linha.isBlank()) {
                    continue;
                }
                if (linha.startsWith("N|")) {
                    lerNo(linha);
                } else if (linha.startsWith("E|")) {
                    lerAresta(linha);
                } else if (linha.startsWith("A|")) {
                    lerArea(linha);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Erro ao carregar mapa de Vitoria da Conquista", e);
        }
    }

    // Seleciona os bairros principais e mais alguns cruzamentos bem espacados pela cidade
    private static void selecionarPontosDeEntrega() {
        ordenarPontosPorNome(pontosPrincipais);
        pontosEntrega.addAll(pontosPrincipais);

        ArrayList<PontoMapa> todosNos = grafo.getPontos();
        ordenarPontosPorId(todosNos);

        int extrasAdicionados = 0;
        for (PontoMapa no : todosNos) {
            if (no.getId() < 100) {
                continue;
            }
            if (extrasAdicionados >= MAX_PONTOS_EXTRAS) {
                break;
            }

            ArrayList<Aresta> ruas = no.getRuas();
            if (ruas.size() < 3) {
                continue;
            }

            String rua1 = null;
            String rua2 = null;
            boolean viaPrincipal = false;
            for (Aresta a : ruas) {
                String via = a.getNomeVia();
                if (via == null || via.isBlank() || via.equals("Rua local")) {
                    continue;
                }
                if (a.getNivelVia() <= 2) {
                    viaPrincipal = true;
                }
                if (rua1 == null) {
                    rua1 = via;
                } else if (!via.equals(rua1) && rua2 == null) {
                    rua2 = via;
                }
            }
            if (!viaPrincipal || rua1 == null || rua2 == null) {
                continue;
            }

            // Evita colocar dois pontos colados um no outro
            boolean muitoPerto = false;
            for (PontoMapa existente : pontosEntrega) {
                if (GrafoConquista.calcularHaversineKm(existente, no) < DISTANCIA_MINIMA_ENTRE_PONTOS_KM) {
                    muitoPerto = true;
                    break;
                }
            }
            if (muitoPerto) {
                continue;
            }

            PontoMapa bairroMaisProximo = acharBairroProximo(no);
            String nomePonto = rua1 + " x " + rua2;
            String cep = montarCep(bairroMaisProximo.getId(), no.getLat(), no.getLon());

            no.setNome(nomePonto);
            no.setBairro(bairroMaisProximo.getBairro());
            no.setCep(cep);
            pontosEntrega.add(no);
            extrasAdicionados++;
        }
    }

    private static void ordenarPontosPorNome(ArrayList<PontoMapa> lista) {
        for (int i = 0; i < lista.size() - 1; i++) {
            for (int j = i + 1; j < lista.size(); j++) {
                if (lista.get(i).getNome().compareTo(lista.get(j).getNome()) > 0) {
                    PontoMapa aux = lista.get(i);
                    lista.set(i, lista.get(j));
                    lista.set(j, aux);
                }
            }
        }
    }

    private static void ordenarPontosPorId(ArrayList<PontoMapa> lista) {
        for (int i = 0; i < lista.size() - 1; i++) {
            for (int j = i + 1; j < lista.size(); j++) {
                if (lista.get(i).getId() > lista.get(j).getId()) {
                    PontoMapa aux = lista.get(i);
                    lista.set(i, lista.get(j));
                    lista.set(j, aux);
                }
            }
        }
    }

    private static PontoMapa acharBairroProximo(PontoMapa alvo) {
        PontoMapa melhor = pontosPrincipais.get(0);
        double menor = Double.MAX_VALUE;
        for (PontoMapa p : pontosPrincipais) {
            double d = GrafoConquista.calcularHaversineKm(alvo, p);
            if (d < menor) {
                menor = d;
                melhor = p;
            }
        }
        return melhor;
    }

    private static String getPrefixoCep(int bairroId) {
        switch (bairroId) {
            case 2:
            case 3:
            case 5:
                return "45028";
            case 4:
            case 28:
                return "45031";
            case 6:
            case 7:
                return "45020";
            case 8:
            case 11:
                return "45026";
            case 9:
            case 10:
            case 34:
                return "45055";
            case 12:
            case 29:
                return "45038";
            case 13:
                return "45030";
            case 14:
                return "45045";
            case 15:
                return "45010";
            case 16:
            case 17:
                return "45051";
            case 18:
            case 20:
                return "45075";
            case 19:
                return "45065";
            case 21:
                return "45066";
            case 22:
                return "45023";
            case 23:
                return "45053";
            case 24:
                return "45050";
            case 25:
                return "45077";
            case 26:
                return "45078";
            case 27:
                return "45088";
            case 31:
            case 32:
                return "45003";
            default:
                return "45000";
        }
    }

    private static String montarCep(int bairroId, double lat, double lon) {
        String prefixo = getPrefixoCep(bairroId);
        long codigo = Math.abs(Math.round(lat * 100000.0) * 31L + Math.round(lon * 100000.0));
        int sufixo = (int) (codigo % 900L) + 100;
        return prefixo + "-" + String.format("%03d", sufixo);
    }

    private static void lerNo(String linha) {
        String[] partes = linha.split("\\|", 7);
        int id = Integer.parseInt(partes[1]);
        boolean principal = "1".equals(partes[2]);
        double lat = Double.parseDouble(partes[3]);
        double lon = Double.parseDouble(partes[4]);
        String nome = partes[5];
        String bairro = partes[6];
        String cep = montarCep(id, lat, lon);

        PontoMapa ponto = new PontoMapa(id, nome, bairro, lat, lon, cep);
        grafo.adicionarPonto(ponto);
        if (principal) {
            pontosPrincipais.add(ponto);
        }
    }

    private static void lerAresta(String linha) {
        String[] partes = linha.split("\\|", 7);
        int u = Integer.parseInt(partes[1]);
        int v = Integer.parseInt(partes[2]);
        double distKm = Double.parseDouble(partes[3]);
        int nivel = Integer.parseInt(partes[4]);
        String nomeVia = partes[5];
        double[] geom = lerCoordenadas(partes[6]);
        grafo.adicionarArestaBidirecional(u, v, distKm, nomeVia, nivel, geom);
    }

    private static void lerArea(String linha) {
        String[] partes = linha.split("\\|", 4);
        TipoArea tipo = TipoArea.valueOf(partes[1]);
        String nome = partes[2];
        double[] geom = lerCoordenadas(partes[3]);
        if (geom.length >= 4) {
            areasMapa.add(new AreaMapa(tipo, nome, geom));
        }
    }

    private static double[] lerCoordenadas(String texto) {
        if (texto == null || texto.isBlank()) {
            return new double[0];
        }
        String[] pares = texto.split(";");
        double[] coords = new double[pares.length * 2];
        int i = 0;
        for (String par : pares) {
            int virgula = par.indexOf(',');
            if (virgula > 0) {
                coords[i++] = Double.parseDouble(par.substring(0, virgula));
                coords[i++] = Double.parseDouble(par.substring(virgula + 1));
            }
        }
        if (i == coords.length) {
            return coords;
        }
        double[] resultado = new double[i];
        System.arraycopy(coords, 0, resultado, 0, i);
        return resultado;
    }

    private static String limparTexto(String texto) {
        String semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD);
        return semAcento.replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }
}
