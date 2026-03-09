package org.example.config;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class SaveData implements Serializable {
    private static final long serialVersionUID = 1L;

    public int oleada;
    public int monedas;
    public int enemigosGenerados;
    public int granadas;
    public int imanes;
    public int EnemiLimit;

    // Player Stats
    public int jugadorX;
    public int jugadorY;
    public int jugadorVida;
    public String jugadorSkin;

    // Inventory
    public List<ArmaData> inventario = new ArrayList<>();

    // Enemy List
    public List<EnemyData> enemigos = new ArrayList<>();

    public static class EnemyData implements Serializable {
        private static final long serialVersionUID = 1L;
        public String tipo; // "normal", "lento", "explosivo", "miniboss"
        public int x;
        public int y;
        public int vida;
    

        public EnemyData(String tipo, int x, int y, int vida) {
            this.tipo = tipo;
            this.x = x;
            this.y = y;
            this.vida = vida;
        }
    }

    public static class ArmaData implements Serializable {
        private static final long serialVersionUID = 1L;
        public String tipo;
        public int nivel;
        public int danio;
        public int velocidadDisparo;
        public int danioImpacto;
        public int danioQuemadura;
        public int duracionQuemaduraMs;
        public int rangoMaximo;

        // Visual state
        public String nombreSkinIdle;
        public String nombreSkinDisparo;
        public boolean animacionConstante;

        public ArmaData(String tipo, int nivel, int danio, int velocidadDisparo,
                int danioImpacto, int danioQuemadura, int duracionQuemaduraMs, int rangoMaximo,
                String nombreSkinIdle, String nombreSkinDisparo, boolean animacionConstante) {
            this.tipo = tipo;
            this.nivel = nivel;
            this.danio = danio;
            this.velocidadDisparo = velocidadDisparo;
            this.danioImpacto = danioImpacto;
            this.danioQuemadura = danioQuemadura;
            this.duracionQuemaduraMs = duracionQuemaduraMs;
            this.rangoMaximo = rangoMaximo;
            this.nombreSkinIdle = nombreSkinIdle;
            this.nombreSkinDisparo = nombreSkinDisparo;
            this.animacionConstante = animacionConstante;
        }
    }
}
