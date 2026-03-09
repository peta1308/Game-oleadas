package org.example.ui;

import org.example.entities.Entidad;
import org.example.entities.Jugador;
import org.example.entities.weapons.Arma;
import org.example.core.GameLoop;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.swing.Timer;

public class Tienda extends Entidad {

    private int ancho = 60, alto = 70;
    private boolean visible = false;

    private final int PRECIO_MEJORAR = 300;
    private final int INCREMENTO_MEJORA = 500;

    private int precioMejorarVida = 50;

    public BufferedImage[] spritesTienda;
    public Timer animacionTimer;
    public int frameActual = 0;
    public int tiempoEntreFrames = 50;

    private Arma armaPendiente = null;
    private boolean esperandoReemplazo = false;

    private boolean descuentoActivo = false;
    private double porcentajeDescuento = 0.25;

    private boolean menuContextualVisible = false;
    private int menuContextualX, menuContextualY;
    private int slotMenuContextual = -1;
    private Rectangle rectMenuVender;
    private Rectangle rectMenuMover;
    private int slotOrigenMover = -1;
    private boolean modoMover = false;

    // Variables para Arrastre y Soltado (Drag & Drop)
    private Arma armaArrastrada = null;
    private boolean arrastrando = false;
    private int arrastreX, arrastreY;
    private List<Rectangle> rectsInventario = new ArrayList<>();

    private enum Categoria {
        MEJORAS, ARMAS, GADGETS
    }

    private Categoria categoriaActual = Categoria.MEJORAS;

    // Catálogo de armas para mostrar en la tienda
    private List<Arma> catalogoArmas;
    private List<Arma> catalogoGadgets;
    // Areas de click para items (simple tracking)
    private java.util.List<Rectangle> clickAreasArmas;
    private java.util.List<String> clickAreasArmasTipos; // Parallel list for types

    // Botones de mejoras
    private Rectangle btnMejoraArma;
    private Rectangle btnMejoraVida;

    // UI Animation State
    private float animProgress = 0f;

    private int hoverItemIndex = -1; // -1 none
    private boolean hoverMejoraArma = false;
    private boolean hoverMejoraVida = false;
    private boolean hoverTabMejoras = false;
    private boolean hoverTabArmas = false;
    private boolean hoverTabGadgets = false;
    private Jugador jugador_mover_ref = null;
    private int ultimoMouseX, ultimoMouseY;

    // Areas de Tabs
    private Rectangle rectTabMejoras;
    private Rectangle rectTabArmas;
    private Rectangle rectTabGadgets;

    // Sistema de Mensajes (Feedback)
    private String mensajeFeedback = "";
    private long tiempoFinFeedback = 0;
    private Color colorFeedback = Color.RED;

    // Colores y Fuentes

    private final Color COLOR_BORDE = new Color(200, 200, 200, 100);
    private final Color COLOR_ITEM_BG = new Color(245, 245, 250);

    private final Color COLOR_ACCENT = new Color(60, 120, 240);
    private final Color COLOR_TEXT_MAIN = new Color(40, 40, 50);
    private final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 26);
    private final Font FONT_SUBTITLE = new Font("Segoe UI", Font.BOLD, 16);
    private final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 14);
    private final Font FONT_PRICE = new Font("Segoe UI", Font.BOLD, 13);

    public Tienda(int x, int y) {
        super(x, y);
        cargarSprites("tienda", "ta", 20);
        iniciarAnimacion();
        inicializarCatalogo();
    }

    private void inicializarCatalogo() {
        catalogoArmas = new ArrayList<>();
        catalogoArmas.add(new Arma("rifle"));
        catalogoArmas.add(new Arma("escopeta"));
        catalogoArmas.add(new Arma("lanzallamas"));
        catalogoArmas.add(new Arma("nova"));

        catalogoGadgets = new ArrayList<>();
        catalogoGadgets.add(new Arma("granada"));
        catalogoGadgets.add(new Arma("iman"));

        clickAreasArmas = new ArrayList<>();
        clickAreasArmasTipos = new ArrayList<>();
    }

    public void cargarSprites(String rutaBase, String nombreAnimacion, int cantidad) {
        spritesTienda = new BufferedImage[cantidad];

        for (int i = 0; i < spritesTienda.length; i++) {
            try {
                spritesTienda[i] = ImageIO.read(
                        getClass().getClassLoader().getResource(rutaBase + "/" + nombreAnimacion + (i + 1) + ".png"));
            } catch (IOException | IllegalArgumentException e) {
                System.out.println("No se pudo cargar sprite idle animado: " + rutaBase + "/" + nombreAnimacion
                        + (i + 1) + ".png");
                ;
            }
        }

    }

    public void dibujarTienda(Graphics g) {
        if (spritesTienda != null && spritesTienda.length > 0) {
            g.drawImage(spritesTienda[frameActual], x - 12, y - 10, 90, 90, null);
        } else {
            // Dibujo de fallback por si no hay sprites cargados
            g.setColor(Color.BLACK);
            g.fillRect(x, y, ancho, alto);
            g.setColor(Color.WHITE);
            g.setFont(new Font("Arial", Font.BOLD, 11));
            g.drawString("Tienda", x - 5, y - 5);
        }
    }

    public void iniciarAnimacion() {
        if (spritesTienda == null || spritesTienda.length == 0)
            return;
        frameActual = 0;

        if (animacionTimer != null && animacionTimer.isRunning()) {
            animacionTimer.stop();
        }

        animacionTimer = new Timer((int) tiempoEntreFrames, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                frameActual++;
                if (frameActual >= spritesTienda.length) {
                    frameActual = 0;
                }

            }
        });

        animacionTimer.start();
    }

    public void manejarClickDerecho(int mouseX, int mouseY, Jugador jugador) {
        if (!visible) return;

        if (menuContextualVisible) {
            if (rectMenuMover != null && rectMenuMover.contains(mouseX, mouseY)) {
                modoMover = true;
                slotOrigenMover = slotMenuContextual; // <- esto faltaba
                jugador_mover_ref = jugador;
                menuContextualVisible = false;
                mostrarMensajeFeedback("Click en slot destino", false);
                return;
            }
            if (rectMenuVender != null && rectMenuVender.contains(mouseX, mouseY)) {
                Arma arma = jugador.getInventario()[slotMenuContextual];
                if (arma != null) {
                int ganancia = calcularPrecioVenta(arma);
                jugador.getInventario()[slotMenuContextual] = null;
                jugador.obtenerMoneda(ganancia);

                // Verificar si el jugador se quedó sin armas
                boolean sinArmas = true;
                for (Arma a : jugador.getInventario()) {
                    if (a != null) { sinArmas = false; break; }
                }
                if (sinArmas) {
                    jugador.getInventario()[0] = new Arma("pistola");
                    mostrarMensajeFeedback("¡Vendida! Se te dio una pistola básica", false);
                } else {
                    mostrarMensajeFeedback("¡Vendida por $" + ganancia + "!", false);
                }
            }
                menuContextualVisible = false;
                return;
            }
            menuContextualVisible = false;
            return;
        }

        // Click derecho sobre un slot del inventario
        if (categoriaActual == Categoria.ARMAS || categoriaActual == Categoria.GADGETS) {
            for (int i = 0; i < rectsInventario.size(); i++) {
                if (rectsInventario.get(i).contains(mouseX, mouseY)) {
                    if (jugador.getInventario()[i] != null) {
                        menuContextualVisible = true;
                        menuContextualX = mouseX;
                        menuContextualY = mouseY;
                        slotMenuContextual = i;
                        return;
                    }
                }
            }
        }
    }

    private void dibujarMenuContextual(Graphics2D g2, Jugador jugador) {
        int menuW = 160, itemH = 35, padding = 8;
        int menuH = itemH * 2 + padding * 2;
        int mx = menuContextualX, my = menuContextualY;

        // usar ultimoMouseX, ultimoMouseY para hover
        boolean hoverMover = rectMenuMover != null && rectMenuMover.contains(ultimoMouseX, ultimoMouseY);
        boolean hoverVender = rectMenuVender != null && rectMenuVender.contains(ultimoMouseX, ultimoMouseY);

        // Sombra
        g2.setColor(new Color(0, 0, 0, 50));
        g2.fillRoundRect(mx + 4, my + 4, menuW, menuH, 10, 10);

        // Fondo
        g2.setColor(new Color(30, 30, 40, 240));
        g2.fillRoundRect(mx, my, menuW, menuH, 10, 10);
        g2.setColor(new Color(80, 80, 100));
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(mx, my, menuW, menuH, 10, 10);

        rectMenuMover = new Rectangle(mx + padding, my + padding, menuW - padding * 2, itemH);
        rectMenuVender = new Rectangle(mx + padding, my + padding + itemH, menuW - padding * 2, itemH);

        
        
        
        g2.setColor(hoverMover ? new Color(80, 80, 110) : new Color(60, 60, 80));
        g2.fillRoundRect(rectMenuMover.x, rectMenuMover.y, rectMenuMover.width, rectMenuMover.height, 8, 8);
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g2.drawString("↕  Mover", rectMenuMover.x + 10, rectMenuMover.y + 23);

       
        
        Arma armaSlot = jugador.getInventario()[slotMenuContextual];
        int precioVenta = armaSlot != null ? calcularPrecioVenta(armaSlot) : 0;
        g2.setColor(hoverVender ? new Color(90, 55, 55) : new Color(60, 40, 40));
        g2.fillRoundRect(rectMenuVender.x, rectMenuVender.y, rectMenuVender.width, rectMenuVender.height, 8, 8);
        g2.setColor(new Color(255, 180, 60));
        g2.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g2.drawString("$ Vender  +" + precioVenta, rectMenuVender.x + 10, rectMenuVender.y + 23);
    }

    private int calcularPrecioVenta(Arma arma) {
        int precioBase = getPrecioArma(arma.getTipo());
        int costoMejoras = 0;
        int nivel = arma.getNivel();
        // Suma el costo de cada mejora comprada (niveles 2, 3, 4)
        for (int n = 1; n < nivel; n++) {
            int costoNivel = PRECIO_MEJORAR + INCREMENTO_MEJORA * (n - 1);
            if (costoNivel > 1800) costoNivel = 1800;
            costoMejoras += costoNivel;
        }
        return (precioBase / 2) + (costoMejoras / 2);
    }


    public void mostrarOpciones(Graphics g, Jugador jugador) {
        if (!visible)
            return;

        // Animación de entrada
        if (animProgress < 1.0f) {
            animProgress += 0.05f; // Velocidad de apertura
            if (animProgress > 1.0f)
                animProgress = 1.0f;
        }

        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Geometría base centrada
        int finalBoxW = 600;
        int finalBoxH = 500;
        int centerX = 400; // aprox
        int centerY = 300; // aprox

        // Interpolación
        float scale = 0.8f + (0.2f * animProgress);
        float alpha = animProgress;

        int boxW = (int) (finalBoxW * scale);
        int boxH = (int) (finalBoxH * scale);
        int boxX = centerX - boxW / 2;
        int boxY = centerY - boxH / 2;

        // Sombra suave
        g2.setColor(new Color(0, 0, 0, (int) (40 * alpha)));
        g2.fillRoundRect(boxX + 10, boxY + 10, boxW, boxH, 25, 25);

        // Fondo Glassmorphism
        g2.setColor(new Color(255, 255, 255, (int) (230 * alpha)));
        g2.fillRoundRect(boxX, boxY, boxW, boxH, 20, 20);

        // Borde sutil
        g2.setStroke(new BasicStroke(1.5f));
        g2.setColor(new Color(200, 200, 200, (int) (150 * alpha)));
        g2.drawRoundRect(boxX, boxY, boxW, boxH, 20, 20);

        // Header
        g2.setColor(COLOR_ACCENT);
        g2.setFont(FONT_TITLE);
        String titulo = "TIENDA DE ABASTECIMIENTOS";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(titulo, centerX - fm.stringWidth(titulo) / 2, boxY + 50);

        // Tabs de categorias
        dibujarTabs(g2, boxX, boxY + 70, boxW);

        // Contenido Principal
        int contentY = boxY + 130;
        int contentX = boxX + 40;

        if (categoriaActual == Categoria.MEJORAS) {
            mostrarMejoras(g2, contentX, contentY, jugador, boxW - 80);
        } else if (categoriaActual == Categoria.ARMAS) {
            mostrarArmas(g2, contentX, contentY, jugador, boxW - 80, catalogoArmas);
            dibujarZonasInventario(g2, boxX, boxY, boxW, jugador);
        } else if (categoriaActual == Categoria.GADGETS) {
            mostrarArmas(g2, contentX, contentY, jugador, boxW - 80, catalogoGadgets);
            dibujarZonasInventario(g2, boxX, boxY, boxW, jugador);
        }

        // Footer
        g2.setFont(FONT_BODY);
        g2.setColor(Color.GRAY);
        String footer = "Arrastra armas al inventario inferior para comprar | 'E' salir";
        g2.drawString(footer, centerX - g2.getFontMetrics().stringWidth(footer) / 2, boxY + boxH - 25);

        // Renderizar item siendo arrastrado
        if (arrastrando && armaArrastrada != null) {
            BufferedImage icon = armaArrastrada.getIcono();
            if (icon != null) {
                g2.drawImage(icon, arrastreX - 30, arrastreY - 30, 60, 60, null);
            }
        }

        // Inventario lleno warning
        if (esperandoReemplazo && armaPendiente != null) {
            drawInventoryWarning(g2, boxX, boxY, boxW, boxH, jugador);
        }

        // Feedback flotante
        if (System.currentTimeMillis() < tiempoFinFeedback) {
            g2.setFont(new Font("Segoe UI", Font.BOLD, 20));
            g2.setColor(new Color(0, 0, 0, 150));
            g2.drawString(mensajeFeedback, centerX - g2.getFontMetrics().stringWidth(mensajeFeedback) / 2 + 2, centerY + 2);
            g2.setColor(colorFeedback);
            g2.drawString(mensajeFeedback, centerX - g2.getFontMetrics().stringWidth(mensajeFeedback) / 2, centerY);
        }
    }

    public void manejarHover(int mouseX, int mouseY) {
        if (!visible) return;
        ultimoMouseX = mouseX;
        ultimoMouseY = mouseY;
        hoverItemIndex = -1;
        hoverMejoraArma = hoverMejoraVida = false;
        hoverTabMejoras = hoverTabArmas = hoverTabGadgets = false;

        if (rectTabMejoras.contains(mouseX, mouseY)) hoverTabMejoras = true;
        if (rectTabArmas.contains(mouseX, mouseY)) hoverTabArmas = true;
        if (rectTabGadgets.contains(mouseX, mouseY)) hoverTabGadgets = true;

        // Hover sobre menú contextual
        if (menuContextualVisible) {
            if (rectMenuMover != null && rectMenuMover.contains(mouseX, mouseY)) return;
            if (rectMenuVender != null && rectMenuVender.contains(mouseX, mouseY)) return;
        }

        if ((categoriaActual == Categoria.ARMAS || categoriaActual == Categoria.GADGETS)) {
            for (int i = 0; i < clickAreasArmas.size(); i++) {
                if (clickAreasArmas.get(i).contains(mouseX, mouseY)) { hoverItemIndex = i; break; }
            }
        } else if (categoriaActual == Categoria.MEJORAS) {
            if (btnMejoraArma != null && btnMejoraArma.contains(mouseX, mouseY)) hoverMejoraArma = true;
            if (btnMejoraVida != null && btnMejoraVida.contains(mouseX, mouseY)) hoverMejoraVida = true;
        }
    }

    private void dibujarZonasInventario(Graphics2D g2, int bx, int by, int bw, Jugador jugador) {
        rectsInventario.clear();
        int slotW = 80, slotH = 80, gap = 20;
        int totalW = (slotW * 3) + (gap * 2);
        int startX = bx + (bw - totalW) / 2;
        int startY = by + 340;

        g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
        g2.setColor(COLOR_TEXT_MAIN);
        String txt = "TU INVENTARIO (SUELTA AQUÍ PARA COMPRAR)";
        g2.drawString(txt, bx + (bw - g2.getFontMetrics().stringWidth(txt)) / 2, startY - 10);

        for (int i = 0; i < 3; i++) {
            Rectangle r = new Rectangle(startX + (slotW + gap) * i, startY, slotW, slotH);
            rectsInventario.add(r);

            // Resaltar slot origen al mover
            boolean esSlotOrigen = modoMover && slotOrigenMover == i;

            if (arrastrando) {
                g2.setColor(new Color(60, 120, 240, 40));
                g2.fillRoundRect(r.x, r.y, r.width, r.height, 10, 10);
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, new float[]{5f}, 0f));
                g2.setColor(COLOR_ACCENT);
            } else if (esSlotOrigen) {
                g2.setColor(new Color(255, 200, 50, 80));
                g2.fillRoundRect(r.x, r.y, r.width, r.height, 10, 10);
                g2.setColor(new Color(255, 180, 0));
                g2.setStroke(new BasicStroke(2.5f));
            } else {
                g2.setColor(new Color(240, 240, 245));
                g2.fillRoundRect(r.x, r.y, r.width, r.height, 10, 10);
                g2.setColor(COLOR_BORDE);
                g2.setStroke(new BasicStroke(1.5f));
            }
            g2.drawRoundRect(r.x, r.y, r.width, r.height, 10, 10);

            Arma a = jugador.getInventario()[i];
            if (a != null) {
                BufferedImage icon = a.getIcono();
                if (icon != null) g2.drawImage(icon, r.x + 10, r.y + 10, 60, 60, null);
            } else {
                g2.setColor(Color.LIGHT_GRAY);
                g2.setFont(new Font("Segoe UI", Font.ITALIC, 10));
                g2.drawString("VACÍO", r.x + 25, r.y + 45);
            }
        }

        // Dibujar hint si está en modo mover
        if (modoMover) {
            g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
            g2.setColor(new Color(255, 150, 0));
            String hint = "Haz click en el slot destino  |  ESC para cancelar";
            g2.drawString(hint, bx + (bw - g2.getFontMetrics().stringWidth(hint)) / 2, startY + slotH + 20);
        }

        // Dibujar menú contextual encima de todo
        if (menuContextualVisible) {
            if (menuContextualVisible) {dibujarMenuContextual(g2, jugador);}
        }
    }

    private void mostrarMensajeFeedback(String msg, boolean esError) {
        mensajeFeedback = msg;
        tiempoFinFeedback = System.currentTimeMillis() + 1500;
        colorFeedback = esError ? new Color(255, 60, 60) : new Color(60, 255, 60);
    }

    private void dibujarTabs(Graphics2D g2, int x, int y, int w) {
        int tabW = 100, tabH = 35, gap = 15;
        int totalW = tabW * 3 + gap * 2;
        int startX = x + (w - totalW) / 2;

        rectTabMejoras = new Rectangle(startX, y, tabW, tabH);
        drawTab(g2, rectTabMejoras, "MEJORAS", categoriaActual == Categoria.MEJORAS, hoverTabMejoras);

        rectTabArmas = new Rectangle(startX + tabW + gap, y, tabW, tabH);
        drawTab(g2, rectTabArmas, "ARMAS", categoriaActual == Categoria.ARMAS, hoverTabArmas);

        rectTabGadgets = new Rectangle(startX + (tabW + gap) * 2, y, tabW, tabH);
        drawTab(g2, rectTabGadgets, "GADGETS", categoriaActual == Categoria.GADGETS, hoverTabGadgets);
    }

    private void drawTab(Graphics2D g2, Rectangle r, String text, boolean active, boolean hover) {
        if (active) {
            g2.setColor(COLOR_ACCENT);
            g2.fillRoundRect(r.x, r.y, r.width, r.height, 20, 20);
            g2.setColor(Color.WHITE);
        } else {
            g2.setColor(hover ? new Color(220, 220, 220) : new Color(230, 230, 230));
            g2.fillRoundRect(r.x, r.y, r.width, r.height, 20, 20);
            g2.setColor(hover ? Color.DARK_GRAY : Color.GRAY);
        }
        g2.setFont(FONT_SUBTITLE);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(text, r.x + (r.width - fm.stringWidth(text)) / 2, r.y + 23);
    }

    private void drawInventoryWarning(Graphics2D g2, int bx, int by, int bw, int bh, Jugador jugador) {
        g2.setColor(new Color(0, 0, 0, 180));
        g2.fillRoundRect(bx, by, bw, bh, 20, 20);
        g2.setColor(Color.WHITE);
        g2.setFont(FONT_TITLE);
        String t = "¡INVENTARIO LLENO!";
        g2.drawString(t, bx + (bw - g2.getFontMetrics().stringWidth(t)) / 2, by + bh / 2 - 40);
        g2.setFont(FONT_BODY);
        String msg = "Presiona 1-3 para reemplazar un arma con: " + (armaPendiente != null ? armaPendiente.getTipo() : "");
        g2.drawString(msg, bx + (bw - g2.getFontMetrics().stringWidth(msg)) / 2, by + bh / 2);
    }

    public void manejarPresionMouse(int mouseX, int mouseY) {
        if (!visible) return;

        // Si hay menú contextual abierto, cerrarlo si click fuera
        if (menuContextualVisible) {
            if (rectMenuVender != null && rectMenuVender.contains(mouseX, mouseY)) return;
            if (rectMenuMover != null && rectMenuMover.contains(mouseX, mouseY)) return;
            menuContextualVisible = false;
            return;
        }

        // Modo mover: click izquierdo en slot destino
        if (modoMover && slotOrigenMover != -1) {
            for (int i = 0; i < rectsInventario.size(); i++) {
                if (rectsInventario.get(i).contains(mouseX, mouseY)) {
                    // Intercambiar slots
                    Arma[] inv = jugador_mover_ref.getInventario();
                    Arma temp = inv[slotOrigenMover];
                    inv[slotOrigenMover] = inv[i];
                    inv[i] = temp;
                    mostrarMensajeFeedback("¡Arma movida!", false);
                    modoMover = false;
                    slotOrigenMover = -1;
                    jugador_mover_ref = null;
                    return;
                }
            }
            // Click fuera de slots cancela
            modoMover = false;
            slotOrigenMover = -1;
            jugador_mover_ref = null;
            return;
        }

        // Click izquierdo normal: iniciar drag desde catálogo
        if (categoriaActual == Categoria.ARMAS || categoriaActual == Categoria.GADGETS) {
            for (int i = 0; i < clickAreasArmas.size(); i++) {
                if (clickAreasArmas.get(i).contains(mouseX, mouseY)) {
                    String tipo = clickAreasArmasTipos.get(i);
                    armaArrastrada = new Arma(tipo);
                    arrastrando = true;
                    arrastreX = mouseX;
                    arrastreY = mouseY;
                    return;
                }
            }
        }
    }

    public void manejarArrastreMouse(int mouseX, int mouseY) {
        if (arrastrando) {
            arrastreX = mouseX;
            arrastreY = mouseY;
        }
    }

    public void manejarSoltarMouse(int mouseX, int mouseY, Jugador jugador) {
        if (!arrastrando) return;
        for (int i = 0; i < rectsInventario.size(); i++) {
            if (rectsInventario.get(i).contains(mouseX, mouseY)) {
                procesarCompraSlot(armaArrastrada.getTipo(), i, jugador);
                break;
            }
        }
        arrastrando = false;
        armaArrastrada = null;
    }

    private void procesarCompraSlot(String tipo, int slotIndex, Jugador jugador) {
        if (tipo.equals("granada") || tipo.equals("iman")) {
            comprarArma(tipo, jugador);
            return;
        }
        if (tieneArma(jugador, tipo)) {
            mostrarMensajeFeedback("Ya tienes esta arma", true);
            return;
        }

        int precio = getPrecioArma(tipo);
        if (jugador.getMonedas() < precio) {
            mostrarMensajeFeedback("Necesitas mas plata", true);
            return;
        }

        Arma[] inv = jugador.getInventario();

        // Si el slot destino está vacío, comprar directamente
        if (inv[slotIndex] == null) {
            jugador.restarMonedas(precio);
            inv[slotIndex] = new Arma(tipo);
            mostrarMensajeFeedback("¡Compra Exitosa!", false);
            return;
        }

        // Slot ocupado: buscar un slot libre
        int slotLibre = -1;
        for (int i = 0; i < inv.length; i++) {
            if (inv[i] == null) { slotLibre = i; break; }
        }

        if (slotLibre != -1) {
            // Mover el arma del slot destino al slot libre y poner la nueva en slotIndex
            inv[slotLibre] = inv[slotIndex];
            jugador.restarMonedas(precio);
            inv[slotIndex] = new Arma(tipo);
            mostrarMensajeFeedback("¡Compra Exitosa!", false);
        } else {
            // No hay slots libres
            mostrarMensajeFeedback("Slot ocupado, elige uno vacío", true);
        }
    }

    

    public boolean isHoveringInteractive() {
        if (menuContextualVisible) {
            // Se maneja en manejarHover, pero como fallback chequeamos los rects
            return true;
        }
        return hoverItemIndex != -1 || hoverMejoraArma || hoverMejoraVida || hoverTabGadgets || hoverTabMejoras || hoverTabArmas || arrastrando;
    }

    public void manejarClick(int mouseX, int mouseY, Jugador jugador, GameLoop gameLoop) {
        if (!visible) return;

        // Click izquierdo en opciones del menú contextual
        if (menuContextualVisible) {
            if (rectMenuMover != null && rectMenuMover.contains(mouseX, mouseY)) {
                modoMover = true;
                slotOrigenMover = slotMenuContextual;
                jugador_mover_ref = jugador;
                menuContextualVisible = false;
                mostrarMensajeFeedback("Click en slot destino", false);
                return;
            }
            if (rectMenuVender != null && rectMenuVender.contains(mouseX, mouseY)) {
                Arma arma = jugador.getInventario()[slotMenuContextual];
                if (arma != null) {
                    int ganancia = calcularPrecioVenta(arma);
                    jugador.getInventario()[slotMenuContextual] = null;
                    jugador.obtenerMoneda(ganancia);
                    boolean sinArmas = true;
                    for (Arma a : jugador.getInventario()) {
                        if (a != null) { sinArmas = false; break; }
                    }
                    if (sinArmas) {
                        jugador.getInventario()[0] = new Arma("pistola");
                        mostrarMensajeFeedback("¡Vendida! Se te dio una pistola básica", false);
                    } else {
                        mostrarMensajeFeedback("¡Vendida por $" + ganancia + "!", false);
                    }
                }
                menuContextualVisible = false;
                return;
            }
            menuContextualVisible = false;
            return;
        }

        if (rectTabMejoras.contains(mouseX, mouseY)) { categoriaActual = Categoria.MEJORAS; return; }
        if (rectTabArmas.contains(mouseX, mouseY)) { categoriaActual = Categoria.ARMAS; return; }
        if (rectTabGadgets.contains(mouseX, mouseY)) { categoriaActual = Categoria.GADGETS; return; }

        if (categoriaActual == Categoria.MEJORAS) {
            if (btnMejoraArma != null && btnMejoraArma.contains(mouseX, mouseY)) comprarMejoraArma(jugador);
            if (btnMejoraVida != null && btnMejoraVida.contains(mouseX, mouseY)) comprarVida(jugador, gameLoop);
        }
    }

    private void comprarMejoraArma(Jugador jugador) {
        if (jugador.getArma().getNivel() >= 4) { mostrarMensajeFeedback("¡Nivel Máximo!", true); return; }
        if (jugador.getMonedas() >= getPrecioMejora(jugador)) {
            jugador.restarMonedas(getPrecioMejora(jugador));
            realizarMejora(jugador.getArma());
            mostrarMensajeFeedback("¡Mejora Comprada!", false);
        } else { mostrarMensajeFeedback("Dinero Insuficiente", true); }
    }

    private void comprarVida(Jugador jugador, GameLoop gameLoop) {
        if (jugador.getVida() >= 350) { mostrarMensajeFeedback("¡Vida al Máximo!", true); return; }
        if (jugador.getMonedas() >= getPrecioVida()) {
            jugador.restarMonedas(getPrecioVida());
            jugador.setVida(Math.min(jugador.getVida() + 25, 350));
            precioMejorarVida += 45;
            if (gameLoop != null) gameLoop.registrarCompraVida();
            mostrarMensajeFeedback("¡Vida Recuperada!", false);
        } else { mostrarMensajeFeedback("Dinero Insuficiente", true); }
    }

    private void comprarArma(String tipo, Jugador jugador) {
        if (tipo.equals("granada") || tipo.equals("iman")) {
            int precio = getPrecioArma(tipo);
            if (jugador.getMonedas() >= precio) {
                jugador.restarMonedas(precio); jugador.comprarGadget(tipo);
                mostrarMensajeFeedback("¡" + tipo.toUpperCase() + " Comprado!", false);
            } else { mostrarMensajeFeedback("Dinero Insuficiente", true); }
            return;
        }
    }

    private void realizarMejora(Arma arma) {
        if (arma.getTipo().equals("rifle")) {
            if (arma.getNivel() == 1) {
                arma.aumentarDanio(15); arma.mejorarVelocidadDisparo(20); arma.subirNivel();
                arma.cambiarSkin(true, "armejor", 3, "rifmejI"); arma.cambiarSpritesDisparo("ardismej", 3, "rifdmejI");
            } else if (arma.getNivel() >= 2 && arma.getNivel() < 4) {
                arma.aumentarDanio(20); arma.mejorarVelocidadDisparo(30); arma.subirNivel();
                arma.cambiarSkin(true, "armejor", 3, "rifmejII"); arma.cambiarSpritesDisparo("ardismej", 3, "rifdmejII");
            }
        } else if (arma.getTipo().equals("escopeta")) {
            if (arma.getNivel() == 1) {
                arma.aumentarDanio(20); arma.mejorarVelocidadDisparo(40); arma.subirNivel();
                arma.cambiarSkin(true, "armejor", 3, "escmejI"); arma.cambiarSpritesDisparo("ardismej", 3, "escdmejI");
            } else if (arma.getNivel() >= 2 && arma.getNivel() < 4) {
                arma.aumentarDanio(30); arma.mejorarVelocidadDisparo(50); arma.subirNivel();
                arma.cambiarSkin(true, "armejor", 3, "escmejII");arma.cambiarSpritesDisparo("ardismej", 3, "escdmejII");
            }
        } else if (arma.getTipo().equals("pistola")) {
            if (arma.getNivel() == 1) {
                arma.aumentarDanio(10); arma.mejorarVelocidadDisparo(20); arma.subirNivel();
                arma.cambiarSkin(true, "armejor", 3, "pismej"); arma.cambiarSpritesDisparo("ardismej", 3, "pisdmejI");
            } else if (arma.getNivel() >= 2 && arma.getNivel() < 4) {
                arma.aumentarDanio(30); arma.mejorarVelocidadDisparo(10); arma.subirNivel();
                arma.cambiarSkin(true, "armejor", 3, "pismejII"); arma.cambiarSpritesDisparo("ardismej", 3, "pisdmejII");
            }
        } else if (arma.getTipo().equals("lanzallamas")) {
            if (arma.getNivel() == 1) {
                arma.aumentarDanioImpacto(5); arma.aumentarDanioQuemadura(2); arma.aumentarDuracionQuemadura(2000); arma.mejorarVelocidadDisparo(20); arma.subirNivel();
            } else if (arma.getNivel() >= 2 && arma.getNivel() < 4) {
                arma.aumentarDanioImpacto(15); arma.aumentarDanioQuemadura(5); arma.aumentarDuracionQuemadura(3000); arma.mejorarVelocidadDisparo(30); arma.subirNivel();
            }
        } else if (arma.getTipo().equals("nova")) {
            if (arma.getNivel() == 1) {
                arma.subirNivel(); arma.aumentarDanio(2); arma.mejorarVelocidadDisparo(10); arma.cambiarSkin(true, "arma", 8, "nova");
            } else if (arma.getNivel() == 2) {
                arma.subirNivel(); arma.aumentarDanio(5); arma.mejorarVelocidadDisparo(10); arma.cambiarSkin(true, "armejor", 8, "novmejII");
            } else if (arma.getNivel() >= 3) {
                arma.subirNivel(); arma.aumentarDanio(8); arma.mejorarVelocidadDisparo(10); arma.cambiarSkin(true, "estrellan", 10, "blackhole");
            }
        }
    }

    private void mostrarMejoras(Graphics g, int startX, int startY, Jugador jugador, int contentWidth) {
        Graphics2D g2 = (Graphics2D) g;
        int y = startY;
        g2.setFont(FONT_SUBTITLE); g2.setColor(COLOR_TEXT_MAIN); g2.drawString("Mejoras de Rendimiento", startX, y); y += 20;
        int buttonH = 50;
        if (jugador.getArma().getNivel() < 4) {
            btnMejoraArma = new Rectangle(startX, y, contentWidth, buttonH);
            drawUpgradeCard(g2, btnMejoraArma, "MEJORAR ARMA ACTUAL", "Nivel " + (jugador.getArma().getNivel() + 1) + "  •  $" + getPrecioMejora(jugador), hoverMejoraArma, true);
        } else { drawUpgradeCard(g2, new Rectangle(startX, y, contentWidth, buttonH), "ARMA AL MÁXIMO", "Nivel Máximo", false, false); btnMejoraArma = null; }
        y += buttonH + 15;
        if (jugador.getVida() < 350) {
            btnMejoraVida = new Rectangle(startX, y, contentWidth, buttonH);
            drawUpgradeCard(g2, btnMejoraVida, "CURACIÓN DE EMERGENCIA", "Recupera +25 HP  •  $" + getPrecioVida(), hoverMejoraVida, true);
        } else { drawUpgradeCard(g2, new Rectangle(startX, y, contentWidth, buttonH), "VIDA AL MÁXIMO", "Salud 100%", false, false); btnMejoraVida = null; }
        y += buttonH + 25;
        drawStatsPanel(g2, startX, y, contentWidth, jugador);
    }

    private void drawUpgradeCard(Graphics2D g2, Rectangle bounds, String title, String subtitle, boolean hover, boolean active) {
        g2.setColor(active ? (hover ? new Color(230, 240, 255) : Color.WHITE) : new Color(240, 240, 240));
        g2.fillRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, 15, 15);
        g2.setColor(hover && active ? COLOR_ACCENT : new Color(220, 220, 230));
        g2.setStroke(new BasicStroke(hover && active ? 2f : 1f));
        g2.drawRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, 15, 15);
        g2.setColor(active ? COLOR_TEXT_MAIN : Color.GRAY); g2.setFont(new Font("Segoe UI", Font.BOLD, 14));
        g2.drawString(title, bounds.x + 15, bounds.y + 20);
        if (active) g2.setColor(COLOR_ACCENT);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 12)); g2.drawString(subtitle, bounds.x + 15, bounds.y + 38);
    }

    private void drawStatsPanel(Graphics2D g2, int x, int y, int w, Jugador jugador) {
        g2.setColor(new Color(250, 250, 252)); g2.fillRoundRect(x, y, w, 140, 15, 15);
        g2.setColor(new Color(230, 230, 240)); g2.drawRoundRect(x, y, w, 140, 15, 15);
        g2.setColor(COLOR_TEXT_MAIN); g2.setFont(new Font("Segoe UI", Font.BOLD, 14)); g2.drawString("ESTADÍSTICAS ACTUALES", x + 15, y + 25);
        g2.setFont(new Font("Consolas", Font.PLAIN, 12)); g2.setColor(Color.DARK_GRAY);
        int py = y + 50, col1 = x + 20, col2 = x + w / 2 + 20;
        Arma arma = jugador.getArma();
        g2.drawString("Arma: " + arma.getTipo().toUpperCase(), col1, py);
        g2.drawString("Nivel: " + arma.getNivel(), col2, py); py += 20;
        if (arma.getTipo().equals("lanzallamas")) {
            g2.drawString("Daño Impacto: " + arma.getDanioImpacto(), col1, py);
            g2.drawString("Quema: " + arma.getDanioQuemadura() + "/tick", col2, py); py += 20;
            g2.drawString("Duración: " + (arma.getDuracionQuemaduraMs() / 1000) + "s", col1, py);
        } else {
            g2.drawString("Daño Base: " + arma.getDanio(), col1, py);
            g2.drawString("Vel. Disparo: " + arma.getVelocidadDisparo() + "ms", col2, py); py += 20;
        }
        g2.setColor(new Color(0, 150, 50)); g2.drawString("MONEDAS: " + jugador.getMonedas(), col1, py + 10);
        g2.setColor(new Color(200, 50, 50)); g2.drawString("VIDA: " + jugador.getVida() + "/350", col2, py + 10);
    }

    private void mostrarArmas(Graphics g, int startX, int startY, Jugador jugador, int contentWidth, List<Arma> lista) {
        Graphics2D g2 = (Graphics2D) g; g2.setFont(FONT_SUBTITLE); g2.setColor(COLOR_TEXT_MAIN);
        g2.drawString(categoriaActual == Categoria.ARMAS ? "Arsenal (Arrastra para comprar)" : "Gadgets (Arrastra para comprar)", startX, startY);
        int y = startY + 25; clickAreasArmas.clear(); clickAreasArmasTipos.clear();
        int itemW = 110, itemH = 140, gap = 20, currentX = startX, currentY = y, idx = 0;

        for (Arma armaCatalogo : lista) {
            String tipo = armaCatalogo.getTipo(); int precio = getPrecioArma(tipo);
            boolean isHovered = (idx == hoverItemIndex); boolean owned = tieneArma(jugador, tipo);
            int renderW = itemW + (isHovered ? 6 : 0), renderH = itemH + (isHovered ? 6 : 0);
            int renderX = currentX - (isHovered ? 3 : 0), renderY = currentY - (isHovered ? 3 : 0);

            g2.setColor(isHovered ? Color.WHITE : (owned ? new Color(235, 255, 235) : COLOR_ITEM_BG));
            g2.fillRoundRect(renderX, renderY, renderW, renderH, 15, 15);
            g2.setColor(isHovered ? COLOR_ACCENT : (owned ? new Color(100, 200, 100) : COLOR_BORDE));
            g2.setStroke(new BasicStroke(isHovered || owned ? 2f : 1f));
            g2.drawRoundRect(renderX, renderY, renderW, renderH, 15, 15);

            BufferedImage icon = armaCatalogo.getIcono();
            if (icon != null) g2.drawImage(icon, renderX + (renderW - 60) / 2, renderY + 15, 60, 60, null);
            g2.setColor(COLOR_TEXT_MAIN); g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
            g2.drawString(tipo.toUpperCase(), renderX + (renderW - g2.getFontMetrics().stringWidth(tipo.toUpperCase())) / 2, renderY + 95);
            g2.setColor(owned ? new Color(0, 150, 0) : COLOR_ACCENT); g2.setFont(FONT_PRICE);
            String price = owned ? "EN POSESION" : "$" + precio;
            g2.drawString(price, renderX + (renderW - g2.getFontMetrics().stringWidth(price)) / 2, renderY + 120);

            clickAreasArmas.add(new Rectangle(currentX, currentY, itemW, itemH));
            clickAreasArmasTipos.add(tipo); currentX += itemW + gap; idx++;
        }
    }

    public void procesarEntrada(KeyEvent e, Jugador jugador, GameLoop gameLoop) {

        // Cancelar modo mover con ESC
        if (e.getKeyCode() == KeyEvent.VK_ESCAPE && modoMover) {
            modoMover = false;
            slotOrigenMover = -1;
            jugador_mover_ref = null;
            return;
        }

        switch (e.getKeyCode()) {
            case KeyEvent.VK_LEFT -> { if (categoriaActual == Categoria.ARMAS) categoriaActual = Categoria.MEJORAS; else if (categoriaActual == Categoria.GADGETS) categoriaActual = Categoria.ARMAS; }
            case KeyEvent.VK_RIGHT -> { if (categoriaActual == Categoria.MEJORAS) categoriaActual = Categoria.ARMAS; else if (categoriaActual == Categoria.ARMAS) categoriaActual = Categoria.GADGETS; }
        }
        if (esperandoReemplazo && armaPendiente != null) {
            int idx = switch (e.getKeyCode()) { case KeyEvent.VK_1 -> 0; case KeyEvent.VK_2 -> 1; case KeyEvent.VK_3 -> 2; default -> -1; };
            if (idx != -1) { jugador.getInventario()[idx] = armaPendiente; jugador.restarMonedas(getPrecioArma(armaPendiente.getTipo())); armaPendiente = null; esperandoReemplazo = false; }
            return;
        }
    }

    private int getPrecioArma(String tipo) {
        return switch (tipo) {
            case "rifle" -> 200;
            case "escopeta" -> 450;
            case "lanzallamas" -> 1000;
            case "nova" -> 4000;
            case "granada" -> 300;
            case "iman" -> 10;
            default -> 0;
        };
    }

    public boolean colisionaCon(Jugador jugador) {
        int m = 20; return this.x - m < jugador.getX() + jugador.getAncho() && this.x + this.ancho + m > jugador.getX() && this.y - m < jugador.getY() + jugador.getAlto() && this.y + this.alto + m > jugador.getY();
    }

    public void setVisible(boolean v) { if (v && !visible) animProgress = 0f; visible = v; }
    public boolean isVisible() { return visible; }
    public int getPrecioMejora(Jugador jugador) { int n = jugador.getArma().getNivel(); int p = PRECIO_MEJORAR + INCREMENTO_MEJORA * (n - 1); if (p > 1800) p = 1800; return aplicarDescuento(p); }
    public int getPrecioVida() { return aplicarDescuento(precioMejorarVida); }
    private int aplicarDescuento(int p) { return descuentoActivo ? (int) (p * (1 - porcentajeDescuento)) : p; }
    public void setDescuentoActivo(boolean a) { this.descuentoActivo = a; }
    public boolean isDescuentoActivo() { return descuentoActivo; }
    public void setX(int x) { this.x = x; }
    public void setY(int y) { this.y = y; }
    public int getX() { return x; }
    public int getY() { return y; }
    public int getAncho() { return ancho; }
    public int getAlto() { return alto; }
    public void setPreMeVida(int n) { this.precioMejorarVida = n; }

    private boolean tieneArma(Jugador jugador, String tipo) {
        for (Arma a : jugador.getInventario()) { if (a != null && a.getTipo().equalsIgnoreCase(tipo)) return true; }
        return false;
    }
}
