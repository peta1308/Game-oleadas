package org.example.config;

import org.example.entities.enemies.*;
import org.example.entities.weapons.Arma;
import org.example.core.GameLoop;
import java.io.*;

public class SaveManager {

    private static final String SAVE_FILE = "savegame.dat";

    public static void guardarPartida(GameLoop game) {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(SAVE_FILE))) {
            SaveData data = new SaveData();

            // Global State
            data.oleada = game.getRonda();
            data.monedas = game.jugador.getMonedas();
            data.enemigosGenerados = game.getEnemigosGenerados();
            data.EnemiLimit = game.getEnemiLimit();

            // Player State
            data.jugadorX = game.jugador.getX();
            data.jugadorY = game.jugador.getY();
            data.jugadorVida = game.jugador.getVida();
            data.jugadorSkin = game.jugador.getSkin();
            data.granadas = game.jugador.cantidadGranadas;
            data.imanes = game.jugador.cantidadImanes;

            // Enemy State
            synchronized (game.enemigos) {
                for (Enemigo e : game.enemigos) {
                    if (e.isActivo()) {
                        String tipo = "normal";
                        if (e instanceof EnemigoL)
                            tipo = "lento";
                        else if (e instanceof EnemigoX)
                            tipo = "explosivo";
                        else if (e instanceof MiniBoss)
                            tipo = "miniboss";

                        // Use raw position if possible, otherwise use getX/getY
                        data.enemigos.add(new SaveData.EnemyData(tipo, e.getX(), e.getY(), e.getVida()));
                    }
                }
            }

            // Inventory State
            for (Arma arma : game.jugador.getInventario()) {
                if (arma != null) {
                    data.inventario.add(new SaveData.ArmaData(
                            arma.getTipo(),
                            arma.getNivel(),
                            arma.getDanio(),
                            arma.getVelocidadDisparo(),
                            arma.getDanioImpacto(),
                            arma.getDanioQuemadura(),
                            arma.getDuracionQuemaduraMs(),
                            arma.getRangoMaximo(),
                            arma.getNombreSkinIdle(),
                            arma.getNombreSkinDisparo(),
                            arma.isAnimacionConstante()));
                }
            }

            oos.writeObject(data);
            System.out.println("Partida guardada exitosamente en " + SAVE_FILE);

        } catch (IOException e) {
            e.printStackTrace();
            System.err.println("Error al guardar la partida: " + e.getMessage());
        }
    }

    public static SaveData cargarDatos() {
        File file = new File(SAVE_FILE);
        if (!file.exists())
            return null;

        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
            return (SaveData) ois.readObject();
        } catch (IOException | ClassNotFoundException e) {
            e.printStackTrace();
            return null;
        }
    }

    public static boolean tienePartidaGuardada() {
        File file = new File(SAVE_FILE);
        return file.exists() && file.isFile();
    }
}
