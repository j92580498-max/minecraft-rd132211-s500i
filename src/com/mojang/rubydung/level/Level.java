package com.mojang.rubydung.level;

import com.mojang.rubydung.phys.AABB;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.Vector;

import javax.microedition.rms.RecordStore;

public class Level {
    public final int width;
    public final int height;
    public final int depth;
    private byte[] blocks;
    private int[] lightDepths;
    private Vector levelListeners = new Vector();

    private static final String STORE_NAME = "rubydung_level";

    public Level(int w, int h, int d) {
        this.width = w;
        this.height = h;
        this.depth = d;
        this.blocks = new byte[w * h * d];
        this.lightDepths = new int[w * h];
        for (int x = 0; x < w; ++x) {
            for (int y = 0; y < d; ++y) {
                for (int z = 0; z < h; ++z) {
                    int i = (y * this.height + z) * this.width + x;
                    this.blocks[i] = (byte) (y <= d * 2 / 3 ? 1 : 0);
                }
            }
        }
        calcLightDepths(0, 0, w, h);
        load();
    }

    public void load() {
        RecordStore rs = null;
        try {
            rs = RecordStore.openRecordStore(STORE_NAME, false);
            if (rs.getNumRecords() >= 1) {
                byte[] data = rs.getRecord(1);
                DataInputStream dis = new DataInputStream(new ByteArrayInputStream(data));
                dis.readFully(this.blocks);
                dis.close();
                calcLightDepths(0, 0, this.width, this.height);
                for (int i = 0; i < this.levelListeners.size(); ++i) {
                    ((LevelListener) this.levelListeners.elementAt(i)).allChanged();
                }
            }
        } catch (Exception e) {
            // No saved level yet, keep generated one.
        } finally {
            if (rs != null) {
                try { rs.closeRecordStore(); } catch (Exception e) {}
            }
        }
    }

    public void save() {
        RecordStore rs = null;
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            DataOutputStream dos = new DataOutputStream(baos);
            dos.write(this.blocks);
            dos.close();
            byte[] data = baos.toByteArray();
            try {
                RecordStore.deleteRecordStore(STORE_NAME);
            } catch (Exception e) {}
            rs = RecordStore.openRecordStore(STORE_NAME, true);
            rs.addRecord(data, 0, data.length);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (rs != null) {
                try { rs.closeRecordStore(); } catch (Exception e) {}
            }
        }
    }

    public void calcLightDepths(int x0, int y0, int x1, int y1) {
        for (int x = x0; x < x0 + x1; ++x) {
            for (int z = y0; z < y0 + y1; ++z) {
                int oldDepth = this.lightDepths[x + z * this.width];
                int y = this.depth - 1;
                while (y > 0 && !isLightBlocker(x, y, z)) {
                    --y;
                }
                this.lightDepths[x + z * this.width] = y;
                if (oldDepth != y) {
                    int yl0 = oldDepth < y ? oldDepth : y;
                    int yl1 = oldDepth > y ? oldDepth : y;
                    for (int i = 0; i < this.levelListeners.size(); ++i) {
                        ((LevelListener) this.levelListeners.elementAt(i)).lightColumnChanged(x, z, yl0, yl1);
                    }
                }
            }
        }
    }

    public void addListener(LevelListener levelListener) {
        this.levelListeners.addElement(levelListener);
    }

    public void removeListener(LevelListener levelListener) {
        this.levelListeners.removeElement(levelListener);
    }

    public boolean isTile(int x, int y, int z) {
        if (x < 0 || y < 0 || z < 0 || x >= this.width || y >= this.depth || z >= this.height) {
            return false;
        }
        return this.blocks[(y * this.height + z) * this.width + x] == 1;
    }

    public boolean isSolidTile(int x, int y, int z) {
        return isTile(x, y, z);
    }

    public boolean isLightBlocker(int x, int y, int z) {
        return isSolidTile(x, y, z);
    }

    public Vector getCubes(AABB aABB) {
        Vector aABBs = new Vector();
        int x0 = (int) aABB.x0;
        int x1 = (int) (aABB.x1 + 1.0f);
        int y0 = (int) aABB.y0;
        int y1 = (int) (aABB.y1 + 1.0f);
        int z0 = (int) aABB.z0;
        int z1 = (int) (aABB.z1 + 1.0f);
        if (x0 < 0) x0 = 0;
        if (y0 < 0) y0 = 0;
        if (z0 < 0) z0 = 0;
        if (x1 > this.width) x1 = this.width;
        if (y1 > this.depth) y1 = this.depth;
        if (z1 > this.height) z1 = this.height;
        for (int x = x0; x < x1; ++x) {
            for (int y = y0; y < y1; ++y) {
                for (int z = z0; z < z1; ++z) {
                    if (isSolidTile(x, y, z)) {
                        aABBs.addElement(new AABB(x, y, z, x + 1, y + 1, z + 1));
                    }
                }
            }
        }
        return aABBs;
    }

    public float getBrightness(int x, int y, int z) {
        float dark = 0.8f;
        float light = 1.0f;
        if (x < 0 || y < 0 || z < 0 || x >= this.width || y >= this.depth || z >= this.height) {
            return light;
        }
        if (y < this.lightDepths[x + z * this.width]) {
            return dark;
        }
        return light;
    }

    public void setTile(int x, int y, int z, int type) {
        if (x < 0 || y < 0 || z < 0 || x >= this.width || y >= this.depth || z >= this.height) {
            return;
        }
        this.blocks[(y * this.height + z) * this.width + x] = (byte) type;
        calcLightDepths(x, z, 1, 1);
        for (int i = 0; i < this.levelListeners.size(); ++i) {
            ((LevelListener) this.levelListeners.elementAt(i)).tileChanged(x, y, z);
        }
    }
}
