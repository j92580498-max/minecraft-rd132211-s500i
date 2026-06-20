package com.mojang.rubydung.level;

public class Tile {
    public static Tile rock = new Tile(0);
    public static Tile grass = new Tile(1);
    private int tex = 0;

    private Tile(int tex) {
        this.tex = tex;
    }

    public int getTex() {
        return this.tex;
    }
}
