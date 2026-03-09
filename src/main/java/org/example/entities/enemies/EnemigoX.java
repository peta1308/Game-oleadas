package org.example.entities.enemies;

import org.example.entities.Jugador;
import org.example.entities.collectibles.PowerUp;
import javax.swing.Timer;
import java.awt.*;
import java.util.ArrayList;

// Asume que has agregado un nuevo estado a tu enum 'Estado' en la clase Enemigo.
// public enum Estado { CAMINANDO, DANO, EXPLOSIVO }

public class EnemigoX extends Enemigo {

    private final int RANGO_EXPLOSION = 80;

    private int DANO_EXPLOSION = 50;
    private final int DISTANCIA_MINIMA = 100;

    private int tiempoExplosionAcumulado = 0;
    private int TIEMPO_EXPLOSION_MS = 1000; // por ejemplo 1s

    private boolean yaExploto = false;

    private Timer explosionTimer;

    public EnemigoX() {
        super();

        cargarSprites("enemiwd", "crewd", 4, "walk", true);
        cargarSprites("enemiwz", "crewz", 4, "walk", false);

        cargarSprites("creperExpl", "crX", 9, "explosivo", true);

        iniciarAnimacion(Estado.CAMINANDO);
    }

    @Override
    public void reset(int x, int y, int ronda, ArrayList<Enemigo> enemigos, ArrayList<PowerUp> powers,
            Jugador jugador) {
        // CORREGIDO: Llama al método de la clase padre para heredar las propiedades
        // base.
        super.reset(x, y, ronda, enemigos, powers, jugador);

        double velocidadBaseRonda = 400 + 5 * (ronda - 1);
        this.velocidad = Math.min(velocidadBaseRonda, MAX_VELOCIDAD);
        setVida(20 + (ronda - 1) * 5);
        setTimeExplosionMS(Math.max(100, 2000 - (ronda - 1) * 100));
        setDanio(2 + (ronda - 1) * 1);
        setDanoExplosion(Math.min(200, 50 + (ronda - 1) * 10));
        this.yaExploto = false;

        if (explosionTimer != null) {
            explosionTimer.stop();
        }

        System.out.println("EnemigoX reiniciado: Velocidad=" + velocidad + ", Vida=" + getVida() +
                ", TiempoExplosion=" + TIEMPO_EXPLOSION_MS + "ms, DanoExplosion=" + DANO_EXPLOSION + ")");
    }

    @Override
    public void seguirJugador(Jugador jugador, double deltaTime) {
        if (!activo)
            return;

        double dx = jugador.getX() - x;
        double dy = jugador.getY() - y;
        double distancia = Math.hypot(dx, dy);

        // Si el enemigo está en el rango de explosión y aún no ha iniciado la animación
        // explosiva
        if (distancia <= DISTANCIA_MINIMA && estadoAnimacion != Estado.EXPLOSIVO) {
            setVel(0); // Se queda quieto
            iniciarAnimacion(Estado.EXPLOSIVO);
            tiempoExplosionAcumulado = 0; // Reiniciamos el contador
        }

        // Si está en animación explosiva, acumulamos tiempo
        if (estadoAnimacion == Estado.EXPLOSIVO && !yaExploto) {
            tiempoExplosionAcumulado += deltaTime * 1000; // deltaTime en segundos, convertimos a ms
            if (tiempoExplosionAcumulado >= TIEMPO_EXPLOSION_MS) {
                yaExploto = true;
                explotar(jugador); // Inflige daño y genera partículas
            }
        }

        // Si no está explotando, sigue al jugador normalmente
        if (estadoAnimacion != Estado.EXPLOSIVO) {
            super.seguirJugador(jugador, deltaTime);
        }
    }

    private void explotar(Jugador jugador) {
        // Infligir daño al jugador si está en rango
        double distanciaJugador = Math.hypot(jugador.getX() - x, jugador.getY() - y);
        if (distanciaJugador <= RANGO_EXPLOSION) {
            jugador.recibirDanio(DANO_EXPLOSION);
        }

        // Infligir daño a otros enemigos cercanos
        ArrayList<Enemigo> copia;
        synchronized (enemigos) {
            copia = new ArrayList<>(enemigos);
        }

        for (Enemigo e : copia) {
            if (e == this || !e.activo)
                continue;
            double dis = Math.hypot(e.getX() - x, e.getY() - y);
            if (dis <= RANGO_EXPLOSION) {
                e.recibirDanio(DANO_EXPLOSION);
            }
        }

        // Generar partículas de explosión
        if (getParticleSystem() != null) {
            getParticleSystem().addParticles(
                    30, x, y, 2.5, 60, 700, 10, Color.ORANGE);
        }

        // Marcar enemigo como muerto
        yaExploto = true;
        setVida(0);
        activo = false;
    }

    @Override
    public void limpiar() {
        super.limpiar();
    }

    @Override
    public void drawEnemigo(Graphics g) {
        super.drawEnemigo(g); // dibuja barra de vida + sprite

        // Si está cargando explosión, dibuja el círculo de advertencia
        if (estadoAnimacion == Estado.EXPLOSIVO) {
            g.setColor(new Color(255, 0, 0, 100));
            g.fillOval(x - RANGO_EXPLOSION / 2, y - RANGO_EXPLOSION / 2, RANGO_EXPLOSION, RANGO_EXPLOSION);
        }
    }

    public boolean isYaExploto() {
        return yaExploto;
    }

    public void setYaExploto(boolean yaExploto) {
        this.yaExploto = yaExploto;
    }

    public void setTimeExplosionMS(int tiempoMs) {
        this.TIEMPO_EXPLOSION_MS = Math.max(tiempoMs, 100); // Mínimo 100 ms
    }

    public void setDanoExplosion(int danoExplosion) {
        this.DANO_EXPLOSION = Math.min(danoExplosion, 200);
    }
}
