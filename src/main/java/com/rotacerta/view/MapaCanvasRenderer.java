package com.rotacerta.view;

import com.rotacerta.algorithm.GrafoConquista;
import com.rotacerta.model.Aresta;
import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.PontoMapa;
import com.rotacerta.model.RotaEntregador;
import com.rotacerta.model.StatusEntrega;
import com.rotacerta.service.MapaConquistaData;
import com.rotacerta.service.MapaConquistaData.AreaMapa;
import com.rotacerta.service.MapaConquistaData.TipoArea;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.VPos;
import javafx.scene.Cursor;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Desenha o mapa vetorial de Vitória da Conquista no Canvas do JavaFX (sem WebView e sem CSS).
 * A câmera guarda a coordenada geográfica central (centroLat, centroLon) e o zoom,
 * permitindo dar e tirar zoom de qualquer parte do mapa sem perder a posição.
 */
public class MapaCanvasRenderer extends Canvas {

    private static final double MIN_LAT = -14.906;
    private static final double MAX_LAT = -14.814;
    private static final double MIN_LON = -40.896;
    private static final double MAX_LON = -40.794;
    private static final double CENTRO_LAT_PADRAO = (MIN_LAT + MAX_LAT) / 2.0;
    private static final double CENTRO_LON_PADRAO = (MIN_LON + MAX_LON) / 2.0;
    private static final double COS_LAT_MEDIA = Math.cos(Math.toRadians(-14.86));
    private static final double PADDING = 24.0;

    private static class SegmentoViario {
        final int tier;
        final String nomeVia;
        final double[] latLon;
        final double minLat;
        final double maxLat;
        final double minLon;
        final double maxLon;

        SegmentoViario(int tier, String nomeVia, double[] latLon,
                       double minLat, double maxLat, double minLon, double maxLon) {
            this.tier = tier;
            this.nomeVia = nomeVia;
            this.latLon = latLon;
            this.minLat = minLat;
            this.maxLat = maxLat;
            this.minLon = minLon;
            this.maxLon = maxLon;
        }
    }

    private GrafoConquista grafo;
    private final List<SegmentoViario> segmentosViarios = new ArrayList<>();
    private final List<AreaMapa> areasMapa = MapaConquistaData.getAreasMapa();

    private Empresa empresaBase;
    private List<Encomenda> encomendas = List.of();
    private Map<String, Cliente> clientesPorId = Map.of();
    private Map<String, Entregador> entregadoresPorId = Map.of();
    private List<RotaEntregador> rotasVisiveis = List.of();
    private String codigoParadaDestacada;
    private PontoMapa pontoSelecionadoNoMapa;
    private Consumer<PontoMapa> onPontoClicado;

    private double centroLat = CENTRO_LAT_PADRAO;
    private double centroLon = CENTRO_LON_PADRAO;
    private double zoom = 1.0;
    private final DoubleProperty zoomProperty = new SimpleDoubleProperty(1.0);

    private double dragInicioX;
    private double dragInicioY;
    private double dragCentroLatInicio;
    private double dragCentroLonInicio;
    private boolean arrastando;
    private boolean moveuDuranteDrag;

    private double mouseX = -1;
    private double mouseY = -1;
    private PontoMapa pontoEmHover;
    private String viaEmHover;

    public MapaCanvasRenderer() {
        widthProperty().addListener((obs, o, n) -> desenhar());
        heightProperty().addListener((obs, o, n) -> desenhar());

        setOnScroll(this::tratarScroll);
        setOnMousePressed(this::tratarMousePressed);
        setOnMouseDragged(this::tratarMouseDragged);
        setOnMouseReleased(this::tratarMouseReleased);
        setOnMouseMoved(this::tratarMouseMoved);
        setOnMouseExited(e -> {
            pontoEmHover = null;
            viaEmHover = null;
            mouseX = -1;
            mouseY = -1;
            setCursor(Cursor.DEFAULT);
            desenhar();
        });
    }

    public void vincularAoContainer(Pane container) {
        widthProperty().bind(container.widthProperty());
        heightProperty().bind(container.heightProperty());
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(container.widthProperty());
        clip.heightProperty().bind(container.heightProperty());
        container.setClip(clip);
        if (!container.getChildren().contains(this)) {
            container.getChildren().add(this);
        }
    }

    @Override
    public boolean isResizable() {
        return false;
    }

    public DoubleProperty zoomProperty() {
        return zoomProperty;
    }

    public void configurarDados(
            GrafoConquista grafo,
            Empresa empresaBase,
            List<Encomenda> encomendas,
            Map<String, Cliente> clientesPorId,
            Map<String, Entregador> entregadoresPorId) {
        if (this.grafo != grafo && grafo != null) {
            this.grafo = grafo;
            construirCacheViario(grafo);
        } else {
            this.grafo = grafo;
        }
        this.empresaBase = empresaBase;
        this.encomendas = encomendas == null ? List.of() : List.copyOf(encomendas);
        this.clientesPorId = clientesPorId == null ? Map.of() : clientesPorId;
        this.entregadoresPorId = entregadoresPorId == null ? Map.of() : entregadoresPorId;
        desenhar();
    }

    private void construirCacheViario(GrafoConquista g) {
        segmentosViarios.clear();
        Set<String> chaves = new HashSet<>();

        for (PontoMapa u : g.getPontos()) {
            for (Aresta a : g.getAdjacencias(u.getId())) {
                int minId = Math.min(u.getId(), a.getDestinoId());
                int maxId = Math.max(u.getId(), a.getDestinoId());
                String chave = minId + "-" + maxId;
                if (!chaves.add(chave)) {
                    continue;
                }
                double[] geom = a.getGeometriaLatLon();
                if (geom.length < 4) {
                    PontoMapa v = g.getPontoObrigatorio(a.getDestinoId());
                    geom = new double[]{u.getLat(), u.getLon(), v.getLat(), v.getLon()};
                }
                double minLat = Double.POSITIVE_INFINITY, maxLat = Double.NEGATIVE_INFINITY;
                double minLon = Double.POSITIVE_INFINITY, maxLon = Double.NEGATIVE_INFINITY;
                for (int i = 0; i < geom.length; i += 2) {
                    minLat = Math.min(minLat, geom[i]);
                    maxLat = Math.max(maxLat, geom[i]);
                    minLon = Math.min(minLon, geom[i + 1]);
                    maxLon = Math.max(maxLon, geom[i + 1]);
                }
                segmentosViarios.add(new SegmentoViario(
                        a.getNivelVia(), a.getNomeVia(), geom, minLat, maxLat, minLon, maxLon));
            }
        }
        segmentosViarios.sort((s1, s2) -> Integer.compare(s2.tier, s1.tier));
    }

    public void setRotasVisiveis(List<RotaEntregador> rotasVisiveis) {
        this.rotasVisiveis = rotasVisiveis == null ? List.of() : List.copyOf(rotasVisiveis);
        desenhar();
    }

    public void setCodigoParadaDestacada(String codigoParadaDestacada) {
        this.codigoParadaDestacada = codigoParadaDestacada;
        desenhar();
    }

    public void setOnPontoClicado(Consumer<PontoMapa> onPontoClicado) {
        this.onPontoClicado = onPontoClicado;
    }

    public void setPontoSelecionadoNoMapa(PontoMapa pontoSelecionadoNoMapa) {
        this.pontoSelecionadoNoMapa = pontoSelecionadoNoMapa;
        desenhar();
    }

    public void aplicarZoomNoCentro(double fator) {
        double novoZoom = Math.max(0.35, Math.min(30.0, zoom * fator));
        if (Math.abs(novoZoom - zoom) > 1e-6) {
            zoom = novoZoom;
            zoomProperty.set(zoom);
            desenhar();
        }
    }

    public void resetarVisualizacao() {
        this.centroLat = CENTRO_LAT_PADRAO;
        this.centroLon = CENTRO_LON_PADRAO;
        this.zoom = 1.0;
        this.zoomProperty.set(1.0);
        desenhar();
    }

    private void tratarScroll(ScrollEvent event) {
        event.consume();
        if (event.isInertia()) {
            return;
        }
        double delta = event.getDeltaY();
        if (Math.abs(delta) < 0.01) {
            return;
        }

        double fator = Math.pow(1.0032, delta);
        double novoZoom = Math.max(0.35, Math.min(30.0, zoom * fator));
        if (Math.abs(novoZoom - zoom) < 1e-6) {
            return;
        }

        double mx = event.getX();
        double my = event.getY();
        double latSobCursor = yParaLat(my);
        double lonSobCursor = xParaLon(mx);

        zoom = novoZoom;
        zoomProperty.set(zoom);

        double escalaAtual = getEscalaBase() * zoom;
        double dx = mx - getWidth() / 2.0;
        double dy = my - getHeight() / 2.0;
        centroLon = lonSobCursor - dx / (COS_LAT_MEDIA * escalaAtual);
        centroLat = latSobCursor + dy / escalaAtual;

        desenhar();
    }

    private void tratarMousePressed(MouseEvent event) {
        dragInicioX = event.getX();
        dragInicioY = event.getY();
        dragCentroLatInicio = centroLat;
        dragCentroLonInicio = centroLon;
        arrastando = true;
        moveuDuranteDrag = false;
        setCursor(Cursor.CLOSED_HAND);
    }

    private void tratarMouseDragged(MouseEvent event) {
        if (!arrastando) {
            return;
        }
        double dx = event.getX() - dragInicioX;
        double dy = event.getY() - dragInicioY;
        if (Math.hypot(dx, dy) > 4.0) {
            moveuDuranteDrag = true;
        }

        double escalaAtual = getEscalaBase() * zoom;
        centroLon = dragCentroLonInicio - dx / (COS_LAT_MEDIA * escalaAtual);
        centroLat = dragCentroLatInicio + dy / escalaAtual;
        mouseX = event.getX();
        mouseY = event.getY();
        desenhar();
    }

    private void tratarMouseReleased(MouseEvent event) {
        arrastando = false;
        if (!moveuDuranteDrag && onPontoClicado != null && grafo != null) {
            double lat = yParaLat(event.getY());
            double lon = xParaLon(event.getX());
            PontoMapa escolhido = MapaConquistaData.buscarPontoMaisProximo(lat, lon);
            this.pontoSelecionadoNoMapa = escolhido;
            desenhar();
            onPontoClicado.accept(escolhido);
        }
        setCursor(pontoEmHover != null ? Cursor.HAND : Cursor.OPEN_HAND);
    }

    private void tratarMouseMoved(MouseEvent event) {
        mouseX = event.getX();
        mouseY = event.getY();
        PontoMapa pontoAnterior = pontoEmHover;
        String viaAnterior = viaEmHover;

        detectarAlvoSobCursor(mouseX, mouseY);

        boolean mudou = (pontoEmHover != pontoAnterior)
                || (pontoEmHover != null)
                || (viaEmHover != null && !viaEmHover.equals(viaAnterior))
                || (viaEmHover == null && viaAnterior != null);
        if (mudou) {
            setCursor(pontoEmHover != null ? Cursor.HAND : Cursor.OPEN_HAND);
            desenhar();
        }
    }

    private void detectarAlvoSobCursor(double x, double y) {
        pontoEmHover = null;
        viaEmHover = null;
        if (grafo == null) {
            return;
        }

        List<PontoMapa> candidatos = new ArrayList<>(MapaConquistaData.getPontosOrdenados());
        if (empresaBase != null) {
            candidatos.add(empresaBase.getPontoBase());
        }
        for (Encomenda enc : encomendas) {
            Cliente cli = clientesPorId.get(enc.getClienteId());
            if (cli != null) {
                candidatos.add(cli.getPontoEndereco());
            }
        }
        if (pontoSelecionadoNoMapa != null) {
            candidatos.add(pontoSelecionadoNoMapa);
        }

        double menorDist = 15.0;
        for (PontoMapa ponto : candidatos) {
            double dist = Math.hypot(lonParaX(ponto.getLon()) - x, latParaY(ponto.getLat()) - y);
            if (dist < menorDist) {
                menorDist = dist;
                pontoEmHover = ponto;
            }
        }
        if (pontoEmHover != null) {
            return;
        }

        if (zoom >= 1.35) {
            double cLat = yParaLat(y);
            double cLon = xParaLon(x);
            double tolDeg = 0.0007 / Math.sqrt(zoom);
            double melhorD2 = Double.POSITIVE_INFINITY;
            for (SegmentoViario seg : segmentosViarios) {
                if (cLat < seg.minLat - tolDeg || cLat > seg.maxLat + tolDeg
                        || cLon < seg.minLon - tolDeg || cLon > seg.maxLon + tolDeg) {
                    continue;
                }
                double[] g = seg.latLon;
                for (int i = 0; i < g.length - 2; i += 2) {
                    double px1 = lonParaX(g[i + 1]), py1 = latParaY(g[i]);
                    double px2 = lonParaX(g[i + 3]), py2 = latParaY(g[i + 2]);
                    double d2 = distanciaPontoSegmentoSq(x, y, px1, py1, px2, py2);
                    if (d2 < 64.0 && d2 < melhorD2) {
                        melhorD2 = d2;
                        viaEmHover = seg.nomeVia;
                    }
                }
            }
        }
    }

    private double getEscalaBase() {
        double w = Math.max(200.0, getWidth() - 2.0 * PADDING);
        double h = Math.max(200.0, getHeight() - 2.0 * PADDING);
        double spanLon = (MAX_LON - MIN_LON) * COS_LAT_MEDIA;
        double spanLat = MAX_LAT - MIN_LAT;
        return Math.min(w / spanLon, h / spanLat);
    }

    private double lonParaX(double lon) {
        double escalaAtual = getEscalaBase() * zoom;
        return (getWidth() / 2.0) + (lon - centroLon) * COS_LAT_MEDIA * escalaAtual;
    }

    private double latParaY(double lat) {
        double escalaAtual = getEscalaBase() * zoom;
        return (getHeight() / 2.0) + (centroLat - lat) * escalaAtual;
    }

    private double xParaLon(double x) {
        double escalaAtual = getEscalaBase() * zoom;
        return centroLon + (x - getWidth() / 2.0) / (COS_LAT_MEDIA * escalaAtual);
    }

    private double yParaLat(double y) {
        double escalaAtual = getEscalaBase() * zoom;
        return centroLat - (y - getHeight() / 2.0) / escalaAtual;
    }

    public void desenhar() {
        double w = getWidth();
        double h = getHeight();
        if (w <= 10 || h <= 10) {
            return;
        }

        GraphicsContext gc = getGraphicsContext2D();
        gc.clearRect(0, 0, w, h);

        gc.setFill(Color.web("#ECEFF2"));
        gc.fillRect(0, 0, w, h);

        double visMaxLat = yParaLat(-40);
        double visMinLat = yParaLat(h + 40);
        double visMinLon = xParaLon(-40);
        double visMaxLon = xParaLon(w + 40);

        desenharAreasECorposDagua(gc, visMinLat, visMaxLat, visMinLon, visMaxLon);

        if (grafo == null) {
            return;
        }

        List<SegmentoViario> visiveis = filtrarSegmentosVisiveis(visMinLat, visMaxLat, visMinLon, visMaxLon);
        desenharMalhaViariaReal(gc, visiveis);
        desenharNomesDasRuas(gc, visiveis, w, h);
        desenharRotasCurvas(gc);
        desenharPontosCidade(gc, w, h);
        desenharPinosEntregasEBase(gc);
        desenharNumeracaoParadas(gc);
        desenharPontoSelecionadoPicker(gc);
        desenharLegenda(gc, w, h);

        if (pontoEmHover != null && mouseX >= 0) {
            desenharTooltipPonto(gc, w, h, pontoEmHover);
        } else if (viaEmHover != null && !viaEmHover.isBlank() && mouseX >= 0) {
            desenharTooltipVia(gc, w, h, viaEmHover);
        }
    }

    private void desenharAreasECorposDagua(
            GraphicsContext gc,
            double minLat, double maxLat, double minLon, double maxLon) {
        for (AreaMapa area : areasMapa) {
            if (area.getTipo() != TipoArea.PARK || !areaVisivel(area.getLatLon(), minLat, maxLat, minLon, maxLon)) {
                continue;
            }
            desenharPoligono(gc, area.getLatLon(), Color.web("#D1FAE5", 0.85), Color.web("#A7F3D0"), 1.0);
        }

        gc.setStroke(Color.web("#7DD3FC"));
        gc.setLineWidth(Math.max(1.2, 1.1 * Math.sqrt(zoom)));
        gc.setLineCap(StrokeLineCap.ROUND);
        for (AreaMapa area : areasMapa) {
            if (area.getTipo() != TipoArea.STREAM || !areaVisivel(area.getLatLon(), minLat, maxLat, minLon, maxLon)) {
                continue;
            }
            desenharPolilinha(gc, area.getLatLon(), 0.0);
        }

        for (AreaMapa area : areasMapa) {
            if (area.getTipo() != TipoArea.WATER || !areaVisivel(area.getLatLon(), minLat, maxLat, minLon, maxLon)) {
                continue;
            }
            desenharPoligono(gc, area.getLatLon(), Color.web("#BAE6FD"), Color.web("#38BDF8"), 1.3);
        }
    }

    private boolean areaVisivel(double[] ll, double minLat, double maxLat, double minLon, double maxLon) {
        for (int i = 0; i < ll.length; i += 2) {
            if (ll[i] >= minLat && ll[i] <= maxLat && ll[i + 1] >= minLon && ll[i + 1] <= maxLon) {
                return true;
            }
        }
        return false;
    }

    private void desenharPoligono(GraphicsContext gc, double[] ll, Color fill, Color stroke, double lw) {
        int n = ll.length / 2;
        if (n < 3) return;
        double[] xs = new double[n];
        double[] ys = new double[n];
        for (int i = 0; i < n; i++) {
            xs[i] = lonParaX(ll[i * 2 + 1]);
            ys[i] = latParaY(ll[i * 2]);
        }
        gc.setFill(fill);
        gc.fillPolygon(xs, ys, n);
        if (stroke != null) {
            gc.setStroke(stroke);
            gc.setLineWidth(lw);
            gc.strokePolygon(xs, ys, n);
        }
    }

    private List<SegmentoViario> filtrarSegmentosVisiveis(
            double minLat, double maxLat, double minLon, double maxLon) {
        List<SegmentoViario> visiveis = new ArrayList<>();
        for (SegmentoViario seg : segmentosViarios) {
            if (seg.maxLat < minLat || seg.minLat > maxLat
                    || seg.maxLon < minLon || seg.minLon > maxLon) {
                continue;
            }
            visiveis.add(seg);
        }
        return visiveis;
    }

    private void desenharMalhaViariaReal(GraphicsContext gc, List<SegmentoViario> visiveis) {
        gc.setLineCap(StrokeLineCap.ROUND);
        gc.setLineJoin(StrokeLineJoin.ROUND);

        double fatorZoom = Math.min(3.4, Math.max(0.55, Math.pow(zoom, 0.55)));

        for (SegmentoViario seg : visiveis) {
            int tier = seg.tier;
            if (tier == 5 && zoom < 1.7) {
                continue;
            }
            Color corCasing;
            double larguraCasing;
            if (tier == 1) {
                corCasing = Color.web("#EA580C", 0.78);
                larguraCasing = 5.2 * fatorZoom;
            } else if (tier == 2) {
                corCasing = Color.web("#CA8A04", 0.65);
                larguraCasing = 4.2 * fatorZoom;
            } else if (tier == 3) {
                corCasing = Color.web("#94A3B8", 0.72);
                larguraCasing = 3.3 * fatorZoom;
            } else if (tier == 4) {
                corCasing = Color.web("#CBD5E1", 0.85);
                larguraCasing = 2.4 * fatorZoom;
            } else {
                corCasing = Color.web("#CBD5E1", 0.78);
                larguraCasing = 1.9 * fatorZoom;
            }
            gc.setStroke(corCasing);
            gc.setLineWidth(larguraCasing);
            desenharPolilinha(gc, seg.latLon, 0.0);
        }

        for (SegmentoViario seg : visiveis) {
            int tier = seg.tier;
            Color corMiolo;
            double larguraMiolo;
            if (tier == 1) {
                corMiolo = Color.web("#FDBA74");
                larguraMiolo = 3.5 * fatorZoom;
            } else if (tier == 2) {
                corMiolo = Color.web("#FEF08A");
                larguraMiolo = 2.6 * fatorZoom;
            } else if (tier == 3) {
                corMiolo = Color.web("#FEF9C3");
                larguraMiolo = 1.9 * fatorZoom;
            } else if (tier == 4) {
                corMiolo = Color.web("#FFFFFF");
                larguraMiolo = 1.4 * fatorZoom;
            } else {
                corMiolo = Color.web("#FFFFFF");
                larguraMiolo = Math.max(0.75, 1.05 * fatorZoom);
            }
            if (tier == 5 && zoom < 1.7) {
                gc.setStroke(Color.web("#CBD5E1", 0.85));
                gc.setLineWidth(Math.max(0.65, 0.85 * fatorZoom));
                desenharPolilinha(gc, seg.latLon, 0.0);
            } else {
                gc.setStroke(corMiolo);
                gc.setLineWidth(larguraMiolo);
                desenharPolilinha(gc, seg.latLon, 0.0);
            }
        }
    }

    private void desenharNomesDasRuas(GraphicsContext gc, List<SegmentoViario> visiveis, double w, double h) {
        if (zoom < 1.35) {
            return;
        }
        int nivelMaximo = zoom >= 3.8 ? 5 : (zoom >= 2.2 ? 4 : 2);
        List<double[]> ocupadas = new ArrayList<>();
        Set<String> vistas = new HashSet<>();

        gc.setFont(Font.font("System", FontWeight.SEMI_BOLD, 9.5));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.CENTER);

        for (int i = visiveis.size() - 1; i >= 0; i--) {
            SegmentoViario seg = visiveis.get(i);
            if (seg.tier > nivelMaximo) {
                continue;
            }
            String nome = seg.nomeVia;
            if (nome == null || nome.isBlank() || nome.equals("Rua local")) {
                continue;
            }
            double[] ll = seg.latLon;
            int midIdx = (ll.length / 4) * 2;
            double sx = lonParaX(ll[midIdx + 1]);
            double sy = latParaY(ll[midIdx]);
            if (sx < 30 || sx > w - 30 || sy < 20 || sy > h - 20) {
                continue;
            }

            String celula = nome + "@" + Math.round(sx / 180.0) + "," + Math.round(sy / 140.0);
            if (vistas.contains(celula)) {
                continue;
            }

            double larguraEst = nome.length() * 5.8 + 10.0;
            double alturaEst = 14.0;
            if (colide(sx - larguraEst / 2.0, sy - alturaEst / 2.0, larguraEst, alturaEst, ocupadas)) {
                continue;
            }

            ocupadas.add(new double[]{sx - larguraEst / 2.0, sy - alturaEst / 2.0, larguraEst, alturaEst});
            vistas.add(celula);

            gc.setStroke(Color.web("#FFFFFF", 0.92));
            gc.setLineWidth(2.8);
            gc.strokeText(nome, sx, sy);
            gc.setFill(seg.tier <= 2 ? Color.web("#92400E") : Color.web("#334155"));
            gc.fillText(nome, sx, sy);
        }
    }

    private boolean colide(double x, double y, double w, double h, List<double[]> caixas) {
        for (double[] c : caixas) {
            if (x < c[0] + c[2] && x + w > c[0] && y < c[1] + c[3] && y + h > c[1]) {
                return true;
            }
        }
        return false;
    }

    private void desenharRotasCurvas(GraphicsContext gc) {
        if (rotasVisiveis.isEmpty() || grafo == null) {
            return;
        }
        int totalRotas = rotasVisiveis.size();
        gc.setLineCap(StrokeLineCap.ROUND);
        gc.setLineJoin(StrokeLineJoin.ROUND);

        for (int rIdx = 0; rIdx < totalRotas; rIdx++) {
            RotaEntregador rota = rotasVisiveis.get(rIdx);
            List<PontoMapa> nos = rota.getCaminhoCompletoNos();
            if (nos.size() < 2) {
                continue;
            }

            double[] polilinha = montarPolilinhaDaRota(nos);
            if (polilinha.length < 4) {
                continue;
            }

            Color corRota = parseCorSegura(rota.getEntregador().getCorRotaHex());
            double offsetPx = (rIdx - (totalRotas - 1) / 2.0) * 3.0;

            gc.setStroke(Color.web("#FFFFFF", 0.92));
            gc.setLineWidth(6.0);
            desenharPolilinha(gc, polilinha, offsetPx);

            gc.setStroke(corRota);
            gc.setLineWidth(3.5);
            desenharPolilinha(gc, polilinha, offsetPx);

            desenharSetas(gc, polilinha, offsetPx, corRota);
        }
    }

    private double[] montarPolilinhaDaRota(List<PontoMapa> nos) {
        List<Double> coords = new ArrayList<>();
        for (int i = 0; i < nos.size() - 1; i++) {
            PontoMapa u = nos.get(i);
            PontoMapa v = nos.get(i + 1);
            Optional<Aresta> aresta = grafo.buscarMenorArestaEntre(u.getId(), v.getId());
            if (aresta.isPresent() && aresta.get().getGeometriaLatLon().length >= 4) {
                double[] g = aresta.get().getGeometriaLatLon();
                int start = coords.isEmpty() ? 0 : 2;
                for (int k = start; k < g.length; k++) {
                    coords.add(g[k]);
                }
            } else {
                if (coords.isEmpty()) {
                    coords.add(u.getLat());
                    coords.add(u.getLon());
                }
                coords.add(v.getLat());
                coords.add(v.getLon());
            }
        }
        double[] arr = new double[coords.size()];
        for (int i = 0; i < coords.size(); i++) {
            arr[i] = coords.get(i);
        }
        return arr;
    }

    private void desenharPolilinha(GraphicsContext gc, double[] latLon, double offsetPx) {
        if (latLon.length < 4) {
            return;
        }
        if (Math.abs(offsetPx) < 1e-3) {
            gc.beginPath();
            gc.moveTo(lonParaX(latLon[1]), latParaY(latLon[0]));
            for (int i = 2; i < latLon.length; i += 2) {
                gc.lineTo(lonParaX(latLon[i + 1]), latParaY(latLon[i]));
            }
            gc.stroke();
            return;
        }

        // Traça o caminho contínuo deslocado lateralmente para curvas suaves entre múltiplas rotas
        gc.beginPath();
        boolean iniciou = false;
        double ultimoNx = 0.0;
        double ultimoNy = 0.0;

        for (int i = 0; i < latLon.length; i += 2) {
            double x = lonParaX(latLon[i + 1]);
            double y = latParaY(latLon[i]);
            if (i + 2 < latLon.length) {
                double xProx = lonParaX(latLon[i + 3]);
                double yProx = latParaY(latLon[i + 2]);
                double dx = xProx - x;
                double dy = yProx - y;
                double len = Math.hypot(dx, dy);
                if (len >= 0.4) {
                    ultimoNx = -dy / len * offsetPx;
                    ultimoNy = dx / len * offsetPx;
                }
            }
            if (!iniciou) {
                gc.moveTo(x + ultimoNx, y + ultimoNy);
                iniciou = true;
            } else {
                gc.lineTo(x + ultimoNx, y + ultimoNy);
            }
        }
        gc.stroke();
    }

    private void desenharSetas(GraphicsContext gc, double[] latLon, double offsetPx, Color cor) {
        gc.setFill(cor);
        double acumulado = 0.0;
        for (int i = 0; i < latLon.length - 2; i += 2) {
            double x1 = lonParaX(latLon[i + 1]), y1 = latParaY(latLon[i]);
            double x2 = lonParaX(latLon[i + 3]), y2 = latParaY(latLon[i + 2]);
            double dx = x2 - x1;
            double dy = y2 - y1;
            double len = Math.hypot(dx, dy);
            if (len < 1.0) continue;

            acumulado += len;
            if (acumulado < 55.0) {
                continue;
            }
            acumulado = 0.0;

            double nx = -dy / len * offsetPx;
            double ny = dx / len * offsetPx;
            double mx = (x1 + x2) / 2.0 + nx;
            double my = (y1 + y2) / 2.0 + ny;
            double ang = Math.atan2(dy, dx);

            double tam = 7.5;
            double ang1 = ang + Math.toRadians(148);
            double ang2 = ang - Math.toRadians(148);
            double[] ax = {mx + Math.cos(ang) * 3.0, mx + Math.cos(ang1) * tam, mx + Math.cos(ang2) * tam};
            double[] ay = {my + Math.sin(ang) * 3.0, my + Math.sin(ang1) * tam, my + Math.sin(ang2) * tam};
            gc.fillPolygon(ax, ay, 3);
        }
    }

    private void desenharPontosCidade(GraphicsContext gc, double w, double h) {
        gc.setFont(Font.font("System", FontWeight.BOLD, zoom >= 2.0 ? 11.0 : 10.0));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.TOP);

        List<double[]> caixas = new ArrayList<>();
        if (empresaBase != null) {
            double bx = lonParaX(empresaBase.getPontoBase().getLon());
            double by = latParaY(empresaBase.getPontoBase().getLat());
            caixas.add(new double[]{bx - 30, by - 36, 60, 44});
        }

        for (PontoMapa ponto : MapaConquistaData.getPontosOrdenados()) {
            double x = lonParaX(ponto.getLon());
            double y = latParaY(ponto.getLat());
            if (x < -40 || x > w + 40 || y < -30 || y > h + 30) {
                continue;
            }
            boolean hovered = ponto.equals(pontoEmHover);

            gc.setFill(hovered ? Color.web("#1D3557") : Color.web("#475569", 0.72));
            double r = hovered ? 4.5 : (ponto.getId() < 100 ? 2.6 : 2.1);
            gc.fillOval(x - r, y - r, r * 2, r * 2);

            if (ponto.getId() >= 100 && zoom < 1.8 && !hovered) {
                continue;
            }

            String rotulo = simplificarRotulo(ponto);
            double lw = rotulo.length() * 6.0 + 6.0;
            double ly = y + 6.0;
            if (!hovered && colide(x - lw / 2.0, ly, lw, 13.0, caixas)) {
                continue;
            }
            caixas.add(new double[]{x - lw / 2.0, ly, lw, 13.0});

            gc.setStroke(Color.web("#FFFFFF", 0.94));
            gc.setLineWidth(3.2);
            gc.strokeText(rotulo, x, ly);

            gc.setFill(hovered ? Color.web("#1D3557") : Color.web("#334155"));
            gc.fillText(rotulo, x, ly);
        }
    }

    private void desenharPinosEntregasEBase(GraphicsContext gc) {
        Map<Integer, List<Encomenda>> porPonto = new LinkedHashMap<>();
        for (Encomenda enc : encomendas) {
            Cliente cli = clientesPorId.get(enc.getClienteId());
            if (cli != null) {
                int pontoId = cli.getPontoEndereco().getId();
                if (!porPonto.containsKey(pontoId)) {
                    porPonto.put(pontoId, new ArrayList<>());
                }
                porPonto.get(pontoId).add(enc);
            }
        }

        for (Map.Entry<Integer, List<Encomenda>> entry : porPonto.entrySet()) {
            PontoMapa ponto = grafo.getPontoObrigatorio(entry.getKey());
            double x = lonParaX(ponto.getLon());
            double y = latParaY(ponto.getLat());
            List<Encomenda> lista = entry.getValue();

            StatusEntrega statusPredominante = escolherStatusVisual(lista);
            boolean isParadaDestacada = false;
            if (codigoParadaDestacada != null) {
                for (Encomenda e : lista) {
                    if (codigoParadaDestacada.equalsIgnoreCase(e.getCodigoEntrega())) {
                        isParadaDestacada = true;
                        break;
                    }
                }
            }

            if (isParadaDestacada) {
                gc.setStroke(Color.web("#D97706", 0.65));
                gc.setLineWidth(4.5);
                gc.strokeOval(x - 16, y - 16, 32, 32);
            }

            switch (statusPredominante) {
                case AGUARDANDO_CONFIRMACAO:
                    gc.setFill(Color.web("#E2E8F0", 0.95));
                    gc.fillOval(x - 8, y - 8, 16, 16);
                    gc.setStroke(Color.web("#64748B"));
                    gc.setLineWidth(2.0);
                    gc.setLineDashes(3, 3);
                    gc.strokeOval(x - 8, y - 8, 16, 16);
                    gc.setLineDashes((double[]) null);
                    break;
                case CONFIRMADA:
                    boolean publicada = false;
                    for (Encomenda e : lista) {
                        if (e.getStatus() == StatusEntrega.CONFIRMADA && e.isPublicadaNoRotaCerta()) {
                            publicada = true;
                            break;
                        }
                    }
                    if (publicada) {
                        gc.setStroke(Color.web("#D97706"));
                        gc.setLineWidth(2.6);
                        gc.strokeOval(x - 11.5, y - 11.5, 23, 23);
                    }
                    gc.setFill(Color.web("#15803D"));
                    gc.fillOval(x - 8.5, y - 8.5, 17, 17);
                    gc.setStroke(Color.WHITE);
                    gc.setLineWidth(2.2);
                    gc.strokeOval(x - 8.5, y - 8.5, 17, 17);
                    break;
                case EM_ROTA:
                    Encomenda emRota = lista.get(0);
                    for (Encomenda e : lista) {
                        if (e.getStatus() == StatusEntrega.EM_ROTA) {
                            emRota = e;
                            break;
                        }
                    }
                    Entregador ent = emRota.getEntregadorId() == null ? null : entregadoresPorId.get(emRota.getEntregadorId());
                    Color cor = ent != null ? parseCorSegura(ent.getCorRotaHex()) : Color.web("#2563EB");
                    gc.setFill(cor);
                    gc.fillOval(x - 9, y - 9, 18, 18);
                    gc.setStroke(Color.WHITE);
                    gc.setLineWidth(2.2);
                    gc.strokeOval(x - 9, y - 9, 18, 18);
                    break;
                case ENTREGUE:
                    gc.setFill(Color.web("#475569"));
                    gc.fillOval(x - 9, y - 9, 18, 18);
                    gc.setStroke(Color.WHITE);
                    gc.setLineWidth(2.2);
                    gc.strokeOval(x - 9, y - 9, 18, 18);
                    gc.setFill(Color.WHITE);
                    gc.setFont(Font.font("System", FontWeight.BOLD, 10));
                    gc.setTextAlign(TextAlignment.CENTER);
                    gc.setTextBaseline(VPos.CENTER);
                    gc.fillText("✓", x, y);
                    break;
            }
        }

        if (empresaBase != null) {
            desenharIconeLoja(gc, empresaBase);
        }
    }

    private void desenharIconeLoja(GraphicsContext gc, Empresa empresa) {
        PontoMapa base = empresa.getPontoBase();
        double bx = lonParaX(base.getLon());
        double by = latParaY(base.getLat());

        gc.setFill(Color.web("#0F172A", 0.22));
        gc.fillOval(bx - 10, by - 3, 20, 6);

        double pinCy = by - 20;
        double[] tipX = {bx - 9, bx + 9, bx};
        double[] tipY = {pinCy + 9, pinCy + 9, by};
        gc.setFill(Color.web("#1D3557"));
        gc.fillPolygon(tipX, tipY, 3);

        gc.setFill(Color.web("#1D3557"));
        gc.fillOval(bx - 15, pinCy - 15, 30, 30);
        gc.setStroke(Color.WHITE);
        gc.setLineWidth(2.4);
        gc.strokeOval(bx - 15, pinCy - 15, 30, 30);

        gc.setFill(Color.web("#F8FAFC"));
        gc.fillRoundRect(bx - 7.5, pinCy - 2, 15, 9.5, 2, 2);

        gc.setFill(Color.web("#1D3557"));
        gc.fillRect(bx - 2, pinCy + 1.5, 4, 6);

        double[] roofX = {bx - 9.5, bx + 9.5, bx + 7.5, bx - 7.5};
        double[] roofY = {pinCy - 2, pinCy - 2, pinCy - 7, pinCy - 7};
        gc.setFill(Color.web("#D97706"));
        gc.fillPolygon(roofX, roofY, 4);
        gc.setFill(Color.web("#FEF3C7"));
        gc.fillRect(bx - 4.5, pinCy - 6, 3, 4);
        gc.fillRect(bx + 1.5, pinCy - 6, 3, 4);

        double tw = 34;
        gc.setFill(Color.web("#1D3557", 0.94));
        gc.fillRoundRect(bx - tw / 2, pinCy - 31, tw, 14, 5, 5);
        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("System", FontWeight.BOLD, 9.5));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.CENTER);
        gc.fillText("Loja", bx, pinCy - 24);
    }

    private void desenharNumeracaoParadas(GraphicsContext gc) {
        if (rotasVisiveis.isEmpty()) {
            return;
        }
        Map<Integer, Integer> empilhamentoPorNo = new HashMap<>();

        for (RotaEntregador rota : rotasVisiveis) {
            Color corRota = parseCorSegura(rota.getEntregador().getCorRotaHex());
            List<Encomenda> paradas = rota.getEncomendasOrdenadas();

            for (int i = 0; i < paradas.size(); i++) {
                Encomenda enc = paradas.get(i);
                Cliente cli = clientesPorId.get(enc.getClienteId());
                if (cli == null) {
                    continue;
                }
                PontoMapa ponto = cli.getPontoEndereco();
                int qtdAnterior = empilhamentoPorNo.getOrDefault(ponto.getId(), 0);
                empilhamentoPorNo.put(ponto.getId(), qtdAnterior + 1);
                int idxMesmoPonto = qtdAnterior;

                double x = lonParaX(ponto.getLon()) + (idxMesmoPonto * 14.0);
                double y = latParaY(ponto.getLat()) - 14.0;

                boolean entregue = enc.getStatus() == StatusEntrega.ENTREGUE;
                Color corCirculo = entregue ? Color.web("#475569") : corRota;

                gc.setFill(corCirculo);
                gc.fillOval(x - 10, y - 10, 20, 20);
                gc.setStroke(Color.WHITE);
                gc.setLineWidth(2.0);
                gc.strokeOval(x - 10, y - 10, 20, 20);

                gc.setFill(Color.WHITE);
                gc.setFont(Font.font("System", FontWeight.BOLD, 10.5));
                gc.setTextAlign(TextAlignment.CENTER);
                gc.setTextBaseline(VPos.CENTER);
                gc.fillText(entregue ? "✓" : String.valueOf(i + 1), x, y);
            }
        }
    }

    private void desenharPontoSelecionadoPicker(GraphicsContext gc) {
        if (pontoSelecionadoNoMapa == null) {
            return;
        }
        double x = lonParaX(pontoSelecionadoNoMapa.getLon());
        double y = latParaY(pontoSelecionadoNoMapa.getLat());

        gc.setStroke(Color.web("#D97706"));
        gc.setLineWidth(3.0);
        gc.strokeOval(x - 13, y - 13, 26, 26);

        gc.setFill(Color.web("#D97706"));
        gc.fillOval(x - 6, y - 6, 12, 12);
        gc.setStroke(Color.WHITE);
        gc.setLineWidth(2.0);
        gc.strokeOval(x - 6, y - 6, 12, 12);
    }

    private void desenharLegenda(GraphicsContext gc, double w, double h) {
        int linhasEntregadores = rotasVisiveis.size();
        double largura = 236.0;
        double altura = 94.0 + (linhasEntregadores > 0 ? 18.0 + linhasEntregadores * 18.0 : 0.0);
        double x = 14.0;
        double y = Math.max(14.0, h - altura - 14.0);

        gc.setFill(Color.web("#FFFFFF", 0.94));
        gc.fillRoundRect(x, y, largura, altura, 6, 6);
        gc.setStroke(Color.web("#CBD5E1"));
        gc.setLineWidth(1.0);
        gc.strokeRoundRect(x, y, largura, altura, 6, 6);

        gc.setTextAlign(TextAlignment.LEFT);
        gc.setTextBaseline(VPos.CENTER);
        gc.setFill(Color.web("#1E293B"));
        gc.setFont(Font.font("System", FontWeight.BOLD, 11));
        gc.fillText("Vitória da Conquista - BA", x + 12, y + 16);

        desenharItemStatusLegenda(gc, x + 12, y + 38, Color.web("#1D3557"), false, "Loja Base");
        desenharItemStatusLegenda(gc, x + 122, y + 38, Color.web("#15803D"), false, "Confirmada");
        desenharItemStatusLegenda(gc, x + 12, y + 58, Color.web("#94A3B8"), true, "Aguardando");
        desenharItemStatusLegenda(gc, x + 122, y + 58, Color.web("#475569"), false, "Entregue ✓");

        gc.setFill(Color.web("#64748B"));
        gc.setFont(Font.font("System", FontWeight.NORMAL, 9.5));
        gc.fillText("Scroll: Zoom • Arrastar: Mover", x + 12, y + 77);

        if (linhasEntregadores > 0) {
            gc.setStroke(Color.web("#E2E8F0"));
            gc.strokeLine(x + 10, y + 89, x + largura - 10, y + 89);

            gc.setFill(Color.web("#334155"));
            gc.setFont(Font.font("System", FontWeight.BOLD, 10));
            gc.fillText("Rotas:", x + 12, y + 101);

            double cy = y + 118;
            for (RotaEntregador rota : rotasVisiveis) {
                Color cor = parseCorSegura(rota.getEntregador().getCorRotaHex());
                gc.setStroke(cor);
                gc.setLineWidth(3.0);
                gc.strokeLine(x + 12, cy, x + 28, cy);

                gc.setFill(Color.web("#1E293B"));
                gc.setFont(Font.font("System", FontWeight.NORMAL, 10.5));
                String texto = rota.getEntregador().getNome()
                        + " (" + rota.getEncomendasOrdenadas().size() + ")";
                if (texto.length() > 28) {
                    texto = texto.substring(0, 26) + "...";
                }
                gc.fillText(texto, x + 34, cy);
                cy += 18.0;
            }
        }
    }

    private void desenharItemStatusLegenda(
            GraphicsContext gc, double x, double y, Color cor, boolean tracejado, String texto) {
        if (tracejado) {
            gc.setFill(Color.web("#E2E8F0"));
            gc.fillOval(x, y - 5, 10, 10);
            gc.setStroke(cor);
            gc.setLineWidth(1.5);
            gc.setLineDashes(2.5, 2.5);
            gc.strokeOval(x, y - 5, 10, 10);
            gc.setLineDashes((double[]) null);
        } else {
            gc.setFill(cor);
            gc.fillOval(x, y - 5, 10, 10);
        }
        gc.setFill(Color.web("#334155"));
        gc.setFont(Font.font("System", FontWeight.NORMAL, 10.5));
        gc.fillText(texto, x + 15, y);
    }

    private void desenharTooltipPonto(GraphicsContext gc, double canvasW, double canvasH, PontoMapa ponto) {
        List<String> linhas = new ArrayList<>();
        linhas.add(ponto.getNome());
        linhas.add("Bairro: " + ponto.getBairro() + " • CEP: " + ponto.getCep());

        if (empresaBase != null && empresaBase.getPontoBase().equals(ponto)) {
            linhas.add("Base da Empresa: " + empresaBase.getNome());
        }

        for (Encomenda enc : encomendas) {
            Cliente cli = clientesPorId.get(enc.getClienteId());
            if (cli != null && cli.getPontoEndereco().equals(ponto)) {
                Entregador ent = enc.getEntregadorId() == null ? null : entregadoresPorId.get(enc.getEntregadorId());
                String extraEnt = ent != null ? " • " + ent.getNome()
                        : (enc.isPublicadaNoRotaCerta() ? " • Publicada no Rota Certa" : "");
                linhas.add("• [" + enc.getCodigoEntrega() + "] " + enc.getNome()
                        + " (" + cli.getNome() + ") — " + enc.getStatus().getDescricao() + extraEnt);
            }
        }
        desenharCaixaTooltip(gc, canvasW, canvasH, linhas);
    }

    private void desenharTooltipVia(GraphicsContext gc, double canvasW, double canvasH, String nomeVia) {
        desenharCaixaTooltip(gc, canvasW, canvasH, List.of(nomeVia, "Vitória da Conquista - BA"));
    }

    private void desenharCaixaTooltip(GraphicsContext gc, double canvasW, double canvasH, List<String> linhas) {
        double maxTexto = 0.0;
        for (String l : linhas) {
            maxTexto = Math.max(maxTexto, l.length() * 6.3);
        }
        double boxW = Math.min(395.0, Math.max(205.0, maxTexto + 26.0));
        double boxH = 18.0 + linhas.size() * 17.0;

        double bx = mouseX + 16.0;
        double by = mouseY - boxH - 10.0;
        if (bx + boxW > canvasW - 10.0) {
            bx = mouseX - boxW - 14.0;
        }
        if (by < 10.0) {
            by = mouseY + 18.0;
        }
        bx = Math.max(8.0, bx);
        by = Math.min(canvasH - boxH - 8.0, by);

        gc.setFill(Color.web("#1D3557", 0.96));
        gc.fillRoundRect(bx, by, boxW, boxH, 6, 6);
        gc.setStroke(Color.web("#334155"));
        gc.setLineWidth(1.0);
        gc.strokeRoundRect(bx, by, boxW, boxH, 6, 6);

        gc.setTextAlign(TextAlignment.LEFT);
        gc.setTextBaseline(VPos.TOP);
        double ty = by + 9.0;
        for (int i = 0; i < linhas.size(); i++) {
            gc.setFill(i == 0 ? Color.WHITE : (i == 1 ? Color.web("#CBD5E1") : Color.web("#E2E8F0")));
            gc.setFont(Font.font("System", i == 0 ? FontWeight.BOLD : FontWeight.NORMAL, i == 0 ? 11.5 : 10.5));
            String linha = linhas.get(i);
            if (linha.length() > 58) {
                linha = linha.substring(0, 56) + "...";
            }
            gc.fillText(linha, bx + 12.0, ty);
            ty += 17.0;
        }
    }

    private static double distanciaPontoSegmentoSq(
            double px, double py, double x1, double y1, double x2, double y2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double l2 = dx * dx + dy * dy;
        if (l2 < 1e-6) {
            return (px - x1) * (px - x1) + (py - y1) * (py - y1);
        }
        double t = Math.max(0.0, Math.min(1.0, ((px - x1) * dx + (py - y1) * dy) / l2));
        double projX = x1 + t * dx;
        double projY = y1 + t * dy;
        return (px - projX) * (px - projX) + (py - projY) * (py - projY);
    }

    private StatusEntrega escolherStatusVisual(List<Encomenda> lista) {
        for (Encomenda e : lista) {
            if (e.getStatus() == StatusEntrega.EM_ROTA) {
                return StatusEntrega.EM_ROTA;
            }
        }
        for (Encomenda e : lista) {
            if (e.getStatus() == StatusEntrega.CONFIRMADA) {
                return StatusEntrega.CONFIRMADA;
            }
        }
        for (Encomenda e : lista) {
            if (e.getStatus() == StatusEntrega.AGUARDANDO_CONFIRMACAO) {
                return StatusEntrega.AGUARDANDO_CONFIRMACAO;
            }
        }
        return StatusEntrega.ENTREGUE;
    }

    private String simplificarRotulo(PontoMapa ponto) {
        String nome = ponto.getNome();
        if (nome.startsWith("Centro (")) return "Centro";
        if (nome.startsWith("Rodoviária")) return "Rodoviária";
        if (nome.startsWith("Anel Viário")) return "Anel Viário Sul";
        if (nome.startsWith("Shopping Conquista Sul")) return "Conquista Sul";
        if (nome.startsWith("Av. Integração")) return "BR-116";
        return nome;
    }

    private Color parseCorSegura(String hex) {
        try {
            return Color.web(hex);
        } catch (Exception e) {
            return Color.web("#2563EB");
        }
    }
}
