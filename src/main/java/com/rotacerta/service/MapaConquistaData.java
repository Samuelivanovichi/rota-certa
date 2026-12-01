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
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.zip.GZIPInputStream;

/**
 * Carrega o mapa de Vitória da Conquista (BA) salvo localmente em recurso compactado.
 * A malha completa tem as ruas reais da cidade para desenhar e calcular caminhos no A*,
 * e os pontos de entrega selecionam os principais polos e cruzamentos bem distribuídos pela cidade.
 */
public final class MapaConquistaData {

    public enum TipoArea {
        WATER, PARK, STREAM
    }

    public static class AreaMapa {
        private final TipoArea tipo;
        private final String nome;
        private final double[] latLon;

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
    private static final int MAX_PONTOS_EXTRAS = 140;
    private static final double DISTANCIA_MINIMA_ENTRE_PONTOS_KM = 0.28;

    private static final Map<Integer, String> PREFIXOS_CEP = new HashMap<>();

    static {
        PREFIXOS_CEP.put(1, "45000");
        PREFIXOS_CEP.put(2, "45028");
        PREFIXOS_CEP.put(3, "45028");
        PREFIXOS_CEP.put(4, "45031");
        PREFIXOS_CEP.put(5, "45028");
        PREFIXOS_CEP.put(6, "45020");
        PREFIXOS_CEP.put(7, "45020");
        PREFIXOS_CEP.put(8, "45026");
        PREFIXOS_CEP.put(9, "45055");
        PREFIXOS_CEP.put(10, "45055");
        PREFIXOS_CEP.put(11, "45026");
        PREFIXOS_CEP.put(12, "45038");
        PREFIXOS_CEP.put(13, "45030");
        PREFIXOS_CEP.put(14, "45045");
        PREFIXOS_CEP.put(15, "45010");
        PREFIXOS_CEP.put(16, "45051");
        PREFIXOS_CEP.put(17, "45051");
        PREFIXOS_CEP.put(18, "45075");
        PREFIXOS_CEP.put(19, "45065");
        PREFIXOS_CEP.put(20, "45075");
        PREFIXOS_CEP.put(21, "45066");
        PREFIXOS_CEP.put(22, "45023");
        PREFIXOS_CEP.put(23, "45053");
        PREFIXOS_CEP.put(24, "45050");
        PREFIXOS_CEP.put(25, "45077");
        PREFIXOS_CEP.put(26, "45078");
        PREFIXOS_CEP.put(27, "45088");
        PREFIXOS_CEP.put(28, "45031");
        PREFIXOS_CEP.put(29, "45038");
        PREFIXOS_CEP.put(30, "45000");
        PREFIXOS_CEP.put(31, "45003");
        PREFIXOS_CEP.put(32, "45003");
        PREFIXOS_CEP.put(33, "45000");
        PREFIXOS_CEP.put(34, "45055");
    }

    private static final GrafoConquista GRAFO = new GrafoConquista();
    private static final List<PontoMapa> PONTOS_PRINCIPAIS = new ArrayList<>();
    private static final List<PontoMapa> PONTOS_ENTREGA = new ArrayList<>();
    private static final List<AreaMapa> AREAS_MAPA = new ArrayList<>();

    static {
        carregarArquivoMapa();
        selecionarPontosDeEntrega();
    }

    private MapaConquistaData() {
    }

    public static GrafoConquista getGrafo() {
        return GRAFO;
    }

    public static List<PontoMapa> getPontosPrincipais() {
        return new ArrayList<>(PONTOS_PRINCIPAIS);
    }

    public static List<PontoMapa> getPontosOrdenados() {
        return new ArrayList<>(PONTOS_ENTREGA);
    }

    public static List<AreaMapa> getAreasMapa() {
        return new ArrayList<>(AREAS_MAPA);
    }

    public static Optional<PontoMapa> buscarPorId(int id) {
        return GRAFO.getPonto(id);
    }

    public static PontoMapa buscarPorIdObrigatorio(int id) {
        return GRAFO.getPontoObrigatorio(id);
    }

    public static List<PontoMapa> buscarPontos(String termo) {
        if (termo == null || termo.isBlank()) {
            return getPontosOrdenados();
        }
        String busca = limparTexto(termo);
        String digitos = termo.replaceAll("\\D", "");

        List<PontoMapa> resultado = new ArrayList<>();
        for (PontoMapa ponto : PONTOS_ENTREGA) {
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
        PontoMapa melhor = PONTOS_ENTREGA.get(0);
        double menorDistancia = Double.MAX_VALUE;

        for (PontoMapa ponto : PONTOS_ENTREGA) {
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
            throw new IllegalStateException("Arquivo do mapa não encontrado: " + ARQUIVO_MAPA);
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
            throw new IllegalStateException("Erro ao carregar mapa de Vitória da Conquista", e);
        }
    }

    // Mantém os 34 bairros/polos principais e escolhe mais pontos por avenidas e cruzamentos
    private static void selecionarPontosDeEntrega() {
        PONTOS_PRINCIPAIS.sort(new Comparator<PontoMapa>() {
            @Override
            public int compare(PontoMapa p1, PontoMapa p2) {
                return p1.getNome().compareTo(p2.getNome());
            }
        });
        PONTOS_ENTREGA.addAll(PONTOS_PRINCIPAIS);

        List<PontoMapa> todosNos = new ArrayList<>(GRAFO.getPontos());
        todosNos.sort(new Comparator<PontoMapa>() {
            @Override
            public int compare(PontoMapa p1, PontoMapa p2) {
                return Integer.compare(p1.getId(), p2.getId());
            }
        });

        int extrasAdicionados = 0;
        for (PontoMapa no : todosNos) {
            if (no.getId() < 100) {
                continue;
            }
            if (extrasAdicionados >= MAX_PONTOS_EXTRAS) {
                break;
            }

            List<Aresta> arestas = GRAFO.getAdjacencias(no.getId());
            if (arestas.size() < 3) {
                continue;
            }

            // Só considera cruzamentos com nomes de rua reais (avenidas ou ruas principais)
            String rua1 = null;
            String rua2 = null;
            boolean viaPrincipal = false;
            for (Aresta a : arestas) {
                String via = a.getNomeVia();
                if (via == null || via.isBlank() || via.equals("Rua local")) {
                    continue;
                }
                if (a.getNivelVia() <= 3) {
                    viaPrincipal = true;
                }
                if (rua1 == null) {
                    rua1 = via;
                } else if (!via.equals(rua1) && rua2 == null) {
                    rua2 = via;
                }
            }
            if (!viaPrincipal || rua1 == null) {
                continue;
            }

            // Garante espaçamento mínimo para não encher a cidade de pontos colados
            boolean muitoPerto = false;
            for (PontoMapa existente : PONTOS_ENTREGA) {
                if (GrafoConquista.calcularHaversineKm(existente, no) < DISTANCIA_MINIMA_ENTRE_PONTOS_KM) {
                    muitoPerto = true;
                    break;
                }
            }
            if (muitoPerto) {
                continue;
            }

            PontoMapa bairroMaisProximo = acharBairroProximo(no);
            String nomePonto = (rua2 != null) ? (rua1 + " x " + rua2) : rua1;
            String cep = montarCep(bairroMaisProximo.getId(), no.getLat(), no.getLon());
            PontoMapa novoPonto = new PontoMapa(
                    no.getId(), nomePonto, bairroMaisProximo.getBairro(), no.getLat(), no.getLon(), cep);

            GRAFO.adicionarPonto(novoPonto);
            PONTOS_ENTREGA.add(novoPonto);
            extrasAdicionados++;
        }
    }

    private static PontoMapa acharBairroProximo(PontoMapa alvo) {
        PontoMapa melhor = PONTOS_PRINCIPAIS.get(0);
        double menor = Double.MAX_VALUE;
        for (PontoMapa p : PONTOS_PRINCIPAIS) {
            double d = GrafoConquista.calcularHaversineKm(alvo, p);
            if (d < menor) {
                menor = d;
                melhor = p;
            }
        }
        return melhor;
    }

    private static String montarCep(int bairroId, double lat, double lon) {
        String prefixo = PREFIXOS_CEP.getOrDefault(bairroId, "45000");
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
        GRAFO.adicionarPonto(ponto);
        if (principal) {
            PONTOS_PRINCIPAIS.add(ponto);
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
        GRAFO.adicionarArestaBidirecional(u, v, distKm, nomeVia, nivel, geom);
    }

    private static void lerArea(String linha) {
        String[] partes = linha.split("\\|", 4);
        TipoArea tipo = TipoArea.valueOf(partes[1]);
        String nome = partes[2];
        double[] geom = lerCoordenadas(partes[3]);
        if (geom.length >= 4) {
            AREAS_MAPA.add(new AreaMapa(tipo, nome, geom));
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
